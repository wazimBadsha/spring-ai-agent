package org.springframework.ai.agent.demo;

public record DemoOutcome(String status, String message, String operationId) {

    @Override
    public String toString() {
        return this.status + ": " + this.message + " (operation " + this.operationId + ")";
    }
}