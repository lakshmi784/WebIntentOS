package com.webintentos.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import tools.jackson.databind.ObjectMapper;

import com.webintentos.entity.WorkflowRecord;
import com.webintentos.entity.WorkflowStepRecord;
import com.webintentos.entity.ExecutionRecord;
import com.webintentos.entity.ExecutionStepRecord;

import com.webintentos.repository.WorkflowRecordRepository;
import com.webintentos.repository.WorkflowStepRecordRepository;
import com.webintentos.repository.ExecutionRecordRepository;
import com.webintentos.repository.ExecutionStepRecordRepository;

import com.webintentos.workflow.WorkflowPlan;
import com.webintentos.workflow.WorkflowStep;
import com.webintentos.execution.WorkflowExecutionResult;

@Service
public class WorkflowHistoryService {

    @org.springframework.beans.factory.annotation.Autowired
    private com.webintentos.security.CurrentUserService currentUserService;


    private final WorkflowRecordRepository workflowRepository;
    private final WorkflowStepRecordRepository workflowStepRepository;
    private final ExecutionRecordRepository executionRepository;
    private final ExecutionStepRecordRepository executionStepRepository;
    private final ObjectMapper objectMapper;
    private final AuditService auditService;

    public WorkflowHistoryService(
            WorkflowRecordRepository workflowRepository,
            WorkflowStepRecordRepository workflowStepRepository,
            ExecutionRecordRepository executionRepository,
            ExecutionStepRecordRepository executionStepRepository,
            ObjectMapper objectMapper,
            AuditService auditService) {

        this.workflowRepository = workflowRepository;
        this.workflowStepRepository = workflowStepRepository;
        this.executionRepository = executionRepository;
        this.executionStepRepository = executionStepRepository;
        this.objectMapper = objectMapper;
        this.auditService = auditService;
    }

    @Transactional
    public void saveWorkflow(WorkflowPlan plan) {

        if (workflowRepository.existsById(plan.workflowId())) {
            throw new IllegalStateException(
                    "Workflow ID already exists"
            );
        }

        WorkflowRecord record = new WorkflowRecord();
        record.setOwnerUserId(currentUserService.getCurrentUserId());

        record.setWorkflowId(plan.workflowId());
        record.setInstruction(plan.instruction());
        record.setTitle(plan.title());
        record.setStatus(plan.status());
        record.setRiskLevel(plan.riskLevel());
        record.setApprovalRequired(plan.approvalRequired());
        record.setSupported(plan.supported());
        record.setTotalSteps(plan.totalSteps());
        record.setCreatedAt(plan.createdAt());
        record.setMessage(plan.message());

        record.setPlanJson(
                objectMapper.writeValueAsString(plan)
        );

        WorkflowRecord savedWorkflow =
                workflowRepository.save(record);

        for (WorkflowStep step : plan.steps()) {

            WorkflowStepRecord stepRecord =
                    new WorkflowStepRecord();

            stepRecord.setWorkflow(savedWorkflow);
            stepRecord.setStepNumber(step.stepNumber());
            stepRecord.setAction(step.action());
            stepRecord.setTitle(step.title());
            stepRecord.setDescription(step.description());
            stepRecord.setStatus(step.status().name());
            stepRecord.setRiskLevel(step.riskLevel());
            stepRecord.setApprovalRequired(
                    step.approvalRequired()
            );

            workflowStepRepository.save(stepRecord);
        }

        boolean blocked = "BLOCKED".equals(plan.status());

        auditService.recordOutcome(
                currentUserService.getCurrentUser(),
                blocked ? "WORKFLOW_BLOCKED" : "WORKFLOW_CREATED",
                blocked ? "BLOCKED" : "SUCCESS",
                plan.workflowId(),
                null,
                "Workflow planning status: " + plan.status()
                    + ". Risk level: " + plan.riskLevel()
                    + ". Total steps: " + plan.totalSteps()
        );
    }

    @Transactional(readOnly = true)
    public WorkflowPlan getWorkflow(String workflowId) {

        WorkflowRecord record = workflowRepository
                .findById(workflowId)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Workflow not found"
                    )
                );

        currentUserService.validateWorkflowAccess(record.getOwnerUserId());

        if (record.getPlanJson() == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Stored workflow plan is unavailable"
            );
        }

        return objectMapper.readValue(
                record.getPlanJson(),
                WorkflowPlan.class
        );
    }

    @Transactional
    public void saveExecution(
            WorkflowExecutionResult result) {

        WorkflowRecord workflow = workflowRepository
                .findById(result.workflowId())
                .orElseThrow(() ->
                    new IllegalArgumentException(
                        "Original workflow not found"
                    )
                );

        currentUserService.validateWorkflowAccess(workflow.getOwnerUserId());

        if (!workflow.getInstruction().equals(
                result.instruction())) {

            throw new IllegalArgumentException(
                    "Execution instruction does not match workflow"
            );
        }

        if (executionRepository.existsById(
                result.executionId())) {

            throw new IllegalStateException(
                    "Execution ID already exists"
            );
        }

        ExecutionRecord execution = new ExecutionRecord();

        execution.setExecutionId(result.executionId());
        execution.setWorkflow(workflow);
        execution.setTitle(result.title());
        execution.setStatus(result.status().name());
        execution.setRiskLevel(result.riskLevel());
        execution.setApprovalRequired(
                result.approvalRequired()
        );
        execution.setTotalSteps(result.totalSteps());
        execution.setCompletedSteps(result.completedSteps());
        execution.setStartedAt(result.startedAt());
        execution.setCompletedAt(result.completedAt());
        execution.setDurationMs(result.durationMs());
        execution.setMessage(result.message());

        execution.setResultJson(
                objectMapper.writeValueAsString(result)
        );

        ExecutionRecord savedExecution =
                executionRepository.save(execution);

        for (WorkflowStep step : result.steps()) {

            ExecutionStepRecord stepRecord =
                    new ExecutionStepRecord();

            stepRecord.setExecution(savedExecution);
            stepRecord.setStepNumber(step.stepNumber());
            stepRecord.setAction(step.action());
            stepRecord.setTitle(step.title());
            stepRecord.setDescription(step.description());
            stepRecord.setStatus(step.status().name());
            stepRecord.setRiskLevel(step.riskLevel());
            stepRecord.setApprovalRequired(
                    step.approvalRequired()
            );

            executionStepRepository.save(stepRecord);
        }

        String executionStatus = result.status().name();

        String auditAction = switch (executionStatus) {
            case "COMPLETED" -> "WORKFLOW_EXECUTED";
            case "FAILED" -> "EXECUTION_FAILED";
            case "BLOCKED" -> "EXECUTION_BLOCKED";
            case "WAITING_APPROVAL" -> "EXECUTION_HELD";
            default -> "EXECUTION_RECORDED";
        };

        String outcome = "COMPLETED".equals(executionStatus)
                ? "SUCCESS"
                : executionStatus;

        auditService.recordOutcome(
                currentUserService.getCurrentUser(),
                auditAction,
                outcome,
                result.workflowId(),
                null,
                "Execution ID: " + result.executionId()
                    + ". Status: " + executionStatus
                    + ". Completed steps: "
                    + result.completedSteps()
                    + "/" + result.totalSteps()
        );
    }
}
