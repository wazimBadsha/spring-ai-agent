package org.springframework.ai.agent.demo.run;

import java.time.Instant;
import java.util.List;

import org.springframework.ai.agent.demo.ApprovalRequest;

public record RunSnapshot(
        String sessionId,
        String runId,
        String status,
        Instant startedAt,
        Instant updatedAt,
        List<RunEventView> events,
        String input,
        String output,
        ApprovalRequest approvalRequest,
        String failureCode) {
}