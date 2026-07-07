package com.pricedip.modules.product.domain;

/** The supplied selector could not be verified against the live page. */
public class HintVerificationException extends RuntimeException {

    public HintVerificationException(String message) {
        super(message);
    }
}
