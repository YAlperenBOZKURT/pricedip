package com.pricedip.modules.pricecheck.infrastructure.messaging;

import com.pricedip.modules.pricecheck.infrastructure.messaging.CheckPriceMessage;
import com.pricedip.modules.pricecheck.infrastructure.messaging.RabbitTopologyConfig;
import com.pricedip.modules.pricecheck.application.PriceCheckService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Consumes CheckPrice jobs. Failures are retried and dead-lettered by the container, never requeued forever. */
@Component
@Profile("worker")
public class PriceCheckConsumer {

    private final PriceCheckService priceCheckService;

    public PriceCheckConsumer(PriceCheckService priceCheckService) {
        this.priceCheckService = priceCheckService;
    }

    @RabbitListener(queues = RabbitTopologyConfig.CHECK_QUEUE, concurrency = "${WORKER_CONCURRENCY:4}")
    public void onCheckPrice(CheckPriceMessage message) {
        priceCheckService.checkProduct(message.productId());
    }
}
