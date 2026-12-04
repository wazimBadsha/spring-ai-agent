package org.springframework.ai.agent.demo.run;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Component;

/**
 * Process-local event journal for the first execution vertical slice.
 * Replace with a transactional persistent store before multi-instance deployment.
 */
@Component
public class RunEventJournal {

    private final CopyOnWriteArrayList<RunEventView> events = new CopyOnWriteArrayList<>();
    private final ConcurrentHashMap<String, AtomicLong> sequences = new ConcurrentHashMap<>();

    public RunEventView append(String sessionId, String runId, String type, String path, String summary) {
        long sequence = this.sequences.computeIfAbsent(runId, ignored -> new AtomicLong()).incrementAndGet();
        RunEventView event = new RunEventView(
                1,
                UUID.randomUUID().toString(),
                sessionId,
                runId,
                sequence,
                Instant.now(),
                type,
                path == null ? "" : path,
                summary);
        this.events.add(event);
        return event;
    }

    public List<RunEventView> findByRunId(String runId) {
        return findByRunIdAfter(runId, 0);
    }

    public List<RunEventView> findByRunIdAfter(String runId, long sequence) {
        return this.events.stream()
                .filter(event -> event.runId().equals(runId) && event.sequence() > sequence)
                .toList();
    }
}