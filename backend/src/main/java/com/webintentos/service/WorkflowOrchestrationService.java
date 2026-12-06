package com.webintentos.service;

import org.springframework.stereotype.Service;

import com.webintentos.workflow.WorkflowPlan;
import com.webintentos.execution.WorkflowExecutionResult;

@Service
public class WorkflowOrchestrationService {

    private final WorkflowPlanningService planningService;
    private final WorkflowExecutionService executionService;
    private final WorkflowHistoryService historyService;

    public WorkflowOrchestrationService(
            WorkflowPlanningService planningService,
            WorkflowExecutionService executionService,
            WorkflowHistoryService historyService) {

        this.planningService = planningService;
        this.executionService = executionService;
        this.historyService = historyService;
    }

    public WorkflowPlan generateAndSavePlan(
            String instruction) {

        WorkflowPlan plan =
                planningService.generatePlan(instruction);

        historyService.saveWorkflow(plan);

        return plan;
    }

    public WorkflowExecutionResult executeSavedWorkflow(
            String workflowId) {

        WorkflowPlan plan =
                historyService.getWorkflow(workflowId);

        WorkflowExecutionResult result =
                executionService.executeWorkflow(plan);

        historyService.saveExecution(result);

        return result;
    }

    public WorkflowExecutionResult executeInstruction(
            String instruction) {

        WorkflowPlan plan =
                generateAndSavePlan(instruction);

        return executeSavedWorkflow(plan.workflowId());
    }
}
