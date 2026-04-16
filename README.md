# Audit & Notification Service

Event-Driven Audit & Notification Microservice with Apache Kafka.

## Architecture

```
┌─────────────────┐     ┌─────────────┐     ┌───────────────────┐
│  Other Banking  │────▶│ Audit       │────▶│     Kafka         │
│  Services       │     │ Service     │     │  (banking-events) │
└─────────────────┘     └─────────────┘            │
                           │                       │
                           ▼                       ▼
                    ┌─────────────┐     ┌───────────────────┐
                    │   MySQL     │     │  Notification     │
                    │  (audit_db) │     │  Service          │
                    └─────────────┘     └───────────────────┘
```

## Services

| Service | Port | Description |
|---------|------|-------------|
| **audit-service** | 8081 | Immutable audit log with Kafka producer |
| **notification-service** | 8082 | Event consumer, sends notifications |

## Tech Stack

- Java 17 + Spring Boot 3.2
- Apache Kafka (event streaming)
- MySQL 8 (audit persistence)
- Docker + Docker Compose

## Quick Start

```bash
# Clone
git clone https://github.com/hafeez-learn/audit-notification-service.git
cd audit-notification-service

# Start all services
docker-compose up -d

# Check health
curl http://localhost:8081/api/audit/health
curl http://localhost:8082/api/notifications/health
```

## API Endpoints

### Audit Service (8081)

```bash
# Log an event
POST /api/audit/events
{
  "eventType": "ACCOUNT_CREATED",
  "aggregateType": "Account",
  "aggregateId": "ACC001",
  "userId": "user123",
  "payload": {"balance": 1000}
}

# Get event by ID
GET /api/audit/events/{eventId}

# Get events for an aggregate
GET /api/audit/aggregate/{aggregateId}

# Get events by type
GET /api/audit/type/{eventType}

# Get events by user
GET /api/audit/user/{userId}
```

### Notification Service (8082)

```bash
# Send notification
POST /api/notifications/send
{
  "channel": "EMAIL",
  "recipient": "user@example.com",
  "subject": "Account Created",
  "message": "Your account has been created successfully"
}

# Get notification
GET /api/notifications/{notificationId}

# List all notifications
GET /api/notifications
```

## Event Types

- `ACCOUNT_CREATED`
- `ACCOUNT_UPDATED`
- `BALANCE_UPDATED`
- `TRANSFER_INITIATED`
- `TRANSFER_COMPLETED`
- `PAYMENT_PROCESSED`
- `PAYMENT_FAILED`
- `USER_LOGIN`
- `USER_LOGOUT`

## Environment Variables

### Audit Service
| Variable | Default | Description |
|----------|---------|-------------|
| `SERVER_PORT` | 8081 | Server port |
| `SPRING_DATASOURCE_URL` | jdbc:mysql://localhost:3306/audit_db | Database URL |
| `SPRING_KAFKA_BOOTSTRAP_SERVERS` | localhost:9092 | Kafka broker |

### Notification Service
| Variable | Default | Description |
|----------|---------|-------------|
| `SERVER_PORT` | 8082 | Server port |
| `SPRING_KAFKA_BOOTSTRAP_SERVERS` | localhost:9092 | Kafka broker |

## Project Structure

```
audit-notification-service/
├── audit-service/
│   ├── src/main/java/com/banking/audit/
│   │   ├── controller/AuditController.java
│   │   ├── service/AuditService.java
│   │   ├── repository/AuditEventRepository.java
│   │   ├── model/AuditEvent.java
│   │   ├── dto/*.java
│   │   └── config/KafkaConfig.java
│   └── Dockerfile
├── notification-service/
│   ├── src/main/java/com/banking/notification/
│   │   ├── controller/NotificationController.java
│   │   ├── service/NotificationService.java
│   │   ├── service/KafkaEventConsumer.java
│   │   ├── model/Notification.java
│   │   └── dto/*.java
│   └── Dockerfile
├── docker-compose.yml
├── system-design/SYSTEM_DESIGN.md
└── docs/API_DOCUMENTATION.md
```

## License

MIT
