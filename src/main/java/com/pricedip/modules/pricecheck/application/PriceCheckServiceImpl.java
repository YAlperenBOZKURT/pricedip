package com.pricedip.modules.pricecheck.application;

import com.pricedip.modules.pricing.domain.PriceHistory;
import com.pricedip.modules.product.domain.Product;
import com.pricedip.modules.product.domain.ProductStatus;
import com.pricedip.modules.extraction.domain.SelectorRule;
import com.pricedip.modules.pricecheck.domain.TransientCheckException;
import com.pricedip.modules.extraction.domain.ExtractedPrice;
import com.pricedip.modules.extraction.domain.ExtractionContext;
import com.pricedip.modules.extraction.domain.FetchResult;
import com.pricedip.modules.extraction.infrastructure.PageFetcher;
import com.pricedip.modules.extraction.application.PriceExtractionService;
import com.pricedip.modules.pricecheck.infrastructure.redis.DomainRateLimiter;
import com.pricedip.modules.pricecheck.infrastructure.redis.IdempotencyGuard;
import com.pricedip.modules.pricing.infrastructure.LatestPriceCache;
import com.pricedip.modules.pricecheck.infrastructure.messaging.CheckJobProducer;
import com.pricedip.modules.pricing.infrastructure.PriceHistoryRepository;
import com.pricedip.modules.product.infrastructure.ProductRepository;
import com.pricedip.modules.extraction.infrastructure.SelectorRuleRepository;
import com.pricedip.modules.pricing.application.DealEvaluationService;
import com.pricedip.modules.pricecheck.application.PriceCheckService;
import java.time.Instant;
import java.util.Optional;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Check pipeline: rate limit -> idempotency lock -> fetch -> extract -> record.
 * A history row is only written when a price was actually found; extraction
 * failure marks the product NEEDS_HINT or EXTRACTION_FAILED, never a fake 0.
 */
@Service
public class PriceCheckServiceImpl implements PriceCheckService {

    private static final Logger log = LoggerFactory.getLogger(PriceCheckServiceImpl.class);

    private final ProductRepository productRepository;
    private final PriceHistoryRepository priceHistoryRepository;
    private final SelectorRuleRepository selectorRuleRepository;
    private final PageFetcher pageFetcher;
    private final PriceExtractionService extractionService;
    private final DomainRateLimiter rateLimiter;
    private final IdempotencyGuard idempotencyGuard;
    private final LatestPriceCache latestPriceCache;
    private final CheckJobProducer checkJobProducer;
    private final DealEvaluationService dealEvaluationService;

    public PriceCheckServiceImpl(ProductRepository productRepository,
                                 PriceHistoryRepository priceHistoryRepository,
                                 SelectorRuleRepository selectorRuleRepository,
                                 PageFetcher pageFetcher,
                                 PriceExtractionService extractionService,
                                 DomainRateLimiter rateLimiter,
                                 IdempotencyGuard idempotencyGuard,
                                 LatestPriceCache latestPriceCache,
                                 CheckJobProducer checkJobProducer,
                                 DealEvaluationService dealEvaluationService) {
        this.productRepository = productRepository;
        this.priceHistoryRepository = priceHistoryRepository;
        this.selectorRuleRepository = selectorRuleRepository;
        this.pageFetcher = pageFetcher;
        this.extractionService = extractionService;
        this.rateLimiter = rateLimiter;
        this.idempotencyGuard = idempotencyGuard;
        this.latestPriceCache = latestPriceCache;
        this.checkJobProducer = checkJobProducer;
        this.dealEvaluationService = dealEvaluationService;
    }

    @Override
    @Transactional
    public void checkProduct(Long productId) {
        Optional<Product> found = productRepository.findById(productId);
        if (found.isEmpty()) {
            log.warn("Check job for unknown product {}, dropping", productId);
            return;
        }
        Product product = found.get();
        if (product.getStatus() == ProductStatus.PAUSED) {
            return;
        }

        if (!rateLimiter.tryAcquire(product.getDomain())) {
            checkJobProducer.publishDelayed(productId, rateLimiter.retryDelaySeconds());
            return;
        }
        if (!idempotencyGuard.tryAcquire(productId)) {
            log.debug("Duplicate delivery for product {}, skipping", productId);
            return;
        }

        // release afterwards so retries and follow-up checks are not blocked
        try {
            runCheck(product);
        } finally {
            idempotencyGuard.release(productId);
        }
    }

    private void runCheck(Product product) {
        FetchResult fetched = pageFetcher.fetch(product.getUrl());
        switch (fetched) {
            case FetchResult.TransientFailure(String reason) ->
                    throw new TransientCheckException("Fetch of %s failed: %s".formatted(product.getUrl(), reason));
            case FetchResult.PermanentFailure(String reason) -> {
                log.warn("Permanent fetch failure for product {} ({}): {}",
                        product.getId(), product.getUrl(), reason);
                markFailed(product);
            }
            case FetchResult.Success(Document document) -> extractAndRecord(product, document);
        }
    }

    private void extractAndRecord(Product product, Document document) {
        Optional<SelectorRule> rule = selectorRuleRepository.findByDomain(product.getDomain());
        Optional<ExtractedPrice> extracted =
                extractionService.extract(document, new ExtractionContext(product.getDomain(), rule));

        if (extracted.isEmpty()) {
            log.info("No price found for product {} ({})", product.getId(), product.getUrl());
            markFailed(product);
            return;
        }

        ExtractedPrice price = extracted.get();
        if (rule.isPresent() && "learned-rule".equals(price.extractor())) {
            rule.get().incrementVerifiedCount();
        }

        boolean inStock = price.inStock() == null || price.inStock();
        Boolean previousInStock = product.getInStock();
        Instant now = Instant.now();
        priceHistoryRepository.save(new PriceHistory(product.getId(), price.price(), inStock, now));
        latestPriceCache.put(product.getId(), price.price());

        product.setLastCheckedAt(now);
        product.setStatus(ProductStatus.ACTIVE); // a working check heals failed states
        product.setInStock(inStock);
        if (price.currency() != null) {
            product.setCurrency(price.currency());
        }
        if (product.getTitle() == null && !document.title().isBlank()) {
            product.setTitle(document.title().trim());
        }
        log.info("Recorded price {} {} for product {} via {}",
                price.price(), price.currency() != null ? price.currency() : "?",
                product.getId(), price.extractor());

        dealEvaluationService.evaluate(product, price.price(), previousInStock, inStock);
    }

    // no usable price this round; without a rule a user hint could fix it
    private void markFailed(Product product) {
        boolean hasRule = selectorRuleRepository.findByDomain(product.getDomain()).isPresent();
        product.setStatus(hasRule ? ProductStatus.EXTRACTION_FAILED : ProductStatus.NEEDS_HINT);
        product.setLastCheckedAt(Instant.now());
    }
}
