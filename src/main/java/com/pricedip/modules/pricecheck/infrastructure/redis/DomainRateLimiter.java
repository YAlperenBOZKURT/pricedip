package com.pricedip.modules.pricecheck.infrastructure.redis;

import com.pricedip.config.PriceDipProperties;
import java.time.Duration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/** One fetch per domain per DOMAIN_RATE_LIMIT_SECONDS, via SET NX PX. */
@Component
public class DomainRateLimiter {

    private final StringRedisTemplate redis;
    private final PriceDipProperties properties;

    public DomainRateLimiter(StringRedisTemplate redis, PriceDipProperties properties) {
        this.redis = redis;
        this.properties = properties;
    }

    public boolean tryAcquire(String domain) {
        Boolean acquired = redis.opsForValue().setIfAbsent(
                "ratelimit:" + domain, "1", Duration.ofSeconds(properties.domainRateLimitSeconds()));
        return Boolean.TRUE.equals(acquired);
    }

    public int retryDelaySeconds() {
        return Math.max(1, properties.domainRateLimitSeconds());
    }
}
