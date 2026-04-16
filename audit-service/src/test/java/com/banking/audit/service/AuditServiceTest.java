package com.banking.audit.service;

import com.banking.audit.dto.AuditEventRequest;
import com.banking.audit.dto.AuditEventResponse;
import com.banking.audit.model.AuditEvent;
import com.banking.audit.repository.AuditEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuditServiceTest {

    @Mock
    private AuditEventRepository auditEventRepository;

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    private AuditService auditService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        auditService = new AuditService(auditEventRepository, kafkaTemplate, objectMapper);
    }

    @Test
    void logEvent_Success() {
        AuditEventRequest request = new AuditEventRequest();
        request.setEventType("ACCOUNT_CREATED");
        request.setAggregateType("Account");
        request.setAggregateId("ACC001");
        request.setUserId("user123");
        request.setPayload("{\"balance\":1000}");

        AuditEvent savedEvent = new AuditEvent();
        savedEvent.setEventId("test-event-id");
        savedEvent.setEventType("ACCOUNT_CREATED");
        savedEvent.setAggregateType("Account");
        savedEvent.setAggregateId("ACC001");
        savedEvent.setUserId("user123");
        savedEvent.setPayload("{\"balance\":1000}");
        savedEvent.setCreatedAt(LocalDateTime.now());

        when(auditEventRepository.save(any(AuditEvent.class))).thenReturn(savedEvent);

        AuditEventResponse response = auditService.logEvent(request);

        assertNotNull(response);
        assertEquals("ACCOUNT_CREATED", response.getEventType());
        assertEquals("Account", response.getAggregateType());
        assertEquals("ACC001", response.getAggregateId());
        verify(kafkaTemplate, times(1)).send(anyString(), anyString(), anyString());
    }

    @Test
    void getEvent_Success() {
        AuditEvent event = new AuditEvent();
        event.setEventId("test-event-id");
        event.setEventType("BALANCE_UPDATED");
        event.setAggregateType("Account");
        event.setAggregateId("ACC001");
        event.setPayload("{\"oldBalance\":1000,\"newBalance\":2000}");
        event.setCreatedAt(LocalDateTime.now());

        when(auditEventRepository.findByEventId("test-event-id")).thenReturn(Optional.of(event));

        AuditEventResponse response = auditService.getEvent("test-event-id");

        assertNotNull(response);
        assertEquals("test-event-id", response.getEventId());
        assertEquals("BALANCE_UPDATED", response.getEventType());
    }

    @Test
    void getEvent_NotFound_ThrowsException() {
        when(auditEventRepository.findByEventId("nonexistent")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, 
            () -> auditService.getEvent("nonexistent"));
    }
}
