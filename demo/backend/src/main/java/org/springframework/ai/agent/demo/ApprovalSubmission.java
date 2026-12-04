package org.springframework.ai.agent.demo;

import jakarta.validation.constraints.NotBlank;

public record ApprovalSubmission(
        @NotBlank String approvalId,
        boolean approved,
        String comment) {
}