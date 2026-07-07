package com.pricedip.modules.notification.infrastructure;

import com.pricedip.modules.notification.application.AlertMessages;
import com.pricedip.modules.notification.application.Notifier;

import com.pricedip.config.PriceDipProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.client.RestClient;

/** Picks the channel from NOTIFIER. Missing credentials fall back to noop instead of crashing. */
@Configuration
public class NotificationConfig {

    private static final Logger log = LoggerFactory.getLogger(NotificationConfig.class);

    @Bean
    Notifier notifier(PriceDipProperties properties,
                      ObjectProvider<JavaMailSender> mailSender,
                      Environment environment) {
        return selectNotifier(properties, mailSender.getIfAvailable(),
                environment.getProperty("spring.mail.username", ""),
                RestClient.create());
    }

    /** Package-private for unit testing the fallback rules without a Spring context. */
    static Notifier selectNotifier(PriceDipProperties properties,
                                   JavaMailSender mailSender,
                                   String smtpUsername,
                                   RestClient restClient) {
        PriceDipProperties.Notifications n = properties.notifications();
        AlertMessages messages = new AlertMessages(properties.language());
        String selected = properties.notifier() == null ? "noop" : properties.notifier().toLowerCase();
        switch (selected) {
            case "email" -> {
                if (mailSender != null && hasText(smtpUsername) && hasText(n.mailTo())) {
                    log.info("Notifications: email to {}", n.mailTo());
                    return new EmailNotifier(mailSender, smtpUsername, n.mailTo(), messages);
                }
                return fallback("email", "SMTP_HOST/SMTP_USERNAME/MAIL_TO not fully configured", messages);
            }
            case "discord" -> {
                if (hasText(n.discordWebhookUrl())) {
                    log.info("Notifications: discord webhook");
                    return new DiscordNotifier(restClient, n.discordWebhookUrl(), messages);
                }
                return fallback("discord", "DISCORD_WEBHOOK_URL is empty", messages);
            }
            case "telegram" -> {
                if (hasText(n.telegramBotToken()) && hasText(n.telegramChatId())) {
                    log.info("Notifications: telegram chat {}", n.telegramChatId());
                    return new TelegramNotifier(restClient, n.telegramBotToken(), n.telegramChatId(), messages);
                }
                return fallback("telegram", "TELEGRAM_BOT_TOKEN/TELEGRAM_CHAT_ID is empty", messages);
            }
            case "noop" -> {
                log.info("Notifications: noop (log only)");
                return new NoopNotifier(messages);
            }
            default -> {
                return fallback(selected, "unknown notifier name", messages);
            }
        }
    }

    private static Notifier fallback(String selected, String reason, AlertMessages messages) {
        log.warn("Notifier '{}' selected but {} - falling back to noop (log only). "
                + "Alerts are still stored in the database.", selected, reason);
        return new NoopNotifier(messages);
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}
