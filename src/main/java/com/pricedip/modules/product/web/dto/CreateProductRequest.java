package com.pricedip.modules.product.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import org.hibernate.validator.constraints.URL;

public record CreateProductRequest(
        @NotBlank
        @URL(regexp = "^https?://.+", message = "must be an http(s) URL")
        String url,

        @Positive
        BigDecimal targetPrice) {
}
