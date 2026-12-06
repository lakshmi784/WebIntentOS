package com.webintentos.execution;

import java.time.LocalDateTime;
import java.util.List;

import com.webintentos.policy.PolicyResult;
import com.webintentos.workflow.WorkflowStep;

public record WorkflowExecutionResult(

        String executionId,
        String workflowId,
        String instruction,
        String title,

        ExecutionStatus status,
        String riskLevel,
        boolean approvalRequired,

        PolicyResult policy,

        int totalSteps,
        int completedSteps,

        List<WorkflowStep> steps,

        PaymentExecutionResult result,

        LocalDateTime startedAt,
        LocalDateTime completedAt,
        long durationMs,

        String message

) {
}
