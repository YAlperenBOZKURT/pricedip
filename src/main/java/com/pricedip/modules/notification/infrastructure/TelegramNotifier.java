package com.pricedip.modules.notification.infrastructure;

import com.pricedip.modules.notification.application.AlertMessages;
import com.pricedip.modules.notification.application.Notifier;

import com.pricedip.modules.notification.domain.Alert;
import com.pricedip.modules.product.domain.Product;
import java.util.Map;
import org.springframework.web.client.RestClient;

public class TelegramNotifier implements Notifier {

    private final RestClient restClient;
    private final String botToken;
    private final String chatId;
    private final AlertMessages messages;

    public TelegramNotifier(RestClient restClient, String botToken, String chatId, AlertMessages messages) {
        this.restClient = restClient;
        this.botToken = botToken;
        this.chatId = chatId;
        this.messages = messages;
    }

    @Override
    public void notify(Product product, Alert alert) {
        String text = messages.subject(product, alert) + "\n" + messages.body(product, alert);
        restClient.post()
                .uri("https://api.telegram.org/bot{token}/sendMessage", botToken)
                .body(Map.of("chat_id", chatId, "text", text))
                .retrieve()
                .toBodilessEntity();
    }

    @Override
    public String channelName() {
        return "telegram";
    }
}
