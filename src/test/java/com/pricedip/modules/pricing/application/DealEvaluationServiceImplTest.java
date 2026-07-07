package com.pricedip.modules.pricing.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class DealEvaluationServiceImplTest {

    private PriceHistoryRepository historyRepository;
    private AlertRepository alertRepository;
    private AlertCooldown cooldown;
    private Notifier notifier;
    private DealEvaluationService service;

    private final Product product = new Product(
            "https://shop.example.com/p/1", "hash", "shop.example.com", null);

    @BeforeEach
    void setUp() {
        historyRepository = mock(PriceHistoryRepository.class);
        alertRepository = mock(AlertRepository.class);
        cooldown = mock(AlertCooldown.class);
        notifier = mock(Notifier.class);
        when(notifier.channelName()).thenReturn("noop");
        when(cooldown.tryAcquire(any(), any())).thenReturn(true);
        when(alertRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        service = new DealEvaluationServiceImpl(
                historyRepository, alertRepository, cooldown, notifier, properties());
    }

    private PriceDipProperties properties() {
        return new PriceDipProperties(
                Duration.ofMinutes(5), 30, Duration.ofDays(3), Duration.ofHours(24), 10, "noop", "en",
                new PriceDipProperties.Notifications(null, null, null, null),
                new PriceDipProperties.Fetch(Duration.ofSeconds(10), 2_097_152, "test-agent"));
    }

    @Test
    void realLowFiresWhenCurrentPriceIsWindowMinimumWithEnoughHistory() {
        when(historyRepository.findOldestCheckSince(any(), any()))
                .thenReturn(Optional.of(Instant.now().minus(Duration.ofDays(10))));
        when(historyRepository.findMinPriceSince(any(), any()))
                .thenReturn(Optional.of(new BigDecimal("79.90")));

        service.evaluate(product, new BigDecimal("79.90"), true, true);

        ArgumentCaptor<Alert> saved = ArgumentCaptor.forClass(Alert.class);
        verify(alertRepository).save(saved.capture());
        assertThat(saved.getValue().getType()).isEqualTo(AlertType.REAL_LOW);
        verify(notifier).notify(eq(product), any());
    }

    @Test
    void fakeMarkupThenDiscountDoesNotFire() {
        // the site raised the price and "discounted" back to 89.90,
        // but the 30-day window has seen 79.90 - not a real low
        when(historyRepository.findOldestCheckSince(any(), any()))
                .thenReturn(Optional.of(Instant.now().minus(Duration.ofDays(10))));
        when(historyRepository.findMinPriceSince(any(), any()))
                .thenReturn(Optional.of(new BigDecimal("79.90")));

        service.evaluate(product, new BigDecimal("89.90"), true, true);

        verify(alertRepository, never()).save(any());
        verify(notifier, never()).notify(any(), any());
    }

    @Test
    void dayOneCheckNeverFiresRealLow() {
        // only an hour of history: "lowest of the window" is meaningless
        when(historyRepository.findOldestCheckSince(any(), any()))
                .thenReturn(Optional.of(Instant.now().minus(Duration.ofHours(1))));
        when(historyRepository.findMinPriceSince(any(), any()))
                .thenReturn(Optional.of(new BigDecimal("79.90")));

        service.evaluate(product, new BigDecimal("79.90"), true, true);

        verify(alertRepository, never()).save(any());
    }

    @Test
    void targetHitFiresWhenPriceAtOrBelowTarget() {
        product.setTargetPrice(new BigDecimal("100.00"));
        when(historyRepository.findOldestCheckSince(any(), any())).thenReturn(Optional.empty());

        service.evaluate(product, new BigDecimal("99.00"), true, true);

        ArgumentCaptor<Alert> saved = ArgumentCaptor.forClass(Alert.class);
        verify(alertRepository).save(saved.capture());
        assertThat(saved.getValue().getType()).isEqualTo(AlertType.TARGET_HIT);
    }

    @Test
    void backInStockFiresOnlyOnFalseToTrueTransition() {
        when(historyRepository.findOldestCheckSince(any(), any())).thenReturn(Optional.empty());

        service.evaluate(product, new BigDecimal("50.00"), false, true);
        ArgumentCaptor<Alert> saved = ArgumentCaptor.forClass(Alert.class);
        verify(alertRepository).save(saved.capture());
        assertThat(saved.getValue().getType()).isEqualTo(AlertType.BACK_IN_STOCK);
    }

    @Test
    void updatedTargetPriceIsUsedOnTheNextEvaluation() {
        when(historyRepository.findOldestCheckSince(any(), any())).thenReturn(Optional.empty());

        // price 105 misses the original target of 100 - no alert
        product.setTargetPrice(new BigDecimal("100.00"));
        service.evaluate(product, new BigDecimal("105.00"), true, true);
        verify(alertRepository, never()).save(any());

        // the user raises the target to 110 - the same price now hits it
        product.setTargetPrice(new BigDecimal("110.00"));
        service.evaluate(product, new BigDecimal("105.00"), true, true);

        ArgumentCaptor<Alert> saved = ArgumentCaptor.forClass(Alert.class);
        verify(alertRepository).save(saved.capture());
        assertThat(saved.getValue().getType()).isEqualTo(AlertType.TARGET_HIT);
    }

    @Test
    void unknownPreviousStockDoesNotCountAsTransition() {
        when(historyRepository.findOldestCheckSince(any(), any())).thenReturn(Optional.empty());

        service.evaluate(product, new BigDecimal("50.00"), null, true);

        verify(alertRepository, never()).save(any());
    }

    @Test
    void cooldownSuppressesRepeatAlerts() {
        product.setTargetPrice(new BigDecimal("100.00"));
        when(historyRepository.findOldestCheckSince(any(), any())).thenReturn(Optional.empty());
        when(cooldown.tryAcquire(any(), any())).thenReturn(false);

        service.evaluate(product, new BigDecimal("99.00"), true, true);

        verify(alertRepository, never()).save(any());
        verify(notifier, never()).notify(any(), any());
    }

    @Test
    void brokenNotifierNeverFailsTheCheck() {
        product.setTargetPrice(new BigDecimal("100.00"));
        when(historyRepository.findOldestCheckSince(any(), any())).thenReturn(Optional.empty());
        doThrow(new RuntimeException("smtp down")).when(notifier).notify(any(), any());

        assertThatCode(() -> service.evaluate(product, new BigDecimal("99.00"), true, true))
                .doesNotThrowAnyException();
        verify(alertRepository).save(any()); // the alert is still recorded
    }
}
