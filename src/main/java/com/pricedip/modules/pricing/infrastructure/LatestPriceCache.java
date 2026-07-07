package com.pricedip.modules.pricing.infrastructure;

import java.math.BigDecimal;
import java.util.Optional;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/** Latest price per product in Redis, so list views skip the history table. */
@Component
public class LatestPriceCache {

    private final StringRedisTemplate redis;

    public LatestPriceCache(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public void put(Long productId, BigDecimal price) {
        redis.opsForValue().set(key(productId), price.toPlainString());
    }

    public Optional<BigDecimal> get(Long productId) {
        String value = redis.opsForValue().get(key(productId));
        if (value == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(new BigDecimal(value));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    public void evict(Long productId) {
        redis.delete(key(productId));
    }

    private String key(Long productId) {
        return "price:latest:" + productId;
    }
}
