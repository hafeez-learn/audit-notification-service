package com.banking.notification.service;

import com.banking.notification.dto.EventPayload;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class KafkaEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(KafkaEventConsumer.class);

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public KafkaEventConsumer(NotificationService notificationService, ObjectMapper objectMapper) {
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "banking-events", groupId = "notification-group")
    public void consume(String message) {
        try {
            log.info("Received message from Kafka: {}", message);
            EventPayload event = objectMapper.readValue(message, EventPayload.class);
            notificationService.processBankingEvent(event);
        } catch (Exception e) {
            log.error("Failed to process Kafka message: {}", e.getMessage(), e);
        }
    }
}
