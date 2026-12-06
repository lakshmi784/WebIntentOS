package com.webintentos.controller;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.webintentos.dto.IntentRequest;
import com.webintentos.service.WorkflowOrchestrationService;
import com.webintentos.service.WorkflowHistoryService;
import com.webintentos.workflow.WorkflowPlan;

@RestController
@RequestMapping("/api/workflows")
public class WorkflowController {

    private final WorkflowOrchestrationService orchestrationService;
    private final WorkflowHistoryService historyService;

    public WorkflowController(
            WorkflowOrchestrationService orchestrationService,
            WorkflowHistoryService historyService) {

        this.orchestrationService = orchestrationService;
        this.historyService = historyService;
    }

    @PostMapping("/plan")
    public WorkflowPlan generatePlan(
            @RequestBody IntentRequest request) {

        String instruction = request.getInstruction();

        if (instruction == null
                || instruction.isBlank()
                || instruction.length() > 2000) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Instruction must contain 1 to 2000 characters"
            );
        }

        return orchestrationService.generateAndSavePlan(
                instruction.trim()
        );
    }

    @GetMapping("/{workflowId}")
    public WorkflowPlan getWorkflow(
            @PathVariable("workflowId") String workflowId) {

        return historyService.getWorkflow(workflowId);
    }
}
