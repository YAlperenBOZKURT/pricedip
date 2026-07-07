package com.pricedip.modules.product.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.pricedip.modules.product.web.dto.UpdateProductRequest;
import com.pricedip.modules.product.web.dto.ProductResponse;
import com.pricedip.modules.product.domain.Product;
import com.pricedip.modules.product.domain.ProductStatus;
import com.pricedip.modules.product.domain.ProductNotFoundException;
import com.pricedip.modules.extraction.infrastructure.PageFetcher;
import com.pricedip.modules.pricing.infrastructure.LatestPriceCache;
import com.pricedip.modules.product.application.ProductMapper;
import com.pricedip.modules.product.application.ProductMapperImpl;
import com.pricedip.modules.pricecheck.infrastructure.messaging.CheckJobProducer;
import com.pricedip.modules.pricing.infrastructure.PriceHistoryRepository;
import com.pricedip.modules.product.infrastructure.ProductRepository;
import com.pricedip.modules.extraction.infrastructure.SelectorRuleRepository;
import com.pricedip.modules.product.application.ProductService;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProductServiceImplTest {

    private ProductRepository productRepository;
    private PriceHistoryRepository priceHistoryRepository;
    private ProductService service;

    private final Product product = new Product(
            "https://shop.example.com/p/1", "hash", "shop.example.com", new BigDecimal("100.00"));

    @BeforeEach
    void setUp() {
        productRepository = mock(ProductRepository.class);
        priceHistoryRepository = mock(PriceHistoryRepository.class);
        LatestPriceCache latestPriceCache = mock(LatestPriceCache.class);
        ProductMapper mapper = new ProductMapperImpl();

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(latestPriceCache.get(any())).thenReturn(Optional.empty());
        when(priceHistoryRepository.findTopByProductIdOrderByCheckedAtDesc(any()))
                .thenReturn(Optional.empty());

        service = new ProductServiceImpl(productRepository, priceHistoryRepository,
                mock(SelectorRuleRepository.class), latestPriceCache,
                mock(CheckJobProducer.class), mock(PageFetcher.class), mapper);
    }

    @Test
    void updateChangesTargetPriceAfterCreation() {
        ProductResponse response = service.update(1L,
                new UpdateProductRequest(new BigDecimal("79.90"), null, null));

        assertThat(response.targetPrice()).isEqualByComparingTo(new BigDecimal("79.90"));
        assertThat(product.getTargetPrice()).isEqualByComparingTo(new BigDecimal("79.90"));
    }

    @Test
    void updateWithoutTargetFieldLeavesTargetUntouched() {
        service.update(1L, new UpdateProductRequest(null, null, true));

        assertThat(product.getTargetPrice()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(product.getStatus()).isEqualTo(ProductStatus.PAUSED);
    }

    @Test
    void clearTargetPriceFlagRemovesTargetAndWinsOverSuppliedValue() {
        ProductResponse response = service.update(1L,
                new UpdateProductRequest(new BigDecimal("50.00"), true, null));

        assertThat(response.targetPrice()).isNull();
        assertThat(product.getTargetPrice()).isNull();
    }

    @Test
    void updateNeverTouchesPriceHistory() {
        service.update(1L, new UpdateProductRequest(new BigDecimal("42.00"), null, null));

        verify(priceHistoryRepository, never()).delete(any());
        verify(priceHistoryRepository, never()).deleteAll();
        verify(priceHistoryRepository, never()).deleteAll(any());
        verify(priceHistoryRepository, never()).save(any());
    }

    @Test
    void updateUnknownProductThrowsNotFound() {
        assertThatThrownBy(() -> service.update(99L,
                new UpdateProductRequest(new BigDecimal("10.00"), null, null)))
                .isInstanceOf(ProductNotFoundException.class);
    }
}
