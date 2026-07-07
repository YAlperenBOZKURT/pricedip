package com.pricedip.modules.pricing.application;

import com.pricedip.modules.product.domain.Product;
import java.math.BigDecimal;

/** Decides after a successful check whether a real deal appeared. */
public interface DealEvaluationService {

    void evaluate(Product product, BigDecimal currentPrice, Boolean previousInStock, boolean nowInStock);
}
