package com.webintentos.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.webintentos.dto.IntentResponse;
import com.webintentos.policy.PolicyDecision;
import com.webintentos.policy.PolicyResult;
import com.webintentos.workflow.WorkflowPlan;
import com.webintentos.workflow.WorkflowStep;
import com.webintentos.workflow.WorkflowStepStatus;

@Service
public class WorkflowPlanningService {

    private final IntentService intentService;
    private final PolicyValidationService policyValidationService;

    public WorkflowPlanningService(
            IntentService intentService,
            PolicyValidationService policyValidationService) {

        this.intentService = intentService;
        this.policyValidationService = policyValidationService;
    }

    public WorkflowPlan generatePlan(String instruction) {

        IntentResponse intent =
                intentService.interpretIntent(instruction);

        PolicyResult policy =
                policyValidationService.evaluateIntent(intent);

        String workflowId =
                "WF-" + UUID.randomUUID().toString();

        List<WorkflowStep> steps = new ArrayList<>();

        if (policy.decision() == PolicyDecision.BLOCKED) {

            return new WorkflowPlan(
                    workflowId,
                    instruction,
                    intent,
                    "Blocked workflow",
                    "The requested workflow is prohibited by policy.",
                    "BLOCKED",
                    policy.riskLevel(),
                    false,
                    false,
                    0,
                    List.of(),
                    LocalDateTime.now(),
                    policy.reason()
            );
        }

        String title = switch (intent.operation()) {

            case "RETRIEVE" ->
                    "Payment Retrieval Workflow";

            case "ANALYZE" ->
                    "Payment Analysis Workflow";

            case "GENERATE_REPORT" ->
                    "Payment Reporting Workflow";

            case "IDENTIFY_FOLLOW_UP" ->
                    "Payment Follow-up Workflow";

            case "ASSIGN_TEAM" ->
                    "Payment Team Assignment Workflow";

            case "MARK_RESOLVED" ->
                    "Payment Resolution Workflow";

            default ->
                    "Payment Workflow";
        };

        addStep(
                steps,
                "VALIDATE_PERMISSIONS",
                "Validate permissions",
                "Verify user authorization before execution.",
                "LOW",
                false
        );

        addStep(
                steps,
                "VALIDATE_FILTERS",
                "Validate payment filters",
                "Payment status: " + intent.paymentStatus()
                        + ", Date filter: " + intent.dateFilter(),
                "LOW",
                false
        );

        addStep(
                steps,
                "FETCH_PAYMENTS",
                "Retrieve payment records",
                "Retrieve matching payment records from MySQL.",
                "LOW",
                false
        );

        if ("FAILURE_REASON".equals(intent.groupBy())) {

            addStep(
                    steps,
                    "GROUP_PAYMENTS",
                    "Group payments by failure reason",
                    "Categorize matching payments by failure reason.",
                    "LOW",
                    false
            );
        }

        switch (intent.operation()) {

            case "ANALYZE" -> {

                addStep(
                        steps,
                        "CALCULATE_SUMMARY",
                        "Calculate payment summary",
                        "Calculate payment counts and total amounts.",
                        "LOW",
                        false
                );
            }

            case "GENERATE_REPORT" -> {

                addStep(
                        steps,
                        "CALCULATE_SUMMARY",
                        "Calculate payment summary",
                        "Prepare payment statistics.",
                        "LOW",
                        false
                );

                addStep(
                        steps,
                        "GENERATE_REPORT",
                        "Generate payment report",
                        "Prepare a structured payment report.",
                        "LOW",
                        false
                );
            }

            case "IDENTIFY_FOLLOW_UP" -> {

                addStep(
                        steps,
                        "IDENTIFY_FOLLOW_UP",
                        "Identify follow-up cases",
                        "Identify unresolved failed payments.",
                        "LOW",
                        false
                );
            }

            case "ASSIGN_TEAM", "MARK_RESOLVED" -> {

                addStep(
                        steps,
                        "CONFIRM_ACTION_DETAILS",
                        "Confirm action details",
                        "Confirm exact payment records and requested changes.",
                        "HIGH",
                        false
                );

                addStep(
                        steps,
                        "REQUEST_APPROVAL",
                        "Request human approval",
                        "Obtain authorized approval before changing records.",
                        "HIGH",
                        true
                );

                if ("ASSIGN_TEAM".equals(intent.operation())) {

                    addStep(
                            steps,
                            "ASSIGN_TEAM",
                            "Assign payments to team",
                            "Assign approved payment records to the confirmed team.",
                            "HIGH",
                            true
                    );

                } else {

                    addStep(
                            steps,
                            "MARK_RESOLVED",
                            "Mark payments as resolved",
                            "Update only the approved payment records.",
                            "HIGH",
                            true
                    );
                }
            }

            default -> {
                // Retrieval requires no additional processing.
            }
        }

        addStep(
                steps,
                "VERIFY_RESULTS",
                "Verify results",
                "Check whether the requested operation was completed correctly.",
                "LOW",
                false
        );

        addStep(
                steps,
                "PRESENT_RESULTS",
                "Present results",
                "Display structured results to the user.",
                "LOW",
                false
        );

        addStep(
                steps,
                "RECORD_AUDIT",
                "Record audit history",
                "Record workflow actions and outcomes.",
                "LOW",
                false
        );

        boolean approvalRequired =
                policy.decision() == PolicyDecision.APPROVAL_REQUIRED;

        String workflowStatus = approvalRequired
                ? "WAITING_APPROVAL"
                : "PLANNED";

        String message = approvalRequired
                ? "Workflow requires confirmed action details and authorized human approval. No action has been executed."
                : "Workflow plan permitted by operation policy. User authorization is still required. No action has been executed.";

        return new WorkflowPlan(
                workflowId,
                intent.instruction(),
                intent,
                title,
                "Workflow generated after operation policy evaluation.",
                workflowStatus,
                policy.riskLevel(),
                approvalRequired,
                true,
                steps.size(),
                List.copyOf(steps),
                LocalDateTime.now(),
                message
        );
    }

    private void addStep(
            List<WorkflowStep> steps,
            String action,
            String title,
            String description,
            String riskLevel,
            boolean approvalRequired) {

        steps.add(
                new WorkflowStep(
                        steps.size() + 1,
                        action,
                        title,
                        description,
                        WorkflowStepStatus.PENDING,
                        riskLevel,
                        approvalRequired
                )
        );
    }
}
