package com.pricedip.modules.extraction.application;

import com.pricedip.modules.extraction.domain.ExtractedPrice;
import com.pricedip.modules.extraction.domain.ExtractionContext;
import com.pricedip.modules.extraction.domain.PriceExtractor;
import com.pricedip.modules.extraction.domain.PriceParser;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Last resort: a fixed list of common price selectors, first parseable match wins. */
@Component
@Order(40)
public class CssHeuristicExtractor implements PriceExtractor {

    private static final List<String> COMMON_PRICE_SELECTORS = List.of(
            ".product-price",
            ".price-current",
            ".current-price",
            ".sale-price",
            ".price__current",
            ".prc-dsc",              // trendyol
            "#priceblock_ourprice",  // amazon (legacy)
            ".a-price .a-offscreen", // amazon
            ".price");

    @Override
    public Optional<ExtractedPrice> extract(Document document, ExtractionContext context) {
        for (String selector : COMMON_PRICE_SELECTORS) {
            for (Element element : document.select(selector)) {
                Optional<BigDecimal> price = PriceParser.parse(element.text());
                if (price.isPresent()) {
                    return Optional.of(new ExtractedPrice(price.get(), null, null, name()));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public String name() {
        return "css-heuristic";
    }
}
