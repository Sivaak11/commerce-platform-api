package com.commerce.kafka;

import com.commerce.domain.entity.OutboxEvent;
import com.commerce.repository.OutboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
@ConditionalOnBean(KafkaTemplate.class)
public class OutboxPublisher {

    private final OutboxEventRepository outboxEventRepository;
    private final OrderEventProducer orderEventProducer;
    private final ObjectMapper objectMapper;

    @Scheduled(fixedDelayString = "${app.outbox.poll-ms:5000}")
    @Transactional
    public void flushOutboxEvents() {
        List<OutboxEvent> pending = outboxEventRepository.findTop50ByPublishedFalseOrderByCreatedAtAsc();
        for (OutboxEvent evt : pending) {
            try {
                OrderPlacedEvent kafkaEvent = objectMapper.readValue(evt.getPayload(), OrderPlacedEvent.class);
                orderEventProducer.publishOrderPlaced(kafkaEvent);
                evt.setPublished(true);
                evt.setPublishedAt(OffsetDateTime.now());
                outboxEventRepository.save(evt);
            } catch (Exception ex) {
                log.error("Outbox dispatch failed for eventId={}: {}", evt.getEventId(), ex.getMessage());
            }
        }
    }
}
