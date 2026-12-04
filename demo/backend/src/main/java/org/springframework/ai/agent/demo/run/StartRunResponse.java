package org.springframework.ai.agent.demo.run;

public record StartRunResponse(String sessionId, String runId, String status, String input) {
}