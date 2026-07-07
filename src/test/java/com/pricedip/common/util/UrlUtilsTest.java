package com.pricedip.common.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class UrlUtilsTest {

    @Test
    void sha256HexMatchesKnownVector() {
        // sha256("abc") - FIPS 180-2 test vector
        assertThat(UrlUtils.sha256Hex("abc"))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }

    @Test
    void sha256HexIsStableAndUrlSensitive() {
        String a = UrlUtils.sha256Hex("https://shop.example.com/p/1");
        assertThat(a).hasSize(64).isEqualTo(UrlUtils.sha256Hex("https://shop.example.com/p/1"));
        assertThat(a).isNotEqualTo(UrlUtils.sha256Hex("https://shop.example.com/p/2"));
    }

    @Test
    void domainOfStripsLeadingWww() {
        assertThat(UrlUtils.domainOf("https://www.shop.example.com/p/1")).isEqualTo("shop.example.com");
        assertThat(UrlUtils.domainOf("https://shop.example.com/p/1")).isEqualTo("shop.example.com");
    }

    @Test
    void domainOfKeepsPortOutAndSubdomainsIn() {
        assertThat(UrlUtils.domainOf("http://api.shop.example.com:8080/x")).isEqualTo("api.shop.example.com");
        assertThat(UrlUtils.domainOf("http://localhost:8888/p")).isEqualTo("localhost");
    }

    @Test
    void domainOfRejectsUrlsWithoutHost() {
        assertThatThrownBy(() -> UrlUtils.domainOf("not-a-url"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("no host");
    }
}
