package com.webintentos.policy;

import java.time.LocalDateTime;

public record PolicyResult(

        String domain,

        String operation,

        PolicyDecision decision,

        String riskLevel,

        boolean approvalRequired,

        boolean executionAllowed,

        String reason,

        LocalDateTime evaluatedAt

) {
}
