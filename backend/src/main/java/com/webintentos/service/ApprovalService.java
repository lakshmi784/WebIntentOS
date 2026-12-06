package com.webintentos.service;

import com.webintentos.approval.ApprovalStatus;
import com.webintentos.approval.ApprovalResponse;
import com.webintentos.approval.ApprovalDecisionRequest;
import com.webintentos.approval.ApprovalSummaryResponse;
import com.webintentos.auth.Role;
import com.webintentos.approval.PaymentScopeItem;
import com.webintentos.repository.PaymentRepository;
import tools.jackson.databind.ObjectMapper;
import com.webintentos.entity.ApprovalRequest;
import com.webintentos.entity.WorkflowRecord;
import com.webintentos.entity.User;
import com.webintentos.repository.ApprovalRequestRepository;
import com.webintentos.repository.WorkflowRecordRepository;
import com.webintentos.security.CurrentUserService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class ApprovalService {

    private final ApprovalRequestRepository approvalRepository;
    private final WorkflowRecordRepository workflowRepository;
    private final CurrentUserService currentUserService;
    private final PaymentRepository paymentRepository;
    private final ObjectMapper objectMapper;
    private final AuditService auditService;

    public ApprovalService(
            ApprovalRequestRepository approvalRepository,
            WorkflowRecordRepository workflowRepository,
            CurrentUserService currentUserService,
            PaymentRepository paymentRepository,
            ObjectMapper objectMapper,
            AuditService auditService
    ) {
        this.approvalRepository = approvalRepository;
        this.workflowRepository = workflowRepository;
        this.currentUserService = currentUserService;
        this.paymentRepository = paymentRepository;
        this.objectMapper = objectMapper;
        this.auditService = auditService;
    }

    @Transactional
    public ApprovalResponse requestApproval(String workflowId) {

        User currentUser = currentUserService.getCurrentUser();

        WorkflowRecord workflow = workflowRepository
                .findById(workflowId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Workflow not found"
                ));

        if (!Objects.equals(
                workflow.getOwnerUserId(),
                currentUser.getId()
        )) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only the workflow owner can request approval"
            );
        }

        if (!workflow.isSupported()
                || !workflow.isApprovalRequired()
                || !"WAITING_APPROVAL".equals(workflow.getStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This workflow is not eligible for approval"
            );
        }

        if (approvalRepository.existsByWorkflow_WorkflowId(
                workflowId
        )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "An approval request already exists"
            );
        }

        ApprovalRequest approval = new ApprovalRequest();

        approval.setWorkflow(workflow);
        approval.setRequestedBy(currentUser);
        approval.setStatus(ApprovalStatus.PENDING);
        approval.setRiskLevel(workflow.getRiskLevel());

        approval.setRequestReason(
                "Sensitive workflow requires independent review."
        );

        if (!"Assign unresolved failed payments to the Finance Team"
                .equalsIgnoreCase(workflow.getInstruction().trim())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This sensitive action is not supported for scoped approval"
            );
        }

        List<PaymentScopeItem> paymentScope = paymentRepository
                .findEligiblePayments()
                .stream()
                .map(PaymentScopeItem::fromPayment)
                .toList();

        if (paymentScope.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No eligible payments found"
            );
        }

        approval.setTargetTeam("Finance Team");

        approval.setPaymentScopeJson(
                objectMapper.writeValueAsString(paymentScope)
        );

        approval.setRequestReason(
                "Independent approval required to assign "
                + paymentScope.size()
                + " unresolved and unassigned failed payments to Finance Team."
        );

