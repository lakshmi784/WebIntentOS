package com.webintentos.controller;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.webintentos.dto.IntentRequest;
import com.webintentos.execution.WorkflowExecutionResult;
import com.webintentos.service.WorkflowOrchestrationService;

@RestController
@RequestMapping("/api/workflows")
public class WorkflowExecutionController {

    private final WorkflowOrchestrationService orchestrationService;

    public WorkflowExecutionController(
            WorkflowOrchestrationService orchestrationService) {

        this.orchestrationService = orchestrationService;
    }

    @PostMapping("/execute")
    public WorkflowExecutionResult executeWorkflow(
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

        return orchestrationService.executeInstruction(
                instruction.trim()
        );
    }

    @PostMapping("/{workflowId}/execute")
    public WorkflowExecutionResult executeSavedWorkflow(
            @PathVariable("workflowId") String workflowId) {

        return orchestrationService.executeSavedWorkflow(
                workflowId
        );
    }
}
