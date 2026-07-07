package com.pricedip.modules.extraction.application;

import com.pricedip.modules.extraction.domain.ExtractedPrice;
import com.pricedip.modules.extraction.domain.ExtractionContext;
import com.pricedip.modules.extraction.domain.PriceExtractor;

import java.util.List;
import java.util.Optional;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PriceExtractionServiceImpl implements PriceExtractionService {

    private static final Logger log = LoggerFactory.getLogger(PriceExtractionServiceImpl.class);

    private final List<PriceExtractor> extractors;

    public PriceExtractionServiceImpl(List<PriceExtractor> extractors) {
        this.extractors = extractors;
    }

    @Override
    public Optional<ExtractedPrice> extract(Document document, ExtractionContext context) {
        for (PriceExtractor extractor : extractors) {
            Optional<ExtractedPrice> result = extractor.extract(document, context);
            if (result.isPresent()) {
                log.debug("Extractor '{}' found price {} for domain {}",
                        extractor.name(), result.get().price(), context.domain());
                return result;
            }
        }
        log.debug("No extractor found a price for domain {}", context.domain());
        return Optional.empty();
    }
}
