package com.pricedip.modules.product.web.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record PricePointResponse(BigDecimal price, boolean inStock, Instant checkedAt) {
}
