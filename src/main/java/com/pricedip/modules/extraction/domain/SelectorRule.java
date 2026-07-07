package com.pricedip.modules.extraction.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

/** Learned extraction rule, keyed by domain so one selector covers the whole shop. */
@Entity
@Table(name = "selector_rules")
public class SelectorRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String domain;

    @Column(name = "css_selector", nullable = false)
    private String cssSelector;

    @Column(name = "price_regex")
    private String priceRegex;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private RuleSource source = RuleSource.USER;

    @Column(name = "verified_count", nullable = false)
    private int verifiedCount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected SelectorRule() {
        // for JPA
    }

    public SelectorRule(String domain, String cssSelector, String priceRegex, RuleSource source) {
        this.domain = domain;
        this.cssSelector = cssSelector;
        this.priceRegex = priceRegex;
        this.source = source;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getDomain() {
        return domain;
    }

    public String getCssSelector() {
        return cssSelector;
    }

    public void setCssSelector(String cssSelector) {
        this.cssSelector = cssSelector;
    }

    public String getPriceRegex() {
        return priceRegex;
    }

    public void setPriceRegex(String priceRegex) {
        this.priceRegex = priceRegex;
    }

    public RuleSource getSource() {
        return source;
    }

    public int getVerifiedCount() {
        return verifiedCount;
    }

    public void incrementVerifiedCount() {
        this.verifiedCount++;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
