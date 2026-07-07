package com.pricedip.modules.extraction.application;

import com.pricedip.modules.extraction.domain.ExtractedPrice;
import com.pricedip.modules.extraction.domain.ExtractionContext;

import static org.assertj.core.api.Assertions.assertThat;

import com.pricedip.modules.extraction.domain.RuleSource;
import com.pricedip.modules.extraction.domain.SelectorRule;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class LearnedRuleExtractorTest {

    private final LearnedRuleExtractor extractor = new LearnedRuleExtractor();

    @Test
    void appliesDomainRuleWithSelectorAndRegex() {
        SelectorRule rule = new SelectorRule("shop.example.com",
                "[data-testid=current-amount]", "Now only ([\\d.,]+)", RuleSource.USER);
        ExtractionContext context = new ExtractionContext("shop.example.com", Optional.of(rule));

        Optional<ExtractedPrice> result = extractor.extract(Fixtures.load("custom-selector.html"), context);

        assertThat(result).isPresent();
        assertThat(result.get().price()).isEqualByComparingTo(new BigDecimal("749.00"));
        assertThat(result.get().extractor()).isEqualTo("learned-rule");
    }

    @Test
    void returnsEmptyWithoutARule() {
        ExtractionContext context = ExtractionContext.withoutRule("shop.example.com");
        assertThat(extractor.extract(Fixtures.load("custom-selector.html"), context)).isEmpty();
    }

    @Test
    void returnsEmptyWhenSelectorMatchesNothing() {
        SelectorRule rule = new SelectorRule("shop.example.com", ".does-not-exist", null, RuleSource.USER);
        ExtractionContext context = new ExtractionContext("shop.example.com", Optional.of(rule));
        assertThat(extractor.extract(Fixtures.load("custom-selector.html"), context)).isEmpty();
    }

    @Test
    void returnsEmptyOnInvalidSelectorOrRegexInsteadOfThrowing() {
        assertThat(LearnedRuleExtractor.applySelector(
                Fixtures.load("custom-selector.html"), "p[", null)).isEmpty();
        assertThat(LearnedRuleExtractor.applySelector(
                Fixtures.load("custom-selector.html"), "[data-testid=current-amount]", "(unclosed")).isEmpty();
    }

    @Test
    void regexWithoutGroupUsesWholeMatch() {
        Optional<BigDecimal> price = LearnedRuleExtractor.applySelector(
                Fixtures.load("custom-selector.html"), "[data-testid=current-amount]", "\\d+\\.\\d{2}");
        assertThat(price).contains(new BigDecimal("749.00"));
    }
}
