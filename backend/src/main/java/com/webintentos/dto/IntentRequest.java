package com.webintentos.dto;

public class IntentRequest {

    private String instruction;

    public IntentRequest() {
    }

    public IntentRequest(String instruction) {
        this.instruction = instruction;
    }

    public String getInstruction() {
        return instruction;
    }

    public void setInstruction(String instruction) {
        this.instruction = instruction;
    }
}