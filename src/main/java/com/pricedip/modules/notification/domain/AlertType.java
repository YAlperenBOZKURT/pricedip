package com.pricedip.modules.notification.domain;

public enum AlertType {
    // lowest price within the configured window
    REAL_LOW,
    // at or below the target price
    TARGET_HIT,
    // out of stock -> in stock
    BACK_IN_STOCK
}
