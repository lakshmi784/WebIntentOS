package com.webintentos.approval;

import java.time.LocalDateTime;
import java.util.List;

public record ApprovalResponse(
        Long approvalId,
        String workflowId,
        String workflowTitle,
        String instruction,
        String riskLevel,
        ApprovalStatus status,
        Long requestedById,
        String requestedByName,
        Long reviewedById,
        String reviewedByName,
        String requestReason,
        String reviewComment,
        LocalDateTime requestedAt,
        LocalDateTime reviewedAt,
        String targetTeam,
        List<PaymentScopeItem> paymentScope,
        LocalDateTime executedAt,
        Long executedBy
) {
}
