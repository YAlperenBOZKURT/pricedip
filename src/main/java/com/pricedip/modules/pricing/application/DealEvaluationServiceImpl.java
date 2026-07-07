package com.pricedip.modules.pricing.application;

import com.pricedip.config.PriceDipProperties;
import com.pricedip.modules.notification.domain.Alert;
import com.pricedip.modules.notification.domain.AlertType;
import com.pricedip.modules.product.domain.Product;
import com.pricedip.modules.notification.infrastructure.AlertCooldown;
import com.pricedip.modules.notification.application.Notifier;
import com.pricedip.modules.notification.infrastructure.AlertRepository;
import com.pricedip.modules.pricing.infrastructure.PriceHistoryRepository;
import com.pricedip.modules.pricing.application.DealEvaluationService;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * REAL_LOW needs the window minimum plus enough history, so day-one checks and
 * markup-then-discount tricks never fire. TARGET_HIT compares against the
 * user's target, BACK_IN_STOCK fires only on a false -> true transition.
 * A Redis cooldown per product+type stops an ongoing deal from re-alerting.
 */
@Service
public class DealEvaluationServiceImpl implements DealEvaluationService {

    private static final Logger log = LoggerFactory.getLogger(DealEvaluationServiceImpl.class);

    private final PriceHistoryRepository priceHistoryRepository;
    private final AlertRepository alertRepository;
    private final AlertCooldown cooldown;
    private final Notifier notifier;
    private final PriceDipProperties properties;

    public DealEvaluationServiceImpl(PriceHistoryRepository priceHistoryRepository,
                                     AlertRepository alertRepository,
                                     AlertCooldown cooldown,
                                     Notifier notifier,
                                     PriceDipProperties properties) {
        this.priceHistoryRepository = priceHistoryRepository;
        this.alertRepository = alertRepository;
        this.cooldown = cooldown;
        this.notifier = notifier;
        this.properties = properties;
    }

    @Override
    public void evaluate(Product product, BigDecimal currentPrice, Boolean previousInStock, boolean nowInStock) {
        if (isRealLow(product, currentPrice)) {
            raise(product, AlertType.REAL_LOW, currentPrice);
        }
        if (isTargetHit(product, currentPrice)) {
            raise(product, AlertType.TARGET_HIT, currentPrice);
        }
        if (Boolean.FALSE.equals(previousInStock) && nowInStock) {
            raise(product, AlertType.BACK_IN_STOCK, currentPrice);
        }
    }

    private boolean isRealLow(Product product, BigDecimal currentPrice) {
        Instant windowStart = Instant.now().minus(Duration.ofDays(properties.realLowWindowDays()));

        Optional<Instant> oldestInWindow =
                priceHistoryRepository.findOldestCheckSince(product.getId(), windowStart);
        Instant minHistoryCutoff = Instant.now().minus(properties.realLowMinHistory());
        if (oldestInWindow.isEmpty() || oldestInWindow.get().isAfter(minHistoryCutoff)) {
            return false; // not enough history yet
        }

        Optional<BigDecimal> windowMin =
                priceHistoryRepository.findMinPriceSince(product.getId(), windowStart);
        return windowMin.isPresent() && currentPrice.compareTo(windowMin.get()) <= 0;
    }

    private boolean isTargetHit(Product product, BigDecimal currentPrice) {
        return product.getTargetPrice() != null
                && currentPrice.compareTo(product.getTargetPrice()) <= 0;
    }

    private void raise(Product product, AlertType type, BigDecimal price) {
        if (!cooldown.tryAcquire(product.getId(), type)) {
            return; // still in cooldown
        }
        Alert alert = new Alert(product.getId(), type, price, Instant.now(), notifier.channelName());
        alertRepository.save(alert);
        try {
            notifier.notify(product, alert);
            log.info("Alert {} sent for product {} at {}", type, product.getId(), price);
        } catch (Exception e) {
            log.error("Notifier '{}' failed for product {}: {}",
                    notifier.channelName(), product.getId(), e.getMessage());
        }
    }
}
