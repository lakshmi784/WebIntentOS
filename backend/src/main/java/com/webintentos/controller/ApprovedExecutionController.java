package com.webintentos.controller;

import com.webintentos.service.ApprovedExecutionService;

import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

@RestController
@RequestMapping("/api/approvals")
public class ApprovedExecutionController {

    private final ApprovedExecutionService executionService;

    public ApprovedExecutionController(
            ApprovedExecutionService executionService
    ) {
        this.executionService = executionService;
    }

    @PostMapping("/{approvalId}/execute")
    public Map<String, Object> executeApprovedWorkflow(
            @PathVariable("approvalId") Long approvalId
    ) {
        return executionService.execute(approvalId);
    }
}
