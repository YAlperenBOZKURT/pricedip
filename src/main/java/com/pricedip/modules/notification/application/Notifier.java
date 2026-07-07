package com.pricedip.modules.notification.application;

import com.pricedip.modules.notification.domain.Alert;
import com.pricedip.modules.product.domain.Product;

/** A notification channel, selected at startup by the NOTIFIER env var. */
public interface Notifier {

    void notify(Product product, Alert alert);

    String channelName();
}
