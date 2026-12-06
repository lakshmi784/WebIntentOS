package com.webintentos.dto;

public record IntentResponse(
        String instruction,
        String domain,
        String operation,
        String paymentStatus,
        String dateFilter,
        String groupBy,
        String riskLevel,
        boolean approvalRequired,
        boolean supported,
        String message
) {
}