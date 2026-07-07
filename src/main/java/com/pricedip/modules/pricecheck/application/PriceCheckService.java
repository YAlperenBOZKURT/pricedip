package com.pricedip.modules.pricecheck.application;

/** Executes one price check end to end. Transient fetch failures are thrown and retried by the messaging layer. */
public interface PriceCheckService {

    /**
     * Checks the product's current price and records the outcome.
     *
     * @throws com.pricedip.modules.pricecheck.domain.TransientCheckException on retryable
     *         fetch failures - the messaging layer retries with backoff and
     *         dead-letters exhausted attempts
     */
    void checkProduct(Long productId);
}
