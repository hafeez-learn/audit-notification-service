package com.banking.audit.service;

import com.banking.audit.dto.AuditEventRequest;
import com.banking.audit.dto.AuditEventResponse;
import com.banking.audit.model.AuditEvent;
import com.banking.audit.repository.AuditEventRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AuditService {

    private final AuditEventRepository auditEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public AuditService(AuditEventRepository auditEventRepository,
                        KafkaTemplate<String, String> kafkaTemplate,
                        ObjectMapper objectMapper) {
        this.auditEventRepository = auditEventRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public AuditEventResponse logEvent(AuditEventRequest request) {
        try {
            // Create audit record
            AuditEvent event = new AuditEvent();
            event.setEventId(UUID.randomUUID().toString());
            event.setEventType(request.getEventType());
            event.setAggregateType(request.getAggregateType());
            event.setAggregateId(request.getAggregateId());
            event.setPayload(objectMapper.writeValueAsString(request.getPayload()));
            event.setCorrelationId(request.getCorrelationId() != null ? 
                request.getCorrelationId() : UUID.randomUUID().toString());
            event.setUserId(request.getUserId());
            event.setIpAddress(request.getIpAddress());

            AuditEvent saved = auditEventRepository.save(event);

            // Publish to Kafka
            String eventJson = objectMapper.writeValueAsString(toResponse(saved));
            kafkaTemplate.send("banking-events", saved.getEventId(), eventJson);

            return toResponse(saved);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize event", e);
        }
    }

    public AuditEventResponse getEvent(String eventId) {
        AuditEvent event = auditEventRepository.findByEventId(eventId)
                .orElseThrow(() -> new IllegalArgumentException("Event not found: " + eventId));
        return toResponse(event);
    }

    public List<AuditEventResponse> getEventsForAggregate(String aggregateId, int page, int size) {
        return auditEventRepository.findByAggregateIdOrderByCreatedAtDesc(aggregateId, 
                org.springframework.data.domain.PageRequest.of(page, size))
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public List<AuditEventResponse> getEventsByType(String eventType, int page, int size) {
        return auditEventRepository.findByEventTypeOrderByCreatedAtDesc(eventType,
                org.springframework.data.domain.PageRequest.of(page, size))
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public List<AuditEventResponse> getEventsByUser(String userId, int page, int size) {
        return auditEventRepository.findByUserIdOrderByCreatedAtDesc(userId,
                org.springframework.data.domain.PageRequest.of(page, size))
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private AuditEventResponse toResponse(AuditEvent event) {
        AuditEventResponse response = new AuditEventResponse();
        response.setEventId(event.getEventId());
        response.setEventType(event.getEventType());
        response.setAggregateType(event.getAggregateType());
        response.setAggregateId(event.getAggregateId());
        response.setCorrelationId(event.getCorrelationId());
        response.setUserId(event.getUserId());
        response.setCreatedAt(event.getCreatedAt());
        try {
            response.setPayload(objectMapper.readValue(event.getPayload(), Object.class));
        } catch (JsonProcessingException e) {
            response.setPayload(event.getPayload());
        }
        return response;
    }
}
