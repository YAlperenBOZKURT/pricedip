package com.pricedip.modules.pricecheck.infrastructure.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * check       - work queue, rejected messages go to the DLQ
 * check.delay - rate-limited jobs wait here; per-message TTL sends them back
 * check.dlq   - dead letters after retries are exhausted
 */
@Configuration
public class RabbitTopologyConfig {

    public static final String EXCHANGE = "pricedip";
    public static final String CHECK_QUEUE = "pricedip.check";
    public static final String DELAY_QUEUE = "pricedip.check.delay";
    public static final String DLQ = "pricedip.check.dlq";
    public static final String RK_CHECK = "check";
    public static final String RK_DELAY = "check.delay";
    public static final String RK_DLQ = "check.dlq";

    @Bean
    DirectExchange priceExchange() {
        return new DirectExchange(EXCHANGE, true, false);
    }

    @Bean
    Queue checkQueue() {
        return QueueBuilder.durable(CHECK_QUEUE)
                .deadLetterExchange(EXCHANGE)
                .deadLetterRoutingKey(RK_DLQ)
                .build();
    }

    @Bean
    Queue delayQueue() {
        return QueueBuilder.durable(DELAY_QUEUE)
                .deadLetterExchange(EXCHANGE)
                .deadLetterRoutingKey(RK_CHECK)
                .build();
    }

    @Bean
    Queue deadLetterQueue() {
        return QueueBuilder.durable(DLQ).build();
    }

    @Bean
    Binding checkBinding(Queue checkQueue, DirectExchange priceExchange) {
        return BindingBuilder.bind(checkQueue).to(priceExchange).with(RK_CHECK);
    }

    @Bean
    Binding delayBinding(Queue delayQueue, DirectExchange priceExchange) {
        return BindingBuilder.bind(delayQueue).to(priceExchange).with(RK_DELAY);
    }

    @Bean
    Binding dlqBinding(Queue deadLetterQueue, DirectExchange priceExchange) {
        return BindingBuilder.bind(deadLetterQueue).to(priceExchange).with(RK_DLQ);
    }
}
