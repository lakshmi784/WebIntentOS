package com.webintentos.approval;

public record ApprovalSummaryResponse(

        long totalRequests,

        long pendingRequests,

        long approvedRequests,

        long rejectedRequests

) {
}
