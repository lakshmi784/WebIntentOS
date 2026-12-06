package com.webintentos.service;

import com.webintentos.entity.AuditEvent;
import com.webintentos.entity.User;
import com.webintentos.repository.AuditEventRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AuditEventRepository auditRepository;

    public AuditService(AuditEventRepository auditRepository) {
        this.auditRepository = auditRepository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordSuccess(
            User actor,
            String action,
            String workflowId,
            Long approvalId,
            String details
    ) {
        AuditEvent event = new AuditEvent(
                actor.getId(),
                actor.getRole().name(),
                action,
                "SUCCESS",
                workflowId,
                approvalId,
                details
        );

        auditRepository.saveAndFlush(event);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordOutcome(
            User actor,
            String action,
            String outcome,
            String workflowId,
            Long approvalId,
            String details
    ) {
        AuditEvent event = new AuditEvent(
                actor.getId(),
                actor.getRole().name(),
                action,
                outcome,
                workflowId,
                approvalId,
                details
        );

        auditRepository.saveAndFlush(event);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordIndependent(
            Long actorUserId,
            String actorRole,
            String action,
            String outcome,
            String details
    ) {
        AuditEvent event = new AuditEvent(
                actorUserId,
                actorRole,
                action,
                outcome,
                null,
                null,
                details
        );

        auditRepository.saveAndFlush(event);
    }
}
