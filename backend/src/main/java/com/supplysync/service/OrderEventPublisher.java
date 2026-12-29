package com.supplysync.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/** Publishes to Kafka only after the database transaction has committed. */
@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class OrderEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(OrderEventPublisher.class);
    private final KafkaTemplate<Object, Object> kafka;
    private final ObjectMapper json;

    public OrderEventPublisher(KafkaTemplate<Object, Object> kafka, ObjectMapper json) {
        this.kafka = kafka; this.json = json;
    }

    @TransactionalEventListener
    public void publish(OrderEvent e) {
        try {
            kafka.send("order-events", String.valueOf(e.orderId()), json.writeValueAsString(e));
        } catch (JsonProcessingException | RuntimeException ex) {
            log.error("Order {} saved but event was not published", e.orderId(), ex);
        }
    }
}
