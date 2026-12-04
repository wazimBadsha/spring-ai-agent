package org.springframework.ai.agent.demo.run;

import java.time.Instant;
import java.util.List;

public record RunSnapshot(
        String sessionId,
        String runId,
        String status,
        Instant startedAt,
        Instant updatedAt,
        List<RunEventView> events,
        String input,
        String output,
        String failureCode) {
}