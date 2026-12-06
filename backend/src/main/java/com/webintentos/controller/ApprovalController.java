package com.webintentos.controller;

import com.webintentos.approval.ApprovalStatus;
import com.webintentos.approval.ApprovalResponse;
import com.webintentos.approval.ApprovalDecisionRequest;
import com.webintentos.approval.ApprovalSummaryResponse;
import com.webintentos.service.ApprovalService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/approvals")
public class ApprovalController {

    private final ApprovalService approvalService;

    public ApprovalController(
            ApprovalService approvalService
    ) {
        this.approvalService = approvalService;
    }

    @PostMapping("/request/{workflowId}")
    @ResponseStatus(HttpStatus.CREATED)
    public ApprovalResponse requestApproval(
            @PathVariable String workflowId
    ) {
        try {
            return approvalService.requestApproval(workflowId);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Unable to create approval request due to a data conflict"
            );
        }
    }

    @GetMapping
    public List<ApprovalResponse> getApprovals(
            @RequestParam(required = false)
            ApprovalStatus status
    ) {
        return approvalService.getApprovals(status);
    }

    @GetMapping("/summary")
    public ApprovalSummaryResponse getSummary() {
        return approvalService.getSummary();
    }

    @GetMapping("/{id}")
    public ApprovalResponse getApproval(
            @PathVariable Long id
    ) {
        return approvalService.getApproval(id);
    }

    @GetMapping("/workflow/{workflowId}")
    public ApprovalResponse getWorkflowApproval(
            @PathVariable String workflowId
    ) {
        return approvalService.getWorkflowApproval(workflowId);
    }

    @PutMapping("/{id}/decision")
    public ApprovalResponse reviewApproval(
            @PathVariable Long id,
            @Valid @RequestBody ApprovalDecisionRequest request
    ) {
        return approvalService.reviewApproval(id, request);
    }
}
