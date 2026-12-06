package com.webintentos.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.webintentos.entity.Payment;
import com.webintentos.dto.IntentResponse;
import com.webintentos.execution.ExecutionStatus;
import com.webintentos.execution.PaymentExecutionResult;
import com.webintentos.execution.WorkflowExecutionResult;
import com.webintentos.policy.PolicyDecision;
import com.webintentos.policy.PolicyResult;
import com.webintentos.workflow.WorkflowPlan;
import com.webintentos.workflow.WorkflowStep;
import com.webintentos.workflow.WorkflowStepStatus;

@Service
public class WorkflowExecutionService {

    private final WorkflowPlanningService planningService;
    private final PolicyValidationService policyService;
    private final PaymentService paymentService;

    private static final Set<String> READ_ONLY_OPERATIONS =
            Set.of(
                    "RETRIEVE",
                    "ANALYZE",
                    "GENERATE_REPORT",
                    "IDENTIFY_FOLLOW_UP"
            );

    public WorkflowExecutionService(
            WorkflowPlanningService planningService,
            PolicyValidationService policyService,
            PaymentService paymentService) {

        this.planningService = planningService;
        this.policyService = policyService;
        this.paymentService = paymentService;
    }

    @Transactional(readOnly = true)
    public WorkflowExecutionResult executeWorkflow(
            String instruction) {

        WorkflowPlan plan =
                planningService.generatePlan(instruction);

        return executeWorkflow(plan);
    }

    @Transactional(readOnly = true)
    public WorkflowExecutionResult executeWorkflow(
            WorkflowPlan plan) {

        LocalDateTime startedAt = LocalDateTime.now();

        String executionId =
                "EX-" + UUID.randomUUID();

        IntentResponse intent = plan.intent();

        PolicyResult policy =
                policyService.evaluateIntent(intent);

        List<WorkflowStep> steps =
                new ArrayList<>(plan.steps());

        // Reject prohibited operations.
        if (!plan.supported()
                || policy.decision() == PolicyDecision.BLOCKED) {

            return finish(
                    executionId,
                    plan,
                    policy,
                    ExecutionStatus.BLOCKED,
                    steps,
                    null,
                    startedAt,
                    policy.reason()
            );
        }

        // Sensitive operations must not execute.
        if (policy.decision()
                == PolicyDecision.APPROVAL_REQUIRED) {

            return finish(
                    executionId,
                    plan,
                    policy,
                    ExecutionStatus.WAITING_APPROVAL,
                    steps,
                    null,
                    startedAt,
                    "Sensitive operation held. Approval and action confirmation are required."
            );
        }

        // Additional read-only execution restriction.
        if (!policy.executionAllowed()
                || !READ_ONLY_OPERATIONS.contains(
                        intent.operation())) {

            return finish(
                    executionId,
                    plan,
                    policy,
                    ExecutionStatus.BLOCKED,
                    steps,
                    null,
                    startedAt,
                    "Operation is not permitted by the read-only execution engine."
            );
        }

        try {

            // Local synthetic-data demo only.
            // Saved workflow access is validated by the history service.
            updateStep(
                    steps,
                    "VALIDATE_PERMISSIONS",
                    WorkflowStepStatus.SKIPPED,
                    "Saved workflow access is validated separately by the history service."
            );

            List<Payment> payments =
                    paymentService.getFilteredPayments(
                            intent.paymentStatus(),
                            intent.dateFilter()
                    );

            updateStep(
                    steps,
                    "VALIDATE_FILTERS",
                    WorkflowStepStatus.COMPLETED,
                    "Payment filters validated."
            );

            updateStep(
                    steps,
                    "FETCH_PAYMENTS",
                    WorkflowStepStatus.COMPLETED,
                    payments.size() + " matching payments retrieved."
            );

            long successfulPayments = payments.stream()
                    .filter(p -> "SUCCESS".equalsIgnoreCase(
                            p.getPaymentStatus()))
                    .count();

            long failedPayments = payments.stream()
                    .filter(p -> "FAILED".equalsIgnoreCase(
                            p.getPaymentStatus()))
                    .count();

            long pendingPayments = payments.stream()
                    .filter(p -> "PENDING".equalsIgnoreCase(
                            p.getPaymentStatus()))
                    .count();

            List<Payment> followUpPayments = payments.stream()
                    .filter(p -> "FAILED".equalsIgnoreCase(
                            p.getPaymentStatus()))
                    .filter(p -> !p.isResolved())
                    .toList();

            Map<String, BigDecimal> amountsByCurrency =
                    new LinkedHashMap<>();

            Map<String, Long> failureReasons =
                    new LinkedHashMap<>();

            for (Payment payment : payments) {

                amountsByCurrency.merge(
                        payment.getCurrency(),
                        payment.getAmount(),
                        BigDecimal::add
                );

                if ("FAILED".equalsIgnoreCase(
                        payment.getPaymentStatus())) {

                    String reason = payment.getFailureReason();

                    if (reason == null || reason.isBlank()) {
                        reason = "Unspecified";
                    }

                    failureReasons.merge(reason, 1L, Long::sum);
                }
            }

            BigDecimal totalAmount =
                    amountsByCurrency.isEmpty()
                            ? BigDecimal.ZERO
                            : amountsByCurrency.size() == 1
                                ? amountsByCurrency.values()
                                    .iterator().next()
                                : null;

            updateStep(
                    steps,
                    "GROUP_PAYMENTS",
                    WorkflowStepStatus.COMPLETED,
                    "Payments grouped by failure reason."
            );

            updateStep(
                    steps,
                    "CALCULATE_SUMMARY",
                    WorkflowStepStatus.COMPLETED,
                    "Payment statistics calculated."
            );

            updateStep(
                    steps,
                    "IDENTIFY_FOLLOW_UP",
                    WorkflowStepStatus.COMPLETED,
                    followUpPayments.size()
                            + " unresolved failed payments identified."
            );

            String report = null;

            if ("GENERATE_REPORT".equals(intent.operation())) {

                report =
                        "PAYMENT INTELLIGENCE REPORT\n"
                        + "Status filter: "
                        + intent.paymentStatus() + "\n"
                        + "Date filter: "
                        + intent.dateFilter() + "\n"
                        + "Total payments: "
                        + payments.size() + "\n"
                        + "Successful payments: "
                        + successfulPayments + "\n"
                        + "Failed payments: "
                        + failedPayments + "\n"
                        + "Pending payments: "
                        + pendingPayments + "\n"
                        + "Unresolved failed payments: "
                        + followUpPayments.size() + "\n"
                        + "Amounts by currency: "
                        + amountsByCurrency + "\n"
                        + "Failure reasons: "
                        + failureReasons;

                updateStep(
                        steps,
                        "GENERATE_REPORT",
                        WorkflowStepStatus.COMPLETED,
                        "Structured payment report generated."
                );
            }

            // Basic result consistency verification.
            long groupedFailures = failureReasons.values()
                    .stream()
                    .mapToLong(Long::longValue)
                    .sum();

            if (groupedFailures != failedPayments
                    || successfulPayments
                        + failedPayments
                        + pendingPayments != payments.size()
                    || followUpPayments.size() > failedPayments) {

                throw new IllegalStateException(
                        "Payment result verification failed."
                );
            }

            updateStep(
                    steps,
                    "VERIFY_RESULTS",
                    WorkflowStepStatus.COMPLETED,
                    "Payment counts and failure groups verified."
            );

            PaymentExecutionResult result =
                    new PaymentExecutionResult(
                            intent.operation(),
                            intent.paymentStatus(),
                            intent.dateFilter(),
                            payments.size(),
                            successfulPayments,
                            failedPayments,
                            pendingPayments,
                            followUpPayments.size(),
                            totalAmount,
                            amountsByCurrency,
                            failureReasons,
                            payments,
                            followUpPayments,
                            report,
                            "Read-only payment processing completed."
                    );

            updateStep(
                    steps,
                    "PRESENT_RESULTS",
                    WorkflowStepStatus.COMPLETED,
                    "Structured API results prepared."
            );

            updateStep(
                    steps,
                    "RECORD_AUDIT",
                    WorkflowStepStatus.SKIPPED,
                    "Audit recording is handled by transactional execution history persistence."
            );

            return finish(
                    executionId,
                    plan,
                    policy,
                    ExecutionStatus.COMPLETED,
                    steps,
                    result,
                    startedAt,
                    "Read-only workflow execution completed successfully."
            );

        } catch (RuntimeException exception) {

            for (int i = 0; i < steps.size(); i++) {

                WorkflowStep step = steps.get(i);

                if (step.status() == WorkflowStepStatus.PENDING) {

                    updateStep(
                            steps,
                            step.action(),
                            WorkflowStepStatus.FAILED,
                            "Execution could not complete this step."
                    );

                    break;
                }
            }

            return finish(
                    executionId,
                    plan,
                    policy,
                    ExecutionStatus.FAILED,
                    steps,
                    null,
                    startedAt,
                    "Workflow execution failed before completion."
            );
        }
    }

