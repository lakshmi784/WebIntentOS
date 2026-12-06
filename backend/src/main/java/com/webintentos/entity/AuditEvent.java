package com.webintentos.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "audit_events",
    indexes = {
        @Index(name = "idx_audit_actor", columnList = "actor_user_id"),
        @Index(name = "idx_audit_workflow", columnList = "workflow_id"),
        @Index(name = "idx_audit_action", columnList = "action"),
        @Index(name = "idx_audit_time", columnList = "created_at")
    }
)
public class AuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "actor_user_id", updatable = false)
    private Long actorUserId;

    @Column(name = "actor_role", length = 30, updatable = false)
    private String actorRole;

    @Column(nullable = false, length = 80, updatable = false)
    private String action;

    @Column(nullable = false, length = 30, updatable = false)
    private String outcome;

    @Column(name = "workflow_id", length = 100, updatable = false)
    private String workflowId;

    @Column(name = "approval_id", updatable = false)
    private Long approvalId;

    @Column(nullable = false, length = 1000, updatable = false)
    private String details;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AuditEvent() {
    }

    public AuditEvent(
            Long actorUserId,
            String actorRole,
            String action,
            String outcome,
            String workflowId,
            Long approvalId,
            String details
    ) {
        this.actorUserId = actorUserId;
        this.actorRole = actorRole;
        this.action = action;
        this.outcome = outcome;
        this.workflowId = workflowId;
        this.approvalId = approvalId;
        this.details = details;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Long getActorUserId() {
        return actorUserId;
    }

    public String getActorRole() {
        return actorRole;
    }

    public String getAction() {
        return action;
    }

    public String getOutcome() {
        return outcome;
    }

    public String getWorkflowId() {
        return workflowId;
    }

    public Long getApprovalId() {
        return approvalId;
    }

    public String getDetails() {
        return details;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
