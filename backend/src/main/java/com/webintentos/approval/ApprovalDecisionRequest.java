package com.webintentos.approval;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ApprovalDecisionRequest(

        @NotNull
        ApprovalStatus decision,

        @NotBlank
        @Size(max = 2000)
        String comment

) {
}
