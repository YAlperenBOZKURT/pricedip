package com.pricedip.modules.extraction.domain;

import org.jsoup.nodes.Document;

/** Result of fetching a product page. */
public sealed interface FetchResult {

    record Success(Document document) implements FetchResult {
    }

    record TransientFailure(String reason) implements FetchResult {
    }

    record PermanentFailure(String reason) implements FetchResult {
    }
}
