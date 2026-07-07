package com.pricedip.modules.extraction.application;

import com.pricedip.modules.extraction.domain.ExtractedPrice;
import com.pricedip.modules.extraction.domain.ExtractionContext;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class JsonLdExtractorTest {

    private final JsonLdExtractor extractor = new JsonLdExtractor(new ObjectMapper());
    private final ExtractionContext context = ExtractionContext.withoutRule("shop.example.com");

    @Test
    void extractsSimpleProductWithNumericPrice() {
        Optional<ExtractedPrice> result = extractor.extract(Fixtures.load("jsonld-simple.html"), context);

        assertThat(result).isPresent();
        assertThat(result.get().price()).isEqualByComparingTo(new BigDecimal("129.99"));
        assertThat(result.get().currency()).isEqualTo("USD");
        assertThat(result.get().inStock()).isTrue();
    }

    @Test
    void extractsProductNestedInGraphWithTypeArrayOffersArrayAndLocalePrice() {
        Optional<ExtractedPrice> result = extractor.extract(Fixtures.load("jsonld-graph.html"), context);

        assertThat(result).isPresent();
        assertThat(result.get().price()).isEqualByComparingTo(new BigDecimal("1299.00"));
        assertThat(result.get().currency()).isEqualTo("TRY");
        assertThat(result.get().inStock()).isFalse();
    }

    @Test
    void extractsAggregateOfferLowPriceFromRootArray() {
        Optional<ExtractedPrice> result = extractor.extract(Fixtures.load("jsonld-aggregate.html"), context);

        assertThat(result).isPresent();
        assertThat(result.get().price()).isEqualByComparingTo(new BigDecimal("89.90"));
        assertThat(result.get().currency()).isEqualTo("EUR");
    }

    @Test
    void extractsAkakceComparisonPageLowestOfferWithNestedCurrencyAndAvailability() {
        // akakce.com (price comparison): AggregateOffer carries lowPrice, but
        // priceCurrency/availability sit only on the nested per-shop offers
        Optional<ExtractedPrice> result = extractor.extract(Fixtures.load("akakce-aggregate.html"), context);

        assertThat(result).isPresent();
        assertThat(result.get().price()).isEqualByComparingTo(new BigDecimal("14399.00"));
        assertThat(result.get().currency()).isEqualTo("TRY");
        assertThat(result.get().inStock()).isTrue();
    }

    @Test
    void extractsAkakceProductGroupPageWhereAggregateOfferSitsOnTheGroup() {
        // newer akakce markup: root @type is ProductGroup, not Product
        Optional<ExtractedPrice> result = extractor.extract(Fixtures.load("akakce-productgroup.html"), context);

        assertThat(result).isPresent();
        assertThat(result.get().price()).isEqualByComparingTo(new BigDecimal("54879.02"));
        assertThat(result.get().currency()).isEqualTo("TRY");
        assertThat(result.get().inStock()).isTrue();
    }

    @Test
    void returnsEmptyWhenPageHasNoJsonLdProduct() {
        assertThat(extractor.extract(Fixtures.load("no-price.html"), context)).isEmpty();
        assertThat(extractor.extract(Fixtures.load("css-heuristic.html"), context)).isEmpty();
    }
}
