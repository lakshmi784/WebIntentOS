package com.webintentos.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webintentos.dto.IntentRequest;
import com.webintentos.policy.PolicyResult;
import com.webintentos.service.PolicyValidationService;

@RestController
@RequestMapping("/api/policies")
public class PolicyController {

    private final PolicyValidationService policyValidationService;

    public PolicyController(
            PolicyValidationService policyValidationService) {

        this.policyValidationService = policyValidationService;
    }

    @PostMapping("/evaluate")
    public PolicyResult evaluatePolicy(
            @RequestBody IntentRequest request) {

        return policyValidationService.evaluateInstruction(
                request.getInstruction()
        );
    }
}