ApprovalRequest saved = approvalRepository.saveAndFlush(
                approval
        );

        auditService.recordSuccess(
                currentUser,
                "APPROVAL_REQUESTED",
                workflow.getWorkflowId(),
                saved.getId(),
                "Independent approval requested for "
                    + paymentScope.size()
                    + " payment records."
        );

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ApprovalResponse> getApprovals(
            ApprovalStatus status
    ) {
        User currentUser = currentUserService.getCurrentUser();

        Pageable pageable = PageRequest.of(
                0,
                50,
                Sort.by("requestedAt").descending()
        );

        if (isReviewer(currentUser)) {

            if (status == null) {
                return approvalRepository.findAll(pageable)
                        .map(this::toResponse)
                        .getContent();
            }

            return approvalRepository.findByStatus(
                            status,
                            pageable
                    )
                    .map(this::toResponse)
                    .getContent();
        }

        if (status == null) {
            return approvalRepository.findByRequestedBy_Id(
                            currentUser.getId(),
                            pageable
                    )
                    .map(this::toResponse)
                    .getContent();
        }

        return approvalRepository.findByRequestedBy_IdAndStatus(
                        currentUser.getId(),
                        status,
                        pageable
                )
                .map(this::toResponse)
                .getContent();
    }

    @Transactional(readOnly = true)
    public ApprovalResponse getApproval(Long approvalId) {

        User currentUser = currentUserService.getCurrentUser();

        ApprovalRequest approval = approvalRepository
                .findById(approvalId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Approval request not found"
                ));

        validateReadAccess(currentUser, approval);

        return toResponse(approval);
    }

    @Transactional(readOnly = true)
    public ApprovalResponse getWorkflowApproval(
            String workflowId
    ) {
        User currentUser = currentUserService.getCurrentUser();

        ApprovalRequest approval = approvalRepository
                .findByWorkflow_WorkflowId(workflowId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Approval request not found"
                ));

        validateReadAccess(currentUser, approval);

        return toResponse(approval);
    }

    @Transactional
    public ApprovalResponse reviewApproval(
            Long approvalId,
            ApprovalDecisionRequest request
    ) {
        User reviewer = currentUserService.getCurrentUser();

        if (!isReviewer(reviewer)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Reviewer permission required"
            );
        }

        if (request == null
                || (request.decision() != ApprovalStatus.APPROVED
                && request.decision() != ApprovalStatus.REJECTED)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Decision must be APPROVED or REJECTED"
            );
        }

        if (request.comment() == null
                || request.comment().isBlank()
                || request.comment().length() > 2000) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A valid review comment is required"
            );
        }

        ApprovalRequest approval = approvalRepository
                .findByIdForUpdate(approvalId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Approval request not found"
                ));

        if (Objects.equals(
                approval.getRequestedBy().getId(),
                reviewer.getId()
        )) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Self-approval and self-review are not allowed"
            );
        }

        if (approval.getStatus() != ApprovalStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This request has already been reviewed"
            );
        }

        approval.setStatus(request.decision());
        approval.setReviewedBy(reviewer);
        approval.setReviewComment(request.comment().trim());
        approval.setReviewedAt(LocalDateTime.now());

        ApprovalRequest saved = approvalRepository.saveAndFlush(approval);

        String auditAction =
                request.decision() == ApprovalStatus.APPROVED
                ? "APPROVAL_GRANTED"
                : "APPROVAL_REJECTED";

        auditService.recordSuccess(
                reviewer,
                auditAction,
                saved.getWorkflow().getWorkflowId(),
                saved.getId(),
                "Independent reviewer recorded decision: "
                    + request.decision().name()
        );

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public ApprovalSummaryResponse getSummary() {

        User currentUser = currentUserService.getCurrentUser();

        long pending;
        long approved;
        long rejected;

        if (isReviewer(currentUser)) {

            pending = approvalRepository.countByStatus(
                    ApprovalStatus.PENDING
            );

            approved = approvalRepository.countByStatus(
                    ApprovalStatus.APPROVED
            );

            rejected = approvalRepository.countByStatus(
                    ApprovalStatus.REJECTED
            );

        } else {

            Long userId = currentUser.getId();

            pending = approvalRepository
                    .countByRequestedBy_IdAndStatus(
                            userId,
                            ApprovalStatus.PENDING
                    );

            approved = approvalRepository
                    .countByRequestedBy_IdAndStatus(
                            userId,
                            ApprovalStatus.APPROVED
                    );

            rejected = approvalRepository
                    .countByRequestedBy_IdAndStatus(
                            userId,
                            ApprovalStatus.REJECTED
                    );
        }

        return new ApprovalSummaryResponse(
                pending + approved + rejected,
                pending,
                approved,
                rejected
        );
    }

    private boolean isReviewer(User user) {
        return user.getRole() == Role.MANAGER
                || user.getRole() == Role.ADMIN;
    }

    private void validateReadAccess(
            User user,
            ApprovalRequest approval
    ) {
        if (!isReviewer(user)
                && !Objects.equals(
                        approval.getRequestedBy().getId(),
                        user.getId()
                )) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot access this approval request"
            );
        }
    }

    private ApprovalResponse toResponse(
            ApprovalRequest approval
    ) {
        User requester = approval.getRequestedBy();
        User reviewer = approval.getReviewedBy();

        WorkflowRecord workflow = approval.getWorkflow();

        return new ApprovalResponse(
                approval.getId(),
                workflow.getWorkflowId(),
                workflow.getTitle(),
                workflow.getInstruction(),
                approval.getRiskLevel(),
                approval.getStatus(),
                requester.getId(),
                requester.getFullName(),
                reviewer == null ? null : reviewer.getId(),
                reviewer == null ? null : reviewer.getFullName(),
                approval.getRequestReason(),
                approval.getReviewComment(),
                approval.getRequestedAt(),
                approval.getReviewedAt(),
                approval.getTargetTeam(),
                readPaymentScope(approval),
                approval.getExecutedAt(),
                approval.getExecutedBy()
        );
    }

    private List<PaymentScopeItem> readPaymentScope(
            ApprovalRequest approval
    ) {
        String json = approval.getPaymentScopeJson();

        if (json == null || json.isBlank()) {
            return List.of();
        }

        return objectMapper.readValue(
                json,
                new tools.jackson.core.type.TypeReference<
                        List<PaymentScopeItem>>() {}
        );
    }
}
