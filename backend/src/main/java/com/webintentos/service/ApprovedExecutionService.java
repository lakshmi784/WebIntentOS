package com.webintentos.service;

import com.webintentos.approval.ApprovalStatus;
import com.webintentos.approval.PaymentScopeItem;
import com.webintentos.entity.ApprovalRequest;
import com.webintentos.entity.Payment;
import com.webintentos.entity.User;
import com.webintentos.repository.ApprovalRequestRepository;
import com.webintentos.repository.PaymentRepository;
import com.webintentos.security.CurrentUserService;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.core.type.TypeReference;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class ApprovedExecutionService {

    private final ApprovalRequestRepository approvalRepository;
    private final PaymentRepository paymentRepository;
    private final CurrentUserService currentUserService;
    private final ObjectMapper objectMapper;
    private final AuditService auditService;
    private final ApprovedExecutionHistoryService executionHistoryService;

    public ApprovedExecutionService(
            ApprovalRequestRepository approvalRepository,
            PaymentRepository paymentRepository,
            CurrentUserService currentUserService,
            ObjectMapper objectMapper,
            AuditService auditService,
            ApprovedExecutionHistoryService executionHistoryService
    ) {
        this.approvalRepository = approvalRepository;
        this.paymentRepository = paymentRepository;
        this.currentUserService = currentUserService;
        this.objectMapper = objectMapper;
        this.auditService = auditService;
        this.executionHistoryService = executionHistoryService;
    }

    @Transactional
    public Map<String, Object> execute(Long approvalId) {

        LocalDateTime startedAt = LocalDateTime.now();

        User currentUser = currentUserService.getCurrentUser();

        ApprovalRequest approval = approvalRepository
                .findByIdForUpdate(approvalId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Approval request not found"
                ));

        if (!Objects.equals(
                approval.getRequestedBy().getId(),
                currentUser.getId()
        ) || !Objects.equals(
                approval.getWorkflow().getOwnerUserId(),
                currentUser.getId()
        )) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only the original requester can execute"
            );
        }

        if (approval.getStatus() != ApprovalStatus.APPROVED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only approved requests can execute"
            );
        }

        if (approval.getReviewedBy() == null
                || approval.getReviewedAt() == null
                || Objects.equals(
                    approval.getReviewedBy().getId(),
                    currentUser.getId()
                )) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Independent approval is required"
            );
        }

        if (approval.getExecutedAt() != null
                || approval.getExecutedBy() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Approval has already been executed"
            );
        }

        if (!"Finance Team".equals(approval.getTargetTeam())
                || !"Assign unresolved failed payments to the Finance Team"
                    .equalsIgnoreCase(
                        approval.getWorkflow().getInstruction().trim()
                    )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Unsupported approved action"
            );
        }

        String scopeJson = approval.getPaymentScopeJson();

        if (scopeJson == null || scopeJson.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Approval has no verified payment scope"
            );
        }

        List<PaymentScopeItem> scope = objectMapper.readValue(
                scopeJson,
                new TypeReference<List<PaymentScopeItem>>() {}
        );

        if (scope == null || scope.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment scope is empty"
            );
        }

        Set<Long> uniqueIds = new HashSet<>();

        for (PaymentScopeItem item : scope) {
            if (item == null
                    || item.paymentId() == null
                    || !uniqueIds.add(item.paymentId())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Invalid payment scope"
                );
            }
        }

        List<PaymentScopeItem> orderedScope = scope.stream()
                .sorted(Comparator.comparing(
                        PaymentScopeItem::paymentId
                ))
                .toList();

        List<Payment> verifiedPayments = new ArrayList<>();

        for (PaymentScopeItem item : orderedScope) {

            Payment payment = paymentRepository
                    .findPaymentForUpdate(item.paymentId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Approved payment no longer exists"
                    ));

            if (!"FAILED".equalsIgnoreCase(
                    payment.getPaymentStatus()
                )
                    || payment.isResolved()
                    || (payment.getAssignedTeam() != null
                        && !payment.getAssignedTeam().isBlank())
                    || !item.equals(
                        PaymentScopeItem.fromPayment(payment)
                    )) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Payment scope changed. New approval required."
                );
            }

            verifiedPayments.add(payment);
        }

        for (Payment payment : verifiedPayments) {
            payment.setAssignedTeam("Finance Team");
        }

        paymentRepository.saveAllAndFlush(verifiedPayments);

        approval.setExecutedAt(LocalDateTime.now());
        approval.setExecutedBy(currentUser.getId());

        approvalRepository.saveAndFlush(approval);

        String executionId = executionHistoryService.recordExecution(approval, verifiedPayments, startedAt);

        auditService.recordSuccess(
                currentUser,
                "APPROVED_WORKFLOW_EXECUTED",
                approval.getWorkflow().getWorkflowId(),
                approval.getId(),
                "Assigned " + verifiedPayments.size()
                    + " verified payment records to Finance Team."
        );

        return Map.of(
                "executionId", executionId,
                "approvalId", approval.getId(),
                "workflowId", approval.getWorkflow().getWorkflowId(),
                "status", "COMPLETED",
                "targetTeam", "Finance Team",
                "updatedPayments", verifiedPayments.size(),
                "paymentIds", orderedScope.stream()
                        .map(PaymentScopeItem::paymentId)
                        .toList(),
                "executedBy", currentUser.getId(),
                "executedAt", approval.getExecutedAt(),
                "message", "Approved payment assignment completed."
        );
    }
}
