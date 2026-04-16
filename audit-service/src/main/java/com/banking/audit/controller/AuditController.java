package com.banking.audit.controller;

import com.banking.audit.dto.AuditEventRequest;
import com.banking.audit.dto.AuditEventResponse;
import com.banking.audit.service.AuditService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @PostMapping("/events")
    public ResponseEntity<AuditEventResponse> logEvent(@RequestBody AuditEventRequest request) {
        return ResponseEntity.ok(auditService.logEvent(request));
    }

    @GetMapping("/events/{eventId}")
    public ResponseEntity<AuditEventResponse> getEvent(@PathVariable String eventId) {
        return ResponseEntity.ok(auditService.getEvent(eventId));
    }

    @GetMapping("/aggregate/{aggregateId}")
    public ResponseEntity<List<AuditEventResponse>> getEventsForAggregate(
            @PathVariable String aggregateId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(auditService.getEventsForAggregate(aggregateId, page, size));
    }

    @GetMapping("/type/{eventType}")
    public ResponseEntity<List<AuditEventResponse>> getEventsByType(
            @PathVariable String eventType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(auditService.getEventsByType(eventType, page, size));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<AuditEventResponse>> getEventsByUser(
            @PathVariable String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(auditService.getEventsByUser(userId, page, size));
    }

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Audit Service is healthy");
    }
}
