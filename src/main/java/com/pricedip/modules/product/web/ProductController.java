package com.pricedip.modules.product.web;

import com.pricedip.common.util.WindowParser;
import com.pricedip.modules.product.web.dto.CreateProductRequest;
import com.pricedip.modules.product.web.dto.HintRequest;
import com.pricedip.modules.product.web.dto.UpdateProductRequest;
import com.pricedip.modules.product.web.dto.HintVerificationResponse;
import com.pricedip.modules.product.web.dto.PricePointResponse;
import com.pricedip.modules.product.web.dto.ProductDetailResponse;
import com.pricedip.modules.product.web.dto.ProductResponse;
import com.pricedip.modules.product.application.ProductService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
@Profile("api")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    // 202 when newly tracked, 200 when the URL already existed
    @PostMapping
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody CreateProductRequest request) {
        ProductService.CreationResult result = productService.create(request.url(), request.targetPrice());
        return ResponseEntity
                .status(result.created() ? HttpStatus.ACCEPTED : HttpStatus.OK)
                .body(result.product());
    }

    @GetMapping
    public List<ProductResponse> list() {
        return productService.list();
    }

    @GetMapping("/{id}")
    public ProductDetailResponse get(@PathVariable Long id,
                                     @RequestParam(defaultValue = "30d") String window) {
        return productService.get(id, WindowParser.parse(window));
    }

    @GetMapping("/{id}/history")
    public List<PricePointResponse> history(@PathVariable Long id,
                                            @RequestParam(defaultValue = "30d") String window) {
        return productService.history(id, WindowParser.parse(window));
    }

    @PatchMapping("/{id}")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody UpdateProductRequest request) {
        return productService.update(id, request);
    }

    @PostMapping("/{id}/hint")
    public HintVerificationResponse hint(@PathVariable Long id, @Valid @RequestBody HintRequest request) {
        return productService.applyHint(id, request.cssSelector(), request.priceRegex());
    }

    @PostMapping("/{id}/check")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void check(@PathVariable Long id) {
        productService.triggerCheck(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        productService.delete(id);
    }
}
