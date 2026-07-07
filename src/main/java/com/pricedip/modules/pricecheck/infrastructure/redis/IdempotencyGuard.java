package com.pricedip.modules.pricecheck.infrastructure.redis;

import java.time.Duration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/** Redis lock (check:lock:{id}) held while a product is being checked. TTL covers worker crashes. */
@Component
public class IdempotencyGuard {

    static final Duration LOCK_TTL = Duration.ofSeconds(30);

    private final StringRedisTemplate redis;

    public IdempotencyGuard(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public boolean tryAcquire(Long productId) {
        Boolean acquired = redis.opsForValue().setIfAbsent(key(productId), "1", LOCK_TTL);
        return Boolean.TRUE.equals(acquired);
    }

    public void release(Long productId) {
        redis.delete(key(productId));
    }

    private String key(Long productId) {
        return "check:lock:" + productId;
    }
}
