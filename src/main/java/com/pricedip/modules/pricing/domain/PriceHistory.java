package com.pricedip.modules.pricing.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

/** One row per successful price check. */
@Entity
@Table(name = "price_history")
public class PriceHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(name = "in_stock", nullable = false)
    private boolean inStock;

    @Column(name = "checked_at", nullable = false)
    private Instant checkedAt;

    protected PriceHistory() {
        // for JPA
    }

    public PriceHistory(Long productId, BigDecimal price, boolean inStock, Instant checkedAt) {
        this.productId = productId;
        this.price = price;
        this.inStock = inStock;
        this.checkedAt = checkedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public boolean isInStock() {
        return inStock;
    }

    public Instant getCheckedAt() {
        return checkedAt;
    }
}
