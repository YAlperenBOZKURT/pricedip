package com.pricedip.modules.pricecheck.infrastructure.messaging;

import com.pricedip.modules.pricecheck.infrastructure.messaging.CheckPriceMessage;
import com.pricedip.modules.pricecheck.infrastructure.messaging.RabbitTopologyConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
public class CheckJobProducer {

    private static final Logger log = LoggerFactory.getLogger(CheckJobProducer.class);

    private final RabbitTemplate rabbitTemplate;

    public CheckJobProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publish(Long productId) {
        rabbitTemplate.convertAndSend(RabbitTopologyConfig.EXCHANGE, RabbitTopologyConfig.RK_CHECK,
                new CheckPriceMessage(productId));
        log.debug("Published check job for product {}", productId);
    }

    // publish after commit, otherwise a worker can consume the job before
    // the product row is visible
    public void publishAfterCommit(Long productId) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    publish(productId);
                }
            });
        } else {
            publish(productId);
        }
    }

    // parks the job in the delay queue; TTL sends it back after delaySeconds
    public void publishDelayed(Long productId, int delaySeconds) {
        rabbitTemplate.convertAndSend(RabbitTopologyConfig.EXCHANGE, RabbitTopologyConfig.RK_DELAY,
                new CheckPriceMessage(productId), message -> {
                    message.getMessageProperties().setExpiration(String.valueOf(delaySeconds * 1000L));
                    return message;
                });
        log.debug("Delayed check job for product {} by {}s (domain rate-limited)", productId, delaySeconds);
    }
}
