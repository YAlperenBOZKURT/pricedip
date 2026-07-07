package com.pricedip.modules.notification.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.pricedip.modules.notification.domain.Alert;
import com.pricedip.modules.notification.domain.AlertType;
import com.pricedip.modules.product.domain.Product;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class AlertMessagesTest {

    private final Product product = product();

    private Product product() {
        Product p = new Product("https://shop.example.com/p/1", "hash", "shop.example.com", null);
        p.setTitle("LG XBoom RNC9");
        p.setCurrency("TRY");
        return p;
    }

    private Alert alert(AlertType type) {
        return new Alert(1L, type, new BigDecimal("14399.00"), Instant.now(), "noop");
    }

    @Test
    void englishIsTheDefaultLanguage() {
        AlertMessages en = new AlertMessages("en");

        assertThat(en.subject(product, alert(AlertType.TARGET_HIT)))
                .isEqualTo("Target price hit: LG XBoom RNC9");
        assertThat(en.body(product, alert(AlertType.TARGET_HIT)))
                .contains("dropped to your target price")
                .contains("14399.00 TRY")
                .contains(product.getUrl());
    }

    @Test
    void turkishTranslationsCoverEveryAlertType() {
        AlertMessages tr = new AlertMessages("tr");

        assertThat(tr.subject(product, alert(AlertType.REAL_LOW))).isEqualTo("Fiyat dipte: LG XBoom RNC9");
        assertThat(tr.subject(product, alert(AlertType.TARGET_HIT))).isEqualTo("Hedef fiyata ulaşıldı: LG XBoom RNC9");
        assertThat(tr.subject(product, alert(AlertType.BACK_IN_STOCK))).isEqualTo("Tekrar stokta: LG XBoom RNC9");

        assertThat(tr.body(product, alert(AlertType.REAL_LOW))).contains("takip edilen en düşük fiyat seviyesinde");
        assertThat(tr.body(product, alert(AlertType.TARGET_HIT)))
                .contains("hedef fiyatınıza düştü")
                .contains("14399.00 TRY")
                .contains(product.getUrl());
        assertThat(tr.body(product, alert(AlertType.BACK_IN_STOCK))).contains("tekrar stokta");
    }

    @Test
    void languageCodeIsCaseInsensitiveAndUnknownFallsBackToEnglish() {
        assertThat(new AlertMessages("TR").subject(product, alert(AlertType.REAL_LOW))).startsWith("Fiyat dipte");
        assertThat(new AlertMessages("de").subject(product, alert(AlertType.REAL_LOW))).startsWith("Price low");
        assertThat(new AlertMessages(null).subject(product, alert(AlertType.REAL_LOW))).startsWith("Price low");
    }

    @Test
    void fallsBackToUrlWhenNoTitleYet() {
        Product untitled = new Product("https://shop.example.com/p/2", "h2", "shop.example.com", null);
        assertThat(new AlertMessages("tr").subject(untitled, alert(AlertType.REAL_LOW)))
                .isEqualTo("Fiyat dipte: https://shop.example.com/p/2");
    }
}
