package com.pricedip.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** All PriceDip settings, bound from pricedip.* keys (which read environment variables). */
@ConfigurationProperties(prefix = "pricedip")
public record PriceDipProperties(
        @DefaultValue("PT5M") Duration checkInterval,
        @DefaultValue("30") int realLowWindowDays,
        @DefaultValue("P3D") Duration realLowMinHistory,
        @DefaultValue("PT24H") Duration alertCooldown,
        @DefaultValue("10") int domainRateLimitSeconds,
        @DefaultValue("noop") String notifier,
        @DefaultValue("en") String language,
        @DefaultValue Notifications notifications,
        @DefaultValue Fetch fetch) {

    public record Notifications(
            String mailTo,
            String discordWebhookUrl,
            String telegramBotToken,
            String telegramChatId) {
    }

    public record Fetch(
            @DefaultValue("10s") Duration timeout,
            @DefaultValue("2097152") int maxBodyBytes,
            @DefaultValue("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Safari/537.36 PriceDip/0.1")
            String userAgent) {
    }
}
