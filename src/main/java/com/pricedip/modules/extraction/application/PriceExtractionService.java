package com.pricedip.modules.extraction.application;

import com.pricedip.modules.extraction.domain.ExtractedPrice;
import com.pricedip.modules.extraction.domain.ExtractionContext;

import java.util.Optional;
import org.jsoup.nodes.Document;

/** Runs the extractor chain. An empty result means "could not read a price". */
public interface PriceExtractionService {

    Optional<ExtractedPrice> extract(Document document, ExtractionContext context);
}
