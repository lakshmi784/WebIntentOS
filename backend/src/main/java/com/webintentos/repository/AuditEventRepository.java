package com.webintentos.repository;

import com.webintentos.entity.AuditEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditEventRepository
        extends JpaRepository<AuditEvent, Long> {

    Page<AuditEvent> findByActorUserId(
            Long actorUserId,
            Pageable pageable
    );

    Page<AuditEvent> findByAction(
            String action,
            Pageable pageable
    );

    Page<AuditEvent> findByActorUserIdAndAction(
            Long actorUserId,
            String action,
            Pageable pageable
    );

    long countByActorUserId(Long actorUserId);
}
