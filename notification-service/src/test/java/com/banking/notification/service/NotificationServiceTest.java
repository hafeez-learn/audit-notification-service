package com.banking.notification.service;

import com.banking.notification.dto.EventPayload;
import com.banking.notification.dto.NotificationRequest;
import com.banking.notification.dto.NotificationResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class NotificationServiceTest {

    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        notificationService = new NotificationService();
    }

    @Test
    void sendNotification_Success() {
        NotificationRequest request = new NotificationRequest();
        request.setChannel("EMAIL");
        request.setRecipient("test@example.com");
        request.setSubject("Test Subject");
        request.setMessage("Test message body");

        NotificationResponse response = notificationService.sendNotification(request);

        assertNotNull(response);
        assertEquals("EMAIL", response.getChannel());
        assertEquals("test@example.com", response.getRecipient());
        assertEquals("Test Subject", response.getSubject());
        assertTrue(response.getStatus().equals("SENT") || response.getStatus().equals("FAILED"));
    }

    @Test
    void processBankingEvent_Success() {
        EventPayload event = new EventPayload();
        event.setEventId("evt-123");
        event.setEventType("ACCOUNT_CREATED");
        event.setAggregateType("Account");
        event.setAggregateId("ACC001");
        event.setEmail("user@example.com");

        // Should not throw exception
        assertDoesNotThrow(() -> notificationService.processBankingEvent(event));
    }

    @Test
    void getNotification_Success() {
        NotificationRequest request = new NotificationRequest();
        request.setChannel("SMS");
        request.setRecipient("+1234567890");
        request.setSubject("SMS Test");
        request.setMessage("SMS body");

        NotificationResponse sent = notificationService.sendNotification(request);
        NotificationResponse retrieved = notificationService.getNotification(sent.getNotificationId());

        assertNotNull(retrieved);
        assertEquals(sent.getNotificationId(), retrieved.getNotificationId());
    }

    @Test
    void getNotification_NotFound_ThrowsException() {
        assertThrows(IllegalArgumentException.class,
            () -> notificationService.getNotification("nonexistent-id"));
    }

    @Test
    void getAllNotifications_ReturnsList() {
        NotificationRequest req1 = new NotificationRequest();
        req1.setChannel("EMAIL");
        req1.setRecipient("test1@example.com");
        req1.setSubject("Test 1");
        req1.setMessage("Body 1");
        notificationService.sendNotification(req1);

        NotificationRequest req2 = new NotificationRequest();
        req2.setChannel("PUSH");
        req2.setRecipient("device-token-123");
        req2.setSubject("Test 2");
        req2.setMessage("Body 2");
        notificationService.sendNotification(req2);

        var notifications = notificationService.getAllNotifications();
        assertTrue(notifications.size() >= 2);
    }
}
