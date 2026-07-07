package com.pricedip.modules.extraction.application;

import com.pricedip.modules.extraction.domain.ExtractedPrice;
import com.pricedip.modules.extraction.domain.ExtractionContext;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class MetaTagExtractorTest {

    private final MetaTagExtractor extractor = new MetaTagExtractor();
    private final ExtractionContext context = ExtractionContext.withoutRule("shop.example.com");

    @Test
    void extractsOpenGraphPriceWithTurkishLocaleFormat() {
        Optional<ExtractedPrice> result = extractor.extract(Fixtures.load("meta-og.html"), context);

        assertThat(result).isPresent();
        assertThat(result.get().price()).isEqualByComparingTo(new BigDecimal("4449.90"));
        assertThat(result.get().currency()).isEqualTo("TRY");
        assertThat(result.get().inStock()).isTrue();
    }

    @Test
    void extractsMicrodataItempropPriceFromContentAttribute() {
        Optional<ExtractedPrice> result = extractor.extract(Fixtures.load("microdata.html"), context);

        assertThat(result).isPresent();
        assertThat(result.get().price()).isEqualByComparingTo(new BigDecimal("59.50"));
        assertThat(result.get().currency()).isEqualTo("EUR");
        assertThat(result.get().inStock()).isTrue();
    }

    @Test
    void extractsIncehesapHiddenMicrodataBlock() {
        // incehesap.com: no JSON-LD; price/currency/availability as microdata
        // meta tags inside a hidden div
        Optional<ExtractedPrice> result = extractor.extract(Fixtures.load("incehesap-microdata.html"), context);

        assertThat(result).isPresent();
        assertThat(result.get().price()).isEqualByComparingTo(new BigDecimal("5099.00"));
        assertThat(result.get().currency()).isEqualTo("TRY");
        assertThat(result.get().inStock()).isTrue();
    }

    @Test
    void returnsEmptyWhenNoMetaPriceExists() {
        assertThat(extractor.extract(Fixtures.load("no-price.html"), context)).isEmpty();
    }
}
