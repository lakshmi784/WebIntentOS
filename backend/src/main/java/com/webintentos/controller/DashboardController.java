package com.webintentos.controller;

import com.webintentos.auth.Role;
import com.webintentos.approval.ApprovalStatus;
import com.webintentos.entity.User;
import com.webintentos.repository.*;
import com.webintentos.security.CurrentUserService;

import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final WorkflowRecordRepository workflows;
    private final ExecutionRecordRepository executions;
    private final ApprovalRequestRepository approvals;
    private final AuditEventRepository auditEvents;
    private final CurrentUserService currentUserService;

    public DashboardController(
            WorkflowRecordRepository workflows,
            ExecutionRecordRepository executions,
            ApprovalRequestRepository approvals,
            AuditEventRepository auditEvents,
            CurrentUserService currentUserService) {

        this.workflows = workflows;
        this.executions = executions;
        this.approvals = approvals;
        this.auditEvents = auditEvents;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/summary")
    @Transactional(readOnly = true)
    public DashboardSummary getSummary() {

        User user = currentUserService.getCurrentUser();

        Long userId = user.getId();

        boolean admin = user.getRole() == Role.ADMIN;

        boolean reviewer = admin ||
                user.getRole() == Role.MANAGER;

        long totalWorkflows = admin
                ? workflows.count()
                : workflows.countByOwnerUserId(userId);

        long successfulExecutions = admin
                ? executions.countByStatus("COMPLETED")
                : executions.countByWorkflow_OwnerUserIdAndStatus(
                        userId, "COMPLETED");

        long failedExecutions = admin
                ? executions.countByStatus("FAILED")
                : executions.countByWorkflow_OwnerUserIdAndStatus(
                        userId, "FAILED");

        long pendingApprovals = reviewer
                ? approvals.countByStatus(ApprovalStatus.PENDING)
                : approvals.countByRequestedBy_IdAndStatus(
                        userId, ApprovalStatus.PENDING);

        long completedApprovals = reviewer
                ? approvals.countByExecutedAtIsNotNull()
                : approvals.countByRequestedBy_IdAndExecutedAtIsNotNull(
                        userId);

        long totalAuditEvents = admin
                ? auditEvents.count()
                : auditEvents.countByActorUserId(userId);

        return new DashboardSummary(
                totalWorkflows,
                successfulExecutions,
                failedExecutions,
                pendingApprovals,
                completedApprovals,
                totalAuditEvents,
                user.getRole().name()
        );
    }

    public record DashboardSummary(
            long totalWorkflows,
            long successfulExecutions,
            long failedExecutions,
            long pendingApprovals,
            long completedApprovals,
            long totalAuditEvents,
            String role
    ) {}
}
