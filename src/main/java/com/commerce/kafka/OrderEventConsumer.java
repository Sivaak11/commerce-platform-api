package com.commerce.kafka;

import com.commerce.domain.entity.ProcessedEvent;
import com.commerce.repository.ProcessedEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.retrytopic.TopicSuffixingStrategy;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "spring.kafka.consumer.enabled", havingValue = "true", matchIfMissing = false)
public class OrderEventConsumer {

    private final ProcessedEventRepository processedEventRepository;

    @RetryableTopic(
            attempts = "3",
            backoff = @Backoff(delay = 1000, multiplier = 2.0),
            autoCreateTopics = "true",
            topicSuffixingStrategy = TopicSuffixingStrategy.SUFFIX_WITH_INDEX_VALUE
    )
    @Transactional
    @KafkaListener(topics = OrderEventProducer.ORDER_TOPIC, groupId = "commerce-order-group")
    public void handleOrderPlaced(OrderPlacedEvent event,
                                  @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
                                  @Header(KafkaHeaders.RECEIVED_PARTITION_ID) int partition) {
        String eventKey = "KAFKA_ORDER_PLACED:" + event.getOrderId();
        if (processedEventRepository.existsById(eventKey)) {
            log.warn("Duplicate OrderPlacedEvent skipped via DB idempotency store: orderId={}", event.getOrderId());
            return;
        }

        ProcessedEvent processed = new ProcessedEvent();
        processed.setEventId(eventKey);
        processed.setEventType("OrderPlacedEvent");
        processed.setProcessedAt(OffsetDateTime.now());
        processedEventRepository.save(processed);

        log.info("Processed OrderPlacedEvent idempotently on topic '{}' partition {}: orderId={}",
                topic, partition, event.getOrderId());
    }

    @DltHandler
    public void handleDeadLetterTopic(OrderPlacedEvent event, @Header(KafkaHeaders.RECEIVED_TOPIC) String topic) {
        log.error("OrderPlacedEvent exhausted all retries! Moved to Dead Letter Topic '{}': orderId={}",
                topic, event.getOrderId());
    }
}
