package com.pricedip.modules.notification.infrastructure;

import com.pricedip.modules.notification.application.Notifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.pricedip.config.PriceDipProperties;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.client.RestClient;

class NotifierFallbackTest {

    private final RestClient restClient = RestClient.create();

    private PriceDipProperties props(String notifier, PriceDipProperties.Notifications notifications) {
        return new PriceDipProperties(
                Duration.ofMinutes(5), 30, Duration.ofDays(3), Duration.ofHours(24), 10, notifier, "en",
                notifications,
                new PriceDipProperties.Fetch(Duration.ofSeconds(10), 2_097_152, "test-agent"));
    }

    private PriceDipProperties.Notifications empty() {
        return new PriceDipProperties.Notifications(null, null, null, null);
    }

    @Test
    void emailWithoutCredentialsFallsBackToNoop() {
        Notifier notifier = NotificationConfig.selectNotifier(
                props("email", empty()), null, "", restClient);
        assertThat(notifier).isInstanceOf(NoopNotifier.class);
    }

    @Test
    void emailWithCredentialsIsSelected() {
        var notifications = new PriceDipProperties.Notifications("me@example.com", null, null, null);
        Notifier notifier = NotificationConfig.selectNotifier(
                props("email", notifications), mock(JavaMailSender.class), "bot@example.com", restClient);
        assertThat(notifier).isInstanceOf(EmailNotifier.class);
    }

    @Test
    void discordWithoutWebhookFallsBackToNoop() {
        Notifier notifier = NotificationConfig.selectNotifier(props("discord", empty()), null, "", restClient);
        assertThat(notifier).isInstanceOf(NoopNotifier.class);
    }

    @Test
    void discordWithWebhookIsSelected() {
        var notifications = new PriceDipProperties.Notifications(
                null, "https://discord.com/api/webhooks/x/y", null, null);
        Notifier notifier = NotificationConfig.selectNotifier(
                props("discord", notifications), null, "", restClient);
        assertThat(notifier).isInstanceOf(DiscordNotifier.class);
    }

    @Test
    void telegramWithPartialCredentialsFallsBackToNoop() {
        var onlyToken = new PriceDipProperties.Notifications(null, null, "12345:token", null);
        Notifier notifier = NotificationConfig.selectNotifier(
                props("telegram", onlyToken), null, "", restClient);
        assertThat(notifier).isInstanceOf(NoopNotifier.class);
    }

    @Test
    void telegramWithFullCredentialsIsSelected() {
        var notifications = new PriceDipProperties.Notifications(null, null, "12345:token", "6789");
        Notifier notifier = NotificationConfig.selectNotifier(
                props("telegram", notifications), null, "", restClient);
        assertThat(notifier).isInstanceOf(TelegramNotifier.class);
    }

    @Test
    void unknownNotifierNameFallsBackToNoop() {
        Notifier notifier = NotificationConfig.selectNotifier(props("carrier-pigeon", empty()), null, "", restClient);
        assertThat(notifier).isInstanceOf(NoopNotifier.class);
    }

    @Test
    void defaultIsNoop() {
        Notifier notifier = NotificationConfig.selectNotifier(props("noop", empty()), null, "", restClient);
        assertThat(notifier).isInstanceOf(NoopNotifier.class);
    }
}
