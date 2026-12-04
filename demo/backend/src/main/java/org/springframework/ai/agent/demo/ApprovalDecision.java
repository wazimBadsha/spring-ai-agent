package org.springframework.ai.agent.demo;

public record ApprovalDecision(
        String approvalId,
        boolean approved,
        String comment,
        String operationPlan) {
}