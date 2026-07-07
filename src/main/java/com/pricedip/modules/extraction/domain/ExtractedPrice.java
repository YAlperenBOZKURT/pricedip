package com.pricedip.modules.extraction.domain;

import java.math.BigDecimal;

/** A price actually found on the page. Currency and stock may be null when the page gave no signal. */
public record ExtractedPrice(BigDecimal price, String currency, Boolean inStock, String extractor) {

    public ExtractedPrice {
        if (price == null) {
            throw new IllegalArgumentException("price must not be null - use an empty Optional for 'not found'");
        }
    }
}
