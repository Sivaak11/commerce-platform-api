package com.commerce.kafka;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Slf4j
@Service
@ConditionalOnBean(KafkaTemplate.class)
public class OrderEventProducer {

    public static final String ORDER_TOPIC = "order-events-topic";

    @Autowired(required = false)
    private KafkaTemplate<String, Object> kafkaTemplate;

    public void publishOrderPlaced(OrderPlacedEvent event) {
        if (event.getTimestamp() == null) {
            event.setTimestamp(Instant.now());
        }
        if (kafkaTemplate != null) {
            log.info("Publishing OrderPlacedEvent to Kafka topic '{}': orderId={}", ORDER_TOPIC, event.getOrderId());
            kafkaTemplate.send(ORDER_TOPIC, event.getOrderId(), event);
        } else {
            log.info("KafkaTemplate not active in current profile. Simulating order publication: orderId={}", event.getOrderId());
        }
    }
}
