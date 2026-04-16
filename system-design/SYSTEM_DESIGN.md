# System Design: Audit & Notification Service

## Overview

Event-driven microservice architecture for immutable audit logging and real-time notifications using Apache Kafka as the event backbone.

## Architecture Diagram

```
┌──────────────────────────────────────────────────────────────────────────────┐
│                              Event Flow                                       │
└──────────────────────────────────────────────────────────────────────────────┘

  ┌──────────────┐         ┌──────────────┐         ┌────────────────────┐
  │   Banking    │         │     API      │         │                    │
  │   Services   │────────▶│   Gateway    │────────▶│  Audit Service     │
  │  (existing)  │  REST   │              │  REST   │  (8081)            │
  └──────────────┘         └──────────────┘         └─────────┬──────────┘
                                                              │
                            ┌─────────────────────────────────┼────────────────┐
                            │                                 │                │
                            ▼                                 ▼                │
                   ┌──────────────┐                  ┌──────────────┐          │
                   │    MySQL     │                  │    Kafka     │          │
                   │  (audit_db)  │                  │              │          │
                   │              │                  │banking-events│          │
                   └──────────────┘                  └──────┬───────┘          │
                                                            │                   │
                                                            ▼                   │
                                                   ┌────────────────────┐       │
                                                   │  Notification      │       │
                                                   │  Service (8082)    │       │
                                                   │                    │       │
                                                   │  ┌──────────────┐  │       │
                                                   │  │ Kafka        │  │       │
                                                   │  │ Consumer     │  │       │
                                                   │  └──────────────┘  │       │
                                                   │  ┌──────────────┐  │       │
                                                   │  │ Notification │  │       │
                                                   │  │ Processor    │  │       │
                                                   │  └──────────────┘  │       │
                                                   └────────────────────┘       │
                                                                                │
                            ┌────────────────────────────────────────────────────┘
                            │
                            ▼
                   ┌──────────────┐         ┌──────────────┐         ┌──────────────┐
                   │    Email     │         │     SMS      │         │    Push      │
                   │   Provider   │         │   Provider   │         │   Provider   │
                   └──────────────┘         └──────────────┘         └──────────────┘
```

## Design Decisions

### 1. Why Kafka?

| Consideration | Decision |
|--------------|----------|
| **Ordering** | Kafka maintains partition ordering — critical for audit trails |
| **Replayability** | Notifications can be rebuilt from event log |
| **Decoupling** | Audit service doesn't need to know about notification delivery |
| **Scalability** | Kafka handles high throughput (100k+ events/sec with partitioning) |

### 2. Why Immutable Audit Log?

```
Traditional: UPDATE audit SET status='COMPLETED' WHERE id=1
Problem:     No history of what changed

Event Sourced: INSERT INTO audit_events VALUES ('created'), ('updated'), ('completed')
Benefit:     Full history, can reconstruct state at any point
```

### 3. Event Schema Design

```java
BaseEvent {
    eventId: UUID (unique identifier)
    eventType: String (ACCOUNT_CREATED, PAYMENT_PROCESSED, etc.)
    timestamp: LocalDateTime
    correlationId: UUID (for tracing related events)
}

AuditEvent extends BaseEvent {
    aggregateType: String (Account, Payment, User)
    aggregateId: String (specific entity ID)
    payload: JSON (event-specific data)
    userId: String (who triggered)
    ipAddress: String (where from)
}
```

## Database Schema

### Audit Service (MySQL)

```sql
CREATE TABLE audit_events (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id VARCHAR(36) UNIQUE NOT NULL,
    event_type VARCHAR(50) NOT NULL,
    aggregate_type VARCHAR(50) NOT NULL,
    aggregate_id VARCHAR(100) NOT NULL,
    payload TEXT,
    correlation_id VARCHAR(36),
    user_id VARCHAR(100),
    ip_address VARCHAR(45),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_aggregate (aggregate_id, created_at DESC),
    INDEX idx_event_type (event_type, created_at DESC),
    INDEX idx_user (user_id, created_at DESC),
    INDEX idx_correlation (correlation_id)
);
```

### Notification Service (In-Memory)

```java
Notification {
    notificationId: UUID
    eventId: String (reference to originating event)
    channel: Enum (EMAIL, SMS, PUSH)
    recipient: String
    subject: String
    message: String
    status: Enum (PENDING, SENT, FAILED, RETRYING)
    attemptCount: int
    errorMessage: String
}
```

## Kafka Topics

### banking-events (3 partitions)

```
Partition 0: ACCOUNT_* events
Partition 1: TRANSFER_* events  
Partition 2: PAYMENT_* events
```

Partitioning strategy: `hash(aggregateId) % numPartitions`

This ensures:
- All events for same aggregate are ordered
- Load is distributed across partitions

## Failure Handling

### 1. Audit Service Failures

```
Producer sends to Kafka
        │
        ├── Success: ✓ Log confirmed
        │
        └── Failure: 
                   ├── Network error: Retry 3x with exponential backoff
                   ├── Kafka down: Write to local file (dead letter)
                   └── DB down: Event stays in Kafka, replay later
```

### 2. Notification Service Failures

```
Consume event
        │
        ├── Success: Send notification
        │
        ├── Transient failure (network):
        │       Retry up to 3 times with backoff
        │
        └── Permanent failure:
                Move to dead-letter queue
                Alert operations team
```

## Scaling Considerations

### Horizontal Scaling (Multiple Instances)

```
┌─────────────────┐
│  Load Balancer  │
└────────┬────────┘
         │
    ┌────┴────┬────────────┐
    ▼         ▼            ▼
┌───────┐ ┌───────┐  ┌───────┐
│Audit  │ │Audit  │  │Audit  │
│ Svc 1 │ │ Svc 2 │  │ Svc 3 │
└───┬───┘ └───┬───┘  └───┬───┘
    │         │          │
    └─────────┴──────────┘
              │
         Kafka (3 partitions)
```

Each audit service instance is stateless — can scale horizontally.

### Notification Service Scaling

- Consumer group allows multiple instances
- Each instance processes different partitions
- At-least-once delivery (with idempotent notification processing)

## Security Considerations

1. **Authentication**: All APIs require API key or JWT
2. **Encryption**: TLS for Kafka communication
3. **PII Handling**: Sensitive data encrypted at rest
4. **Audit Trail**: Even access to audit logs is logged

## Performance Targets

| Metric | Target |
|--------|--------|
| Audit log latency | < 50ms p99 |
| Notification delivery | < 5s for 95% |
| Kafka throughput | 10,000 events/sec |
| Storage (audit) | 1KB per event |

## Future Enhancements

1. **Event Sourcing**: Rebuild aggregate state from event log
2. **CQRS**: Separate read/write models for audit queries
3. **Real-time Dashboard**: WebSocket updates for live monitoring
4. **Machine Learning**: Anomaly detection in audit patterns
5. **GDPR Compliance**: Event anonymization/right-to-erasure
