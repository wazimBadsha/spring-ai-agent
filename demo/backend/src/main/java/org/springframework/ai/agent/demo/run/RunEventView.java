package org.springframework.ai.agent.demo.run;

import java.time.Instant;

public record RunEventView(
        int schemaVersion,
        String eventId,
        String sessionId,
        String runId,
        long sequence,
        Instant occurredAt,
        String type,
        String path,
        String summary) {
}