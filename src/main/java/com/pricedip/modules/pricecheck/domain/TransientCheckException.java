package com.pricedip.modules.pricecheck.domain;

/** Retryable failure. The listener retries with backoff and dead-letters after that. */
public class TransientCheckException extends RuntimeException {

    public TransientCheckException(String message) {
        super(message);
    }
}
