package com.pricedip.modules.product.web.dto;

import jakarta.validation.constraints.NotBlank;

public record HintRequest(
        @NotBlank
        String cssSelector,

        String priceRegex) {
}
