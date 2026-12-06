package com.webintentos.workflow;

public record WorkflowStep(

        int stepNumber,

        String action,

        String title,

        String description,

        WorkflowStepStatus status,

        String riskLevel,

        boolean approvalRequired

) {
}
