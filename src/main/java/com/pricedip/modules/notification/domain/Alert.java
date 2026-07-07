package com.pricedip.modules.notification.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "alerts")
public class Alert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AlertType type;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(name = "sent_at", nullable = false)
    private Instant sentAt;

    @Column(nullable = false, length = 20)
    private String channel;

    protected Alert() {
        // for JPA
    }

    public Alert(Long productId, AlertType type, BigDecimal price, Instant sentAt, String channel) {
        this.productId = productId;
        this.type = type;
        this.price = price;
        this.sentAt = sentAt;
        this.channel = channel;
    }

    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
    }

    public AlertType getType() {
        return type;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public Instant getSentAt() {
        return sentAt;
    }

    public String getChannel() {
        return channel;
    }
}
