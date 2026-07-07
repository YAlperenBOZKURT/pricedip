package com.pricedip.modules.notification.application;

import com.pricedip.modules.notification.domain.Alert;
import com.pricedip.modules.product.domain.Product;

/** Alert texts for every channel, in the language from the LANGUAGE env var (en/tr). */
public final class AlertMessages {

    private final boolean turkish;

    public AlertMessages(String language) {
        this.turkish = "tr".equalsIgnoreCase(language);
    }

    public String subject(Product product, Alert alert) {
        String name = displayName(product);
        if (turkish) {
            return switch (alert.getType()) {
                case REAL_LOW -> "Fiyat dipte: " + name;
                case TARGET_HIT -> "Hedef fiyata ulaşıldı: " + name;
                case BACK_IN_STOCK -> "Tekrar stokta: " + name;
            };
        }
        return switch (alert.getType()) {
            case REAL_LOW -> "Price low: " + name;
            case TARGET_HIT -> "Target price hit: " + name;
            case BACK_IN_STOCK -> "Back in stock: " + name;
        };
    }

    public String body(Product product, Alert alert) {
        String name = displayName(product);
        String price = alert.getPrice().toPlainString()
                + (product.getCurrency() != null ? " " + product.getCurrency() : "");
        String reason;
        if (turkish) {
            reason = switch (alert.getType()) {
                case REAL_LOW -> "takip edilen en düşük fiyat seviyesinde";
                case TARGET_HIT -> "hedef fiyatınıza düştü";
                case BACK_IN_STOCK -> "tekrar stokta";
            };
        } else {
            reason = switch (alert.getType()) {
                case REAL_LOW -> "is at its lowest tracked price";
                case TARGET_HIT -> "dropped to your target price";
                case BACK_IN_STOCK -> "is back in stock";
            };
        }
        return "%s %s: %s%n%s".formatted(name, reason, price, product.getUrl());
    }

    private String displayName(Product product) {
        return product.getTitle() != null ? product.getTitle() : product.getUrl();
    }
}
