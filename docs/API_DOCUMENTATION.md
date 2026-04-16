# API Documentation: Audit & Notification Service

## Base URLs

- **Audit Service**: `http://localhost:8081/api/audit`
- **Notification Service**: `http://localhost:8082/api/notifications`

---

## Audit Service APIs

### Health Check

```
GET /api/audit/health
```

**Response:**
```json
"Audit Service is healthy"
```

---

### Log Event

Creates an immutable audit event and publishes to Kafka.

```
POST /api/audit/events
Content-Type: application/json
```

**Request Body:**
```json
{
  "eventType": "ACCOUNT_CREATED",
  "aggregateType": "Account",
  "aggregateId": "ACC001",
  "payload": {
    "accountNumber": "ACC001",
    "holderName": "John Doe",
    "initialBalance": 1000
  },
  "userId": "admin001",
  "ipAddress": "192.168.1.100"
}
```

**Response (201 Created):**
```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440000",
  "eventType": "ACCOUNT_CREATED",
  "aggregateType": "Account",
  "aggregateId": "ACC001",
  "payload": {
    "accountNumber": "ACC001",
    "holderName": "John Doe",
    "initialBalance": 1000
  },
  "correlationId": "corr-123-456",
  "userId": "admin001",
  "createdAt": "2026-04-16T10:30:00"
}
```

---

### Get Event by ID

```
GET /api/audit/events/{eventId}
```

**Response (200 OK):**
```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440000",
  "eventType": "ACCOUNT_CREATED",
  "aggregateType": "Account",
  "aggregateId": "ACC001",
  "payload": {...},
  "correlationId": "corr-123-456",
  "userId": "admin001",
  "createdAt": "2026-04-16T10:30:00"
}
```

**Error Response (404 Not Found):**
```json
{
  "error": "Event not found: 550e8400-e29b-41d4-a716-446655440000"
}
```

---

### Get Events for Aggregate

Retrieves all events for a specific aggregate (e.g., all events for account ACC001).

```
GET /api/audit/aggregate/{aggregateId}?page=0&size=20
```

**Response (200 OK):**
```json
[
  {
    "eventId": "event-2",
    "eventType": "BALANCE_UPDATED",
    "aggregateType": "Account",
    "aggregateId": "ACC001",
    "payload": {"oldBalance": 1000, "newBalance": 1500},
    "createdAt": "2026-04-16T11:00:00"
  },
  {
    "eventId": "event-1",
    "eventType": "ACCOUNT_CREATED",
    "aggregateType": "Account",
    "aggregateId": "ACC001",
    "payload": {...},
    "createdAt": "2026-04-16T10:30:00"
  }
]
```

---

### Get Events by Type

```
GET /api/audit/type/{eventType}?page=0&size=20
```

Example: `GET /api/audit/type/PAYMENT_PROCESSED`

---

### Get Events by User

```
GET /api/audit/user/{userId}?page=0&size=20
```

---

## Notification Service APIs

### Health Check

```
GET /api/notifications/health
```

**Response:**
```json
"Notification Service is healthy"
```

---

### Send Notification

```
POST /api/notifications/send
Content-Type: application/json
```

**Request Body:**
```json
{
  "channel": "EMAIL",
  "recipient": "john.doe@example.com",
  "subject": "Payment Received",
  "message": "You have received a payment of $500 from Jane Smith."
}
```

**Valid channels:** `EMAIL`, `SMS`, `PUSH`

**Response (200 OK):**
```json
{
  "notificationId": "notif-550e8400-e29b-41d4-a716",
  "eventId": null,
  "channel": "EMAIL",
  "recipient": "john.doe@example.com",
  "subject": "Payment Received",
  "status": "SENT",
  "attemptCount": 1,
  "createdAt": "2026-04-16T10:35:00"
}
```

---

### Get Notification

```
GET /api/notifications/{notificationId}
```

**Response (200 OK):**
```json
{
  "notificationId": "notif-550e8400-e29b-41d4-a716",
  "eventId": "evt-123",
  "channel": "EMAIL",
  "recipient": "john.doe@example.com",
  "subject": "Payment Received",
  "status": "SENT",
  "attemptCount": 1,
  "createdAt": "2026-04-16T10:35:00"
}
```

---

### Get All Notifications

```
GET /api/notifications
```

**Response (200 OK):**
```json
[
  {
    "notificationId": "notif-002",
    "channel": "SMS",
    "recipient": "+1234567890",
    "subject": "OTP Code",
    "status": "SENT",
    "attemptCount": 1,
    "createdAt": "2026-04-16T10:40:00"
  },
  {
    "notificationId": "notif-001",
    "channel": "EMAIL",
    "recipient": "john.doe@example.com",
    "subject": "Payment Received",
    "status": "SENT",
    "attemptCount": 1,
    "createdAt": "2026-04-16T10:35:00"
  }
]
```

---

## Event Flow Example

### Complete Flow

```bash
# 1. Create an account (triggers audit event)
curl -X POST http://localhost:8081/api/audit/events \
  -H "Content-Type: application/json" \
  -d '{
    "eventType": "ACCOUNT_CREATED",
    "aggregateType": "Account",
    "aggregateId": "ACC001",
    "payload": {"accountNumber": "ACC001", "holderName": "John Doe", "initialBalance": 1000},
    "userId": "admin001"
  }'

# 2. The audit service:
#    - Saves to MySQL
#    - Publishes to Kafka topic "banking-events"

# 3. The notification service:
#    - Consumes from Kafka
#    - Processes the event
#    - Sends notification to user

# 4. Check notification
curl http://localhost:8082/api/notifications

# 5. Query audit trail for the account
curl http://localhost:8081/api/audit/aggregate/ACC001
```

---

## Error Codes

| HTTP Code | Meaning |
|-----------|---------|
| 200 | Success |
| 201 | Created |
| 400 | Bad Request (invalid input) |
| 404 | Not Found |
| 500 | Internal Server Error |

---

## Rate Limits

- Audit API: 1000 requests/minute
- Notification API: 500 requests/minute

---

## Webhooks (Future)

```
POST /api/webhooks
{
  "url": "https://your-service.com/audit-events",
  "events": ["ACCOUNT_CREATED", "PAYMENT_FAILED"],
  "secret": "your-webhook-secret"
}
```
