package com.pricedip.modules.extraction.application;

import com.pricedip.modules.extraction.domain.ExtractedPrice;
import com.pricedip.modules.extraction.domain.ExtractionContext;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CssHeuristicExtractorTest {

    private final CssHeuristicExtractor extractor = new CssHeuristicExtractor();
    private final ExtractionContext context = ExtractionContext.withoutRule("shop.example.com");

    @Test
    void extractsFromCommonPriceClass() {
        Optional<ExtractedPrice> result = extractor.extract(Fixtures.load("css-heuristic.html"), context);

        assertThat(result).isPresent();
        assertThat(result.get().price()).isEqualByComparingTo(new BigDecimal("1234.56"));
    }

    @Test
    void returnsEmptyInsteadOfGuessingWhenNothingMatches() {
        assertThat(extractor.extract(Fixtures.load("no-price.html"), context)).isEmpty();
    }
}
