package com.pricedip.modules.product.web.dto;

import java.util.List;

public record ProductDetailResponse(
        ProductResponse product,
        List<PricePointResponse> history) {
}
