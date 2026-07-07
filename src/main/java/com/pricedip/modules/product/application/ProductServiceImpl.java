package com.pricedip.modules.product.application;

import com.pricedip.common.util.UrlUtils;
import com.pricedip.modules.product.web.dto.UpdateProductRequest;
import com.pricedip.modules.product.web.dto.HintVerificationResponse;
import com.pricedip.modules.product.web.dto.PricePointResponse;
import com.pricedip.modules.product.web.dto.ProductDetailResponse;
import com.pricedip.modules.product.web.dto.ProductResponse;
import com.pricedip.modules.pricing.domain.PriceHistory;
import com.pricedip.modules.product.domain.Product;
import com.pricedip.modules.product.domain.ProductStatus;
import com.pricedip.modules.extraction.domain.RuleSource;
import com.pricedip.modules.extraction.domain.SelectorRule;
import com.pricedip.modules.product.domain.HintVerificationException;
import com.pricedip.modules.product.domain.ProductNotFoundException;
import com.pricedip.modules.extraction.domain.FetchResult;
import com.pricedip.modules.extraction.application.LearnedRuleExtractor;
import com.pricedip.modules.extraction.infrastructure.PageFetcher;
import com.pricedip.modules.pricing.infrastructure.LatestPriceCache;
import com.pricedip.modules.product.application.ProductMapper;
import com.pricedip.modules.pricecheck.infrastructure.messaging.CheckJobProducer;
import com.pricedip.modules.pricing.infrastructure.PriceHistoryRepository;
import com.pricedip.modules.product.infrastructure.ProductRepository;
import com.pricedip.modules.extraction.infrastructure.SelectorRuleRepository;
import com.pricedip.modules.product.application.ProductService;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductServiceImpl implements ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductServiceImpl.class);

    private final ProductRepository productRepository;
    private final PriceHistoryRepository priceHistoryRepository;
    private final SelectorRuleRepository selectorRuleRepository;
    private final LatestPriceCache latestPriceCache;
    private final CheckJobProducer checkJobProducer;
    private final PageFetcher pageFetcher;
    private final ProductMapper mapper;

    public ProductServiceImpl(ProductRepository productRepository,
                              PriceHistoryRepository priceHistoryRepository,
                              SelectorRuleRepository selectorRuleRepository,
                              LatestPriceCache latestPriceCache,
                              CheckJobProducer checkJobProducer,
                              PageFetcher pageFetcher,
                              ProductMapper mapper) {
        this.productRepository = productRepository;
        this.priceHistoryRepository = priceHistoryRepository;
        this.selectorRuleRepository = selectorRuleRepository;
        this.latestPriceCache = latestPriceCache;
        this.checkJobProducer = checkJobProducer;
        this.pageFetcher = pageFetcher;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public CreationResult create(String url, BigDecimal targetPrice) {
        String normalizedUrl = url.trim();
        String hash = UrlUtils.sha256Hex(normalizedUrl);

        Optional<Product> existing = productRepository.findByUrlHash(hash);
        if (existing.isPresent()) {
            return new CreationResult(toResponse(existing.get()), false);
        }

        Product product = new Product(normalizedUrl, hash, UrlUtils.domainOf(normalizedUrl), targetPrice);
        product = productRepository.save(product);
        checkJobProducer.publishAfterCommit(product.getId()); // first check right away
        log.info("Tracking new product {} ({})", product.getId(), product.getDomain());
        return new CreationResult(toResponse(product), true);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> list() {
        return productRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProductDetailResponse get(Long id, Duration window) {
        Product product = load(id);
        return new ProductDetailResponse(toResponse(product), mapper.toPricePoints(historyRows(id, window)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PricePointResponse> history(Long id, Duration window) {
        load(id); // 404 if unknown
        return mapper.toPricePoints(historyRows(id, window));
    }

    @Override
    @Transactional
    public ProductResponse update(Long id, UpdateProductRequest request) {
        Product product = load(id);
        if (Boolean.TRUE.equals(request.clearTargetPrice())) {
            product.setTargetPrice(null);
        } else if (request.targetPrice() != null) {
            product.setTargetPrice(request.targetPrice());
        }
        if (request.paused() != null) {
            product.setStatus(request.paused() ? ProductStatus.PAUSED : ProductStatus.ACTIVE);
        }
        return toResponse(product);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Product product = load(id);
        productRepository.delete(product);
        latestPriceCache.evict(id);
    }

    @Override
    public void triggerCheck(Long id) {
        load(id); // 404 if unknown
        checkJobProducer.publish(id);
    }

    @Override
    @Transactional
    public HintVerificationResponse applyHint(Long id, String cssSelector, String priceRegex) {
        Product product = load(id);

        FetchResult fetched = pageFetcher.fetch(product.getUrl());
        if (!(fetched instanceof FetchResult.Success(Document document))) {
            String reason = switch (fetched) {
                case FetchResult.TransientFailure(String r) -> r;
                case FetchResult.PermanentFailure(String r) -> r;
                default -> "unknown";
            };
            throw new HintVerificationException("Could not fetch the page to verify the selector: " + reason);
        }

        Optional<BigDecimal> price = LearnedRuleExtractor.applySelector(document, cssSelector, priceRegex);
        if (price.isEmpty()) {
            throw new HintVerificationException(
                    "The selector did not yield a readable price on the live page, rule not stored");
        }

        SelectorRule rule = selectorRuleRepository.findByDomain(product.getDomain())
                .map(existing -> {
                    existing.setCssSelector(cssSelector);
                    existing.setPriceRegex(priceRegex);
                    return existing;
                })
                .orElseGet(() -> new SelectorRule(product.getDomain(), cssSelector, priceRegex, RuleSource.USER));
        selectorRuleRepository.save(rule);

        product.setStatus(ProductStatus.ACTIVE);
        checkJobProducer.publishAfterCommit(product.getId()); // re-check right away with the new rule

        return new HintVerificationResponse(price.get(), true,
                "Rule stored for domain '%s'; every product on this domain now benefits from it"
                        .formatted(product.getDomain()));
    }

    private List<PriceHistory> historyRows(Long id, Duration window) {
        return priceHistoryRepository
                .findByProductIdAndCheckedAtAfterOrderByCheckedAtAsc(id, Instant.now().minus(window));
    }

    private Product load(Long id) {
        return productRepository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
    }

    private ProductResponse toResponse(Product product) {
        BigDecimal currentPrice = latestPriceCache.get(product.getId())
                .or(() -> priceHistoryRepository.findTopByProductIdOrderByCheckedAtDesc(product.getId())
                        .map(PriceHistory::getPrice))
                .orElse(null);
        return mapper.toResponse(product, currentPrice);
    }
}
