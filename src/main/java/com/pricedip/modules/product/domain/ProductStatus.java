package com.pricedip.modules.product.domain;

public enum ProductStatus {
    // checked on schedule
    ACTIVE,
    // automatic extraction failed and no rule exists, a user selector is needed
    NEEDS_HINT,
    // extraction failed even though a rule exists
    EXTRACTION_FAILED,
    // excluded from scheduled checks
    PAUSED
}
