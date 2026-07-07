package com.pricedip.modules.extraction.application;

import com.pricedip.modules.extraction.domain.ExtractedPrice;
import com.pricedip.modules.extraction.domain.ExtractionContext;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pricedip.modules.extraction.domain.SelectorRule;
import java.util.List;
import java.util.Optional;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Test;

class PriceExtractionServiceImplTest {

    private final PriceExtractionService service = new PriceExtractionServiceImpl(List.of(
            new LearnedRuleExtractor(),
            new JsonLdExtractor(new ObjectMapper()),
            new MetaTagExtractor(),
            new CssHeuristicExtractor()));

    @Test
    void learnedRuleWinsOverEverythingElse() {
        Document page = Jsoup.parse("""
                <html><head>
                <script type="application/ld+json">
                {"@type":"Product","offers":{"price":"999.00","priceCurrency":"USD"}}
                </script>
                </head><body><span class="real-price">111.00</span></body></html>
                """);
        SelectorRule rule = new SelectorRule("shop.example.com", ".real-price", null, com.pricedip.modules.extraction.domain.RuleSource.USER);

        Optional<ExtractedPrice> result =
                service.extract(page, new ExtractionContext("shop.example.com", Optional.of(rule)));

        assertThat(result).isPresent();
        assertThat(result.get().extractor()).isEqualTo("learned-rule");
        assertThat(result.get().price()).isEqualByComparingTo("111.00");
    }

    @Test
    void jsonLdWinsOverMetaAndHeuristic() {
        Optional<ExtractedPrice> result = service.extract(
                Fixtures.load("jsonld-simple.html"), ExtractionContext.withoutRule("shop.example.com"));

        assertThat(result).isPresent();
        assertThat(result.get().extractor()).isEqualTo("json-ld");
    }

    @Test
    void fallsThroughToHeuristicWhenStructuredDataIsAbsent() {
        Optional<ExtractedPrice> result = service.extract(
                Fixtures.load("css-heuristic.html"), ExtractionContext.withoutRule("shop.example.com"));

        assertThat(result).isPresent();
        assertThat(result.get().extractor()).isEqualTo("css-heuristic");
    }

    @Test
    void reportsHonestEmptyWhenNothingFindsAPrice() {
        Optional<ExtractedPrice> result = service.extract(
                Fixtures.load("no-price.html"), ExtractionContext.withoutRule("shop.example.com"));

        assertThat(result).isEmpty();
    }
}
