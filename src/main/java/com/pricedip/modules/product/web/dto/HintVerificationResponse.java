package com.pricedip.modules.product.web.dto;

import java.math.BigDecimal;

/** The rule is persisted only when a price was successfully extracted. */
public record HintVerificationResponse(
        BigDecimal extractedPrice,
        boolean ruleStored,
        String message) {
}
