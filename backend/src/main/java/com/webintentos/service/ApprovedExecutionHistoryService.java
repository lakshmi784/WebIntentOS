package com.webintentos.service;

import com.webintentos.entity.ApprovalRequest;
import com.webintentos.entity.Payment;
import com.webintentos.execution.*;
import com.webintentos.workflow.*;
import com.webintentos.policy.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import java.time.LocalDateTime;
import java.time.Duration;
import java.math.BigDecimal;
import java.util.*;

@Service
public class ApprovedExecutionHistoryService {

    private final WorkflowHistoryService historyService;

    public ApprovedExecutionHistoryService(
            WorkflowHistoryService historyService) {

        this.historyService = historyService;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public String recordExecution(
            ApprovalRequest approval,
            List<Payment> payments,
            LocalDateTime startedAt) {

        WorkflowPlan plan = historyService.getWorkflow(
                approval.getWorkflow().getWorkflowId()
        );

        String executionId =
                "EX-APPROVAL-" + approval.getId();

        if (payments.isEmpty() || payments.stream().anyMatch(
                payment -> !"Finance Team".equals(
                    payment.getAssignedTeam())
                    || !"FAILED".equalsIgnoreCase(
                        payment.getPaymentStatus())
                    || payment.isResolved())) {

            throw new IllegalStateException(
                    "Approved assignment verification failed."
            );
        }

        LocalDateTime completedAt = LocalDateTime.now();

        Map<String, BigDecimal> amounts =
                new LinkedHashMap<>();

        Map<String, Long> failureReasons =
                new LinkedHashMap<>();

        for (Payment payment : payments) {

            amounts.merge(
                    payment.getCurrency(),
                    payment.getAmount(),
                    BigDecimal::add
            );

            String reason = payment.getFailureReason();

            failureReasons.merge(
                    reason == null || reason.isBlank()
                        ? "Unspecified" : reason,
                    1L,
                    Long::sum
            );
        }

        BigDecimal totalAmount = amounts.size() == 1
                ? amounts.values().iterator().next()
                : null;

        String message = "Approved assignment completed for "
                + payments.size()
                + " payment records. Approval #"
                + approval.getId() + ".";

        PaymentExecutionResult paymentResult =
                new PaymentExecutionResult(
                        plan.intent().operation(),
                        plan.intent().paymentStatus(),
                        plan.intent().dateFilter(),
                        payments.size(),
                        0,
                        payments.size(),
                        0,
                        payments.size(),
                        totalAmount,
                        amounts,
                        failureReasons,
                        List.copyOf(payments),
                        List.copyOf(payments),
                        null,
                        message
                );

        PolicyResult policy = new PolicyResult(
                plan.intent().domain(),
                plan.intent().operation(),
                PolicyDecision.ALLOWED,
                plan.riskLevel(),
                true,
                true,
                "Independent approval verified. Approval #"
                    + approval.getId(),
                completedAt
        );

        List<WorkflowStep> steps = new ArrayList<>();

        for (WorkflowStep step : plan.steps()) {

            String detail = switch (step.action()) {
                case "VALIDATE_PERMISSIONS" ->
                    "Original requester and independent reviewer verified.";

                case "VALIDATE_FILTERS" ->
                    "Approved payment eligibility verified.";

                case "FETCH_PAYMENTS" ->
                    payments.size() + " approved payment records retrieved.";

                case "CONFIRM_ACTION_DETAILS" ->
                    "Approved payment scope and target team verified.";

                case "REQUEST_APPROVAL" ->
                    "Independent approval #" + approval.getId() + " verified.";

                case "ASSIGN_TEAM" ->
                    payments.size() + " payments assigned to Finance Team.";

                case "VERIFY_RESULTS" ->
                    "Assignment verified; payment status remains unchanged.";

                case "PRESENT_RESULTS" ->
                    "Structured assignment results prepared.";

                case "RECORD_AUDIT" ->
                    "Execution history and audit saved in the same transaction.";

                default -> null;
            };

            steps.add(new WorkflowStep(
                    step.stepNumber(),
                    step.action(),
                    step.title(),
                    detail == null
                        ? "Not required for approved assignment."
                        : detail,
                    detail == null
                        ? WorkflowStepStatus.SKIPPED
                        : WorkflowStepStatus.COMPLETED,
                    step.riskLevel(),
                    step.approvalRequired()
            ));
        }

        int completedSteps = (int) steps.stream()
                .filter(step -> step.status()
                    == WorkflowStepStatus.COMPLETED)
                .count();

        WorkflowExecutionResult result =
                new WorkflowExecutionResult(
                        executionId,
                        plan.workflowId(),
                        plan.instruction(),
                        plan.title(),
                        ExecutionStatus.COMPLETED,
                        plan.riskLevel(),
                        true,
                        policy,
                        steps.size(),
                        completedSteps,
                        List.copyOf(steps),
                        paymentResult,
                        startedAt,
                        completedAt,
                        Math.max(0, Duration.between(
                            startedAt, completedAt).toMillis()),
                        message
                );

        historyService.saveExecution(result);

        return executionId;
    }
}