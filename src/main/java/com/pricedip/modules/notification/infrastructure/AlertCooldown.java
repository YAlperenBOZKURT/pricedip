package com.pricedip.modules.notification.infrastructure;

import com.pricedip.config.PriceDipProperties;
import com.pricedip.modules.notification.domain.AlertType;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/** Mute window per product+alert type (alert:cooldown:{id}:{type}). */
@Component
public class AlertCooldown {

    private final StringRedisTemplate redis;
    private final PriceDipProperties properties;

    public AlertCooldown(StringRedisTemplate redis, PriceDipProperties properties) {
        this.redis = redis;
        this.properties = properties;
    }

    /** True when no cooldown was active; atomically starts the cooldown. */
    public boolean tryAcquire(Long productId, AlertType type) {
        Boolean acquired = redis.opsForValue().setIfAbsent(
                "alert:cooldown:" + productId + ":" + type, "1", properties.alertCooldown());
        return Boolean.TRUE.equals(acquired);
    }
}
