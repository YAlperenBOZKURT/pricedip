package com.pricedip.modules.extraction.infrastructure;

import com.pricedip.modules.extraction.domain.FetchResult;

import com.pricedip.config.PriceDipProperties;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.concurrent.ThreadLocalRandom;
import org.jsoup.HttpStatusException;
import org.jsoup.Jsoup;
import org.jsoup.UnsupportedMimeTypeException;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Downloads product pages with Jsoup: timeout, body size cap, browser UA, small random delay. */
@Component
public class PageFetcher {

    private static final Logger log = LoggerFactory.getLogger(PageFetcher.class);
    private static final int MAX_JITTER_MS = 500;

    private final PriceDipProperties properties;

    public PageFetcher(PriceDipProperties properties) {
        this.properties = properties;
    }

    public FetchResult fetch(String url) {
        jitter();
        try {
            Document document = Jsoup.connect(url)
                    .userAgent(properties.fetch().userAgent())
                    .timeout((int) properties.fetch().timeout().toMillis())
                    .maxBodySize(properties.fetch().maxBodyBytes())
                    .followRedirects(true)
                    .get();
            return new FetchResult.Success(document);
        } catch (HttpStatusException e) {
            int status = e.getStatusCode();
            String reason = "HTTP " + status;
            if (status == 429 || status >= 500) {
                return new FetchResult.TransientFailure(reason);
            }
            return new FetchResult.PermanentFailure(reason);
        } catch (UnsupportedMimeTypeException e) {
            return new FetchResult.PermanentFailure("Not an HTML page: " + e.getMimeType());
        } catch (SocketTimeoutException e) {
            return new FetchResult.TransientFailure("Timeout after " + properties.fetch().timeout());
        } catch (IOException e) {
            return new FetchResult.TransientFailure("I/O error: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            return new FetchResult.PermanentFailure("Malformed URL: " + e.getMessage());
        }
    }

    private void jitter() {
        try {
            Thread.sleep(ThreadLocalRandom.current().nextInt(MAX_JITTER_MS));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
