package com.pricedip.modules.extraction.application;

import com.pricedip.modules.extraction.domain.ExtractedPrice;
import com.pricedip.modules.extraction.domain.ExtractionContext;
import com.pricedip.modules.extraction.domain.PriceExtractor;
import com.pricedip.modules.extraction.domain.PriceParser;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Applies the user-verified selector rule for the product domain. Runs first in the chain. */
@Component
@Order(10)
public class LearnedRuleExtractor implements PriceExtractor {

    @Override
    public Optional<ExtractedPrice> extract(Document document, ExtractionContext context) {
        return context.rule()
                .flatMap(rule -> applySelector(document, rule.getCssSelector(), rule.getPriceRegex()))
                .map(price -> new ExtractedPrice(price, null, null, name()));
    }

    // also used by hint verification, before any rule exists
    public static Optional<BigDecimal> applySelector(Document document, String cssSelector, String priceRegex) {
        Element element;
        try {
            element = document.selectFirst(cssSelector);
        } catch (org.jsoup.select.Selector.SelectorParseException e) {
            return Optional.empty();
        }
        if (element == null) {
            return Optional.empty();
        }
        String text = element.hasAttr("content") ? element.attr("content") : element.text();
        if (priceRegex != null && !priceRegex.isBlank()) {
            try {
                Matcher m = Pattern.compile(priceRegex).matcher(text);
                if (!m.find()) {
                    return Optional.empty();
                }
                text = m.groupCount() >= 1 ? m.group(1) : m.group();
            } catch (java.util.regex.PatternSyntaxException e) {
                return Optional.empty();
            }
        }
        return PriceParser.parse(text);
    }

    @Override
    public String name() {
        return "learned-rule";
    }
}
