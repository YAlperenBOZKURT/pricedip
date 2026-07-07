package com.pricedip.modules.pricecheck.infrastructure.scheduler;

import com.pricedip.config.PriceDipProperties;
import com.pricedip.modules.product.domain.Product;
import com.pricedip.modules.product.domain.ProductStatus;
import com.pricedip.modules.pricecheck.infrastructure.messaging.CheckJobProducer;
import com.pricedip.modules.product.infrastructure.ProductRepository;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Fans out CheckPrice jobs for due products every CHECK_INTERVAL. Never fetches anything itself. */
@Component
@Profile("api")
@EnableScheduling
public class PriceCheckScheduler {

    private static final Logger log = LoggerFactory.getLogger(PriceCheckScheduler.class);

    private final ProductRepository productRepository;
    private final CheckJobProducer publisher;
    private final PriceDipProperties properties;

    public PriceCheckScheduler(ProductRepository productRepository,
                          CheckJobProducer publisher,
                          PriceDipProperties properties) {
        this.productRepository = productRepository;
        this.publisher = publisher;
        this.properties = properties;
    }

    @Scheduled(initialDelayString = "PT15S", fixedDelayString = "${pricedip.check-interval}")
    public void fanOutDueChecks() {
        Instant cutoff = Instant.now().minus(properties.checkInterval());
        List<Product> due = productRepository.findDueForCheck(ProductStatus.ACTIVE, cutoff);
        if (due.isEmpty()) {
            return;
        }
        log.info("Fanning out {} price checks", due.size());
        due.forEach(product -> publisher.publish(product.getId()));
    }
}
