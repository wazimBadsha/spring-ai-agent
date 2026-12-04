package org.springframework.ai.agent.demo.run;

import jakarta.validation.constraints.NotBlank;

public record StartRunRequest(@NotBlank String message, String sessionId) {
}