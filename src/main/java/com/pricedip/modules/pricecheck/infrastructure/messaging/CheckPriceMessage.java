package com.pricedip.modules.pricecheck.infrastructure.messaging;

/** Fan-out job: "check the current price of this product". */
public record CheckPriceMessage(Long productId) {
}
