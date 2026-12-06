package com.webintentos.controller;

import java.util.List;
import java.time.LocalDateTime;
import com.webintentos.dto.IntentResponse;
import com.webintentos.workflow.WorkflowStep;
import com.webintentos.repository.ApprovalRequestRepository;

import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.databind.ObjectMapper;

import com.webintentos.auth.Role;
import com.webintentos.entity.User;
import com.webintentos.entity.WorkflowRecord;
import com.webintentos.entity.ExecutionRecord;

import com.webintentos.repository.WorkflowRecordRepository;
import com.webintentos.repository.ExecutionRecordRepository;

import com.webintentos.security.CurrentUserService;

import com.webintentos.workflow.WorkflowPlan;
import com.webintentos.execution.WorkflowExecutionResult;

@RestController
@RequestMapping("/api/history")
public class WorkflowHistoryController {

    private final WorkflowRecordRepository workflowRepository;
    private final ExecutionRecordRepository executionRepository;
    private final ObjectMapper objectMapper;
    private final ApprovalRequestRepository approvalRepository;
    private final CurrentUserService currentUserService;

    public WorkflowHistoryController(
            WorkflowRecordRepository workflowRepository,
            ExecutionRecordRepository executionRepository,
            ObjectMapper objectMapper,
            ApprovalRequestRepository approvalRepository,
            CurrentUserService currentUserService) {

        this.workflowRepository = workflowRepository;
        this.executionRepository = executionRepository;
        this.objectMapper = objectMapper;
        this.approvalRepository = approvalRepository;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/workflows")
    @Transactional(readOnly = true)
    public List<WorkflowHistoryItem> getWorkflows() {

        User user = currentUserService.getCurrentUser();

        PageRequest page = PageRequest.of(
            0,
            50,
            Sort.by("createdAt").descending()
        );

        List<WorkflowRecord> records;

        if (user.getRole() == Role.ADMIN) {

            records = workflowRepository
                .findAll(page)
                .getContent();

        } else {

            records = workflowRepository
                .findByOwnerUserId(user.getId(), page)
                .getContent();
        }

        return records.stream()
            .map(this::readWorkflow)
            .toList();
    }

    @GetMapping("/executions")
    @Transactional(readOnly = true)
    public List<WorkflowExecutionResult> getExecutions() {

        User user = currentUserService.getCurrentUser();

        PageRequest page = PageRequest.of(
            0,
            50,
            Sort.by("startedAt").descending()
        );

        List<ExecutionRecord> records;

        if (user.getRole() == Role.ADMIN) {

            records = executionRepository
                .findAll(page)
                .getContent();

        } else {

            records = executionRepository
                .findByWorkflow_OwnerUserId(
                    user.getId(),
                    page
                )
                .getContent();
        }

        return records.stream()
            .map(this::readExecution)
            .toList();
    }

    @GetMapping("/executions/{executionId}")
    @Transactional(readOnly = true)
    public WorkflowExecutionResult getExecution(
            @PathVariable("executionId") String executionId) {

        ExecutionRecord record = executionRepository
            .findById(executionId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Execution not found"
                )
            );

        currentUserService.validateWorkflowAccess(
            record.getWorkflow().getOwnerUserId()
        );

        return readExecution(record);
    }

    @GetMapping("/workflows/{workflowId}/executions")
    @Transactional(readOnly = true)
    public List<WorkflowExecutionResult> getWorkflowExecutions(
            @PathVariable("workflowId") String workflowId) {

        WorkflowRecord workflow = workflowRepository
            .findById(workflowId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Workflow not found"
                )
            );

        currentUserService.validateWorkflowAccess(
            workflow.getOwnerUserId()
        );

        return executionRepository
            .findByWorkflow_WorkflowIdOrderByStartedAtDesc(
                workflowId
            )
            .stream()
            .limit(50)
            .map(this::readExecution)
            .toList();
    }

    private WorkflowHistoryItem readWorkflow(
            WorkflowRecord record) {

        WorkflowPlan plan = objectMapper.readValue(
                record.getPlanJson(),
                WorkflowPlan.class
        );

        return new WorkflowHistoryItem(
                plan.workflowId(),
                plan.instruction(),
                plan.intent(),
                plan.title(),
                plan.description(),
                plan.status(),
                plan.riskLevel(),
                plan.approvalRequired(),
                plan.supported(),
                plan.totalSteps(),
                plan.steps(),
                plan.createdAt(),
                plan.message(),
                resolveLifecycleStatus(record)
        );
    }

    private String resolveLifecycleStatus(WorkflowRecord record) {

        if ("BLOCKED".equals(record.getStatus())) {
            return "BLOCKED";
        }

        if (record.isApprovalRequired()) {

            var approval = approvalRepository
                    .findByWorkflow_WorkflowId(
                        record.getWorkflowId()
                    );

            if (approval.isEmpty()) {
                return record.getStatus();
            }

            var request = approval.get();

            if (request.getExecutedAt() != null
                    && request.getExecutedBy() != null) {
                return "COMPLETED";
            }

            return switch (request.getStatus().name()) {
                case "PENDING" -> "PENDING_REVIEW";
                case "APPROVED" -> "APPROVED";
                case "REJECTED" -> "REJECTED";
                default -> record.getStatus();
            };
        }

        return executionRepository
                .findFirstByWorkflow_WorkflowIdOrderByStartedAtDescExecutionIdDesc(
                    record.getWorkflowId()
                )
                .map(ExecutionRecord::getStatus)
                .orElse(record.getStatus());
    }

    public record WorkflowHistoryItem(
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
            String message,
            String lifecycleStatus
    ) {}

    private WorkflowExecutionResult readExecution(
            ExecutionRecord record) {

        return objectMapper.readValue(
            record.getResultJson(),
            WorkflowExecutionResult.class
        );
    }
}
