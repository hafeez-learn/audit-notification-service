package com.banking.audit.repository;

import com.banking.audit.model.AuditEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {
    Optional<AuditEvent> findByEventId(String eventId);
    Page<AuditEvent> findByAggregateIdOrderByCreatedAtDesc(String aggregateId, Pageable pageable);
    Page<AuditEvent> findByEventTypeOrderByCreatedAtDesc(String eventType, Pageable pageable);
    Page<AuditEvent> findByUserIdOrderByCreatedAtDesc(String userId, Pageable pageable);
}
