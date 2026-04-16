package com.banking.notification.service;

import com.banking.notification.dto.EventPayload;
import com.banking.notification.dto.NotificationRequest;
import com.banking.notification.dto.NotificationResponse;
import com.banking.notification.model.Notification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    // In-memory store (replace with DB in production)
    private final Map<String, Notification> notificationStore = new ConcurrentHashMap<>();

    public NotificationResponse sendNotification(NotificationRequest request) {
        Notification notification = new Notification();
        notification.setNotificationId(UUID.randomUUID().toString());
        notification.setChannel(Notification.Channel.valueOf(request.getChannel().toUpperCase()));
        notification.setRecipient(request.getRecipient());
        notification.setSubject(request.getSubject());
        notification.setMessage(request.getMessage());
        notification.setStatus(Notification.Status.PENDING);
        notification.setAttemptCount(0);
        notification.setCreatedAt(LocalDateTime.now());

        // Simulate sending
        boolean success = send(notification);

        notification.setAttemptCount(1);
        notification.setStatus(success ? Notification.Status.SENT : Notification.Status.FAILED);
        if (success) {
            notification.setSentAt(LocalDateTime.now());
        }

        notificationStore.put(notification.getNotificationId(), notification);
        return toResponse(notification);
    }

    public void processBankingEvent(EventPayload event) {
        log.info("Processing event: {} for aggregate: {}", event.getEventType(), event.getAggregateId());

        Notification notification = new Notification();
        notification.setNotificationId(UUID.randomUUID().toString());
        notification.setEventId(event.getEventId());
        notification.setChannel(Notification.Channel.EMAIL);
        notification.setRecipient(event.getEmail() != null ? event.getEmail() : "system@bank.com");
        notification.setSubject("Banking Event: " + event.getEventType());
        notification.setMessage(buildMessageFromEvent(event));
        notification.setStatus(Notification.Status.PENDING);
        notification.setAttemptCount(0);
        notification.setCreatedAt(LocalDateTime.now());

        boolean success = send(notification);

        notification.setStatus(success ? Notification.Status.SENT : Notification.Status.FAILED);
        if (success) {
            notification.setSentAt(LocalDateTime.now());
        }

        notificationStore.put(notification.getNotificationId(), notification);
        log.info("Notification {} processed with status: {}", notification.getNotificationId(), notification.getStatus());
    }

    private boolean send(Notification notification) {
        try {
            // Simulate sending (email/SMS/Push)
            log.info("Sending {} notification to {}: {}",
                    notification.getChannel(),
                    notification.getRecipient(),
                    notification.getSubject());

            // Simulate network latency
            Thread.sleep(100);

            log.info("Successfully sent notification: {}", notification.getNotificationId());
            return true;
        } catch (Exception e) {
            log.error("Failed to send notification: {}", e.getMessage());
            notification.setErrorMessage(e.getMessage());
            return false;
        }
    }

    private String buildMessageFromEvent(EventPayload event) {
        StringBuilder sb = new StringBuilder();
        sb.append("Event Type: ").append(event.getEventType()).append("\n");
        sb.append("Aggregate: ").append(event.getAggregateType()).append("/").append(event.getAggregateId()).append("\n");
        if (event.getUserId() != null) {
            sb.append("User: ").append(event.getUserId()).append("\n");
        }
        sb.append("Timestamp: ").append(event.getEventId()).append("\n");
        return sb.toString();
    }

    public NotificationResponse getNotification(String notificationId) {
        Notification notification = notificationStore.get(notificationId);
        if (notification == null) {
            throw new IllegalArgumentException("Notification not found: " + notificationId);
        }
        return toResponse(notification);
    }

    public List<NotificationResponse> getAllNotifications() {
        return notificationStore.values().stream()
                .map(this::toResponse)
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .toList();
    }

    private NotificationResponse toResponse(Notification n) {
        NotificationResponse r = new NotificationResponse();
        r.setNotificationId(n.getNotificationId());
        r.setEventId(n.getEventId());
        r.setChannel(n.getChannel().name());
        r.setRecipient(n.getRecipient());
        r.setSubject(n.getSubject());
        r.setStatus(n.getStatus().name());
        r.setAttemptCount(n.getAttemptCount());
        r.setCreatedAt(n.getCreatedAt());
        return r;
    }
}
