package com.webintentos.workflow;

import java.time.LocalDateTime;
import java.util.List;

import com.webintentos.dto.IntentResponse;

public record WorkflowPlan(

        String workflowId,

        String instruction,

        IntentResponse intent,

        String title,

        String description,

        String status,

        String riskLevel,

        boolean approvalRequired,

        boolean supported,

        int totalSteps,

        List<WorkflowStep> steps,

        LocalDateTime createdAt,

        String message

) {
}
