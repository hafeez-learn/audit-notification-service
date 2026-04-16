package com.banking.common.event;

import java.time.LocalDateTime;
import java.util.UUID;

public abstract class BaseEvent {
    
    private String eventId;
    private String eventType;
    private LocalDateTime timestamp;
    private String correlationId;

    protected BaseEvent() {
        this.eventId = UUID.randomUUID().toString();
        this.timestamp = LocalDateTime.now();
    }

    protected BaseEvent(String eventType) {
        this();
        this.eventType = eventType;
    }

    public String getEventId() { return eventId; }
    public String getEventType() { return eventType; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public String getCorrelationId() { return correlationId; }
    public void setCorrelationId(String correlationId) { this.correlationId = correlationId; }
}
