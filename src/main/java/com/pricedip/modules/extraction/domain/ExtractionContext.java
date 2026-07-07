package com.pricedip.modules.extraction.domain;

import com.pricedip.modules.extraction.domain.SelectorRule;
import java.util.Optional;

/** Input for the extractor chain: the product domain plus its learned rule, if any. */
public record ExtractionContext(String domain, Optional<SelectorRule> rule) {

    public static ExtractionContext withoutRule(String domain) {
        return new ExtractionContext(domain, Optional.empty());
    }
}
