package com.pricedip.modules.product.application;

import com.pricedip.modules.product.web.dto.UpdateProductRequest;
import com.pricedip.modules.product.web.dto.HintVerificationResponse;
import com.pricedip.modules.product.web.dto.PricePointResponse;
import com.pricedip.modules.product.web.dto.ProductDetailResponse;
import com.pricedip.modules.product.web.dto.ProductResponse;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;

/** Product management. Only DTOs cross this boundary. */
public interface ProductService {

    CreationResult create(String url, BigDecimal targetPrice);

    List<ProductResponse> list();

    ProductDetailResponse get(Long id, Duration window);

    List<PricePointResponse> history(Long id, Duration window);

    ProductResponse update(Long id, UpdateProductRequest request);

    void delete(Long id);

    void triggerCheck(Long id);

    HintVerificationResponse applyHint(Long id, String cssSelector, String priceRegex);

    /** created=false means the URL was already tracked. */
    record CreationResult(ProductResponse product, boolean created) {
    }
}
