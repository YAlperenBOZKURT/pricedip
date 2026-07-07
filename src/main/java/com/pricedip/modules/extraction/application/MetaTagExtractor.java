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

/** Extracts prices from og/product meta tags and schema.org microdata. */
@Component
@Order(30)
public class MetaTagExtractor implements PriceExtractor {

    private static final List<String> PRICE_SELECTORS = List.of(
            "meta[property=og:price:amount]",
            "meta[property=product:price:amount]",
            "meta[itemprop=price]",
            "[itemprop=price]");

    private static final List<String> CURRENCY_SELECTORS = List.of(
            "meta[property=og:price:currency]",
            "meta[property=product:price:currency]",
            "meta[itemprop=priceCurrency]",
            "[itemprop=priceCurrency]");

    @Override
    public Optional<ExtractedPrice> extract(Document document, ExtractionContext context) {
        for (String selector : PRICE_SELECTORS) {
            Element element = document.selectFirst(selector);
            if (element == null) {
                continue;
            }
            Optional<BigDecimal> price = PriceParser.parse(valueOf(element));
            if (price.isPresent()) {
                return Optional.of(new ExtractedPrice(price.get(), findCurrency(document),
                        findAvailability(document), name()));
            }
        }
        return Optional.empty();
    }

    private String valueOf(Element element) {
        return element.hasAttr("content") ? element.attr("content") : element.text();
    }

    private String findCurrency(Document document) {
        for (String selector : CURRENCY_SELECTORS) {
            Element element = document.selectFirst(selector);
            if (element != null) {
                String value = valueOf(element).trim();
                if (!value.isEmpty()) {
                    return value;
                }
            }
        }
        return null;
    }

    private Boolean findAvailability(Document document) {
        Element element = document.selectFirst("meta[property=og:availability], [itemprop=availability]");
        if (element == null) {
            return null;
        }
        String value = element.hasAttr("href") ? element.attr("href") : valueOf(element);
        if (value.contains("InStock") || value.equalsIgnoreCase("instock")) {
            return true;
        }
        if (value.contains("OutOfStock") || value.equalsIgnoreCase("oos") || value.contains("SoldOut")) {
            return false;
        }
        return null;
    }

    @Override
    public String name() {
        return "meta-tag";
    }
}
