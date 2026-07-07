package com.pricedip.modules.product.web.dto;

import com.pricedip.modules.product.domain.ProductStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(
        Long id,
        String url,
        String domain,
        String title,
        String currency,
        BigDecimal currentPrice,
        BigDecimal targetPrice,
        ProductStatus status,
        Boolean inStock,
        Instant lastCheckedAt,
        Instant createdAt) {
}
