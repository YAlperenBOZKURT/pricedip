package com.pricedip.modules.extraction.domain;

import java.util.Optional;
import org.jsoup.nodes.Document;

/** One extraction strategy. Returns empty when the page has no clear price, never a guess. */
public interface PriceExtractor {

    Optional<ExtractedPrice> extract(Document document, ExtractionContext context);

    String name();
}
