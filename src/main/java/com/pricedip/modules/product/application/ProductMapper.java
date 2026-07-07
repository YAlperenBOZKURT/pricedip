package com.pricedip.modules.product.application;

import com.pricedip.modules.pricing.domain.PriceHistory;
import com.pricedip.modules.product.domain.Product;
import com.pricedip.modules.product.web.dto.PricePointResponse;
import com.pricedip.modules.product.web.dto.ProductResponse;
import java.math.BigDecimal;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ProductMapper {

    @Mapping(target = "currentPrice", source = "currentPrice")
    ProductResponse toResponse(Product product, BigDecimal currentPrice);

    PricePointResponse toPricePoint(PriceHistory history);

    List<PricePointResponse> toPricePoints(List<PriceHistory> history);
}