    private void updateStep(
            List<WorkflowStep> steps,
            String action,
            WorkflowStepStatus status,
            String description) {

        for (int i = 0; i < steps.size(); i++) {

            WorkflowStep step = steps.get(i);

            if (action.equals(step.action())) {

                steps.set(
                        i,
                        new WorkflowStep(
                                step.stepNumber(),
                                step.action(),
                                step.title(),
                                description,
                                status,
                                step.riskLevel(),
                                step.approvalRequired()
                        )
                );

                return;
            }
        }
    }

    private WorkflowExecutionResult finish(
            String executionId,
            WorkflowPlan plan,
            PolicyResult policy,
            ExecutionStatus status,
            List<WorkflowStep> steps,
            PaymentExecutionResult result,
            LocalDateTime startedAt,
            String message) {

        LocalDateTime completedAt = LocalDateTime.now();

        int completedSteps = (int) steps.stream()
                .filter(step ->
                        step.status()
                                == WorkflowStepStatus.COMPLETED)
                .count();

        long durationMs = Duration.between(
                startedAt,
                completedAt
        ).toMillis();

        return new WorkflowExecutionResult(
                executionId,
                plan.workflowId(),
                plan.instruction(),
                plan.title(),
                status,
                policy.riskLevel(),
                policy.approvalRequired(),
                policy,
                steps.size(),
                completedSteps,
                List.copyOf(steps),
                result,
                startedAt,
                completedAt,
                durationMs,
                message
        );
    }
}

