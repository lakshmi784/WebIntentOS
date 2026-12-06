package com.webintentos.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.webintentos.dto.IntentRequest;
import com.webintentos.dto.IntentResponse;
import com.webintentos.service.IntentService;

@RestController
@RequestMapping("/api/intents")
public class IntentController {

    private final IntentService intentService;

    public IntentController(IntentService intentService) {
        this.intentService = intentService;
    }

    @PostMapping("/interpret")
    public IntentResponse interpretIntent(
            @RequestBody IntentRequest request) {

        return intentService.interpretIntent(
                request.getInstruction()
        );
    }
}
