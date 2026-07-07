package com.pricedip.modules.product.web.dto;

import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

/**
 * Only non-null fields are applied. clearTargetPrice=true removes the target
 * (and wins over a supplied value), since PATCH can't tell absent from null.
 */
public record UpdateProductRequest(
        @Positive
        BigDecimal targetPrice,

        Boolean clearTargetPrice,

        Boolean paused) {
}
