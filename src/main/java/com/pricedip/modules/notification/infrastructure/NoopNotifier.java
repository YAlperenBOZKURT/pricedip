package com.pricedip.modules.notification.infrastructure;

import com.pricedip.modules.notification.application.AlertMessages;
import com.pricedip.modules.notification.application.Notifier;

import com.pricedip.modules.notification.domain.Alert;
import com.pricedip.modules.product.domain.Product;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Default channel: log only, so the app works with zero credentials. */
public class NoopNotifier implements Notifier {

    private static final Logger log = LoggerFactory.getLogger(NoopNotifier.class);

    private final AlertMessages messages;

    public NoopNotifier(AlertMessages messages) {
        this.messages = messages;
    }

    @Override
    public void notify(Product product, Alert alert) {
        log.info("[noop notifier] {} - {}", messages.subject(product, alert),
                messages.body(product, alert).replace(System.lineSeparator(), " "));
    }

    @Override
    public String channelName() {
        return "noop";
    }
}
