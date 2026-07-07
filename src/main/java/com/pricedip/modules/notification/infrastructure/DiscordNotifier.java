package com.pricedip.modules.notification.infrastructure;

import com.pricedip.modules.notification.application.AlertMessages;
import com.pricedip.modules.notification.application.Notifier;

import com.pricedip.modules.notification.domain.Alert;
import com.pricedip.modules.product.domain.Product;
import java.util.Map;
import org.springframework.web.client.RestClient;

public class DiscordNotifier implements Notifier {

    private final RestClient restClient;
    private final String webhookUrl;
    private final AlertMessages messages;

    public DiscordNotifier(RestClient restClient, String webhookUrl, AlertMessages messages) {
        this.restClient = restClient;
        this.webhookUrl = webhookUrl;
        this.messages = messages;
    }

    @Override
    public void notify(Product product, Alert alert) {
        String content = "**" + messages.subject(product, alert) + "**\n"
                + messages.body(product, alert);
        restClient.post()
                .uri(webhookUrl)
                .body(Map.of("content", content))
                .retrieve()
                .toBodilessEntity();
    }

    @Override
    public String channelName() {
        return "discord";
    }
}
