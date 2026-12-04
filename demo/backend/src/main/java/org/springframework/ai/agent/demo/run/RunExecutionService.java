package org.springframework.ai.agent.demo.run;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import io.spring.streamsource.Source;
import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.AgentEvent;
import org.springframework.ai.agent.AgentRun;
import org.springframework.ai.agent.RunEvent;
import org.springframework.ai.agent.RunIdentification;
import org.springframework.ai.agent.tools.ToolEvent;
import org.springframework.ai.agent.demo.ApprovalDecision;
import org.springframework.ai.agent.demo.ApprovalRequest;
import org.springframework.ai.agent.demo.ApprovalSubmission;
import org.springframework.ai.agent.demo.DemoOutcome;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Bridges the framework's single-consumer AgentRun stream into a safe application
 * journal. Raw model and tool payloads are never forwarded to the browser.
 *
 * <p>The run registry, approval metadata and event journal are process-local.
 * Checkpoints survive process restart, but this application projection does not yet.
 */
@Service
public class RunExecutionService implements AutoCloseable {

    private static final int MAX_OUTPUT_LENGTH = 20_000;

    private final Agent<String, DemoOutcome> agent;
    private final RunEventJournal journal;
    private final ExecutorService consumers;
    private final ScheduledExecutorService eventStreams = java.util.concurrent.Executors.newScheduledThreadPool(2);
    private final Map<String, MutableRun> runs = new ConcurrentHashMap<>();

    public RunExecutionService(
            Agent<String, DemoOutcome> agent,
            RunEventJournal journal,
            @Value("${demo.execution.max-concurrent-runs:8}") int maxConcurrentRuns) {
        this.agent = agent;
        this.journal = journal;
        int concurrency = Math.max(1, maxConcurrentRuns);
        this.consumers = new ThreadPoolExecutor(
                concurrency,
                concurrency,
                0L,
                TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(concurrency * 8),
                new ThreadPoolExecutor.AbortPolicy());
    }

    public StartRunResponse start(StartRunRequest request) {
        String input = request.message().trim();
        String sessionId = StringUtils.hasText(request.sessionId())
                ? request.sessionId().trim()
                : RunIdentification.random().sessionId();
        RunIdentification identification = RunIdentification.forSession(sessionId);
        MutableRun state = new MutableRun(sessionId, identification, input, Instant.now());
        this.runs.put(identification.runId(), state);
        append(state, "run.accepted", "", "Agent run accepted");
        try {
            this.consumers.execute(() -> consume(state, null));
        }
        catch (RejectedExecutionException exception) {
            this.runs.remove(identification.runId(), state);
            throw new RunCapacityExceededException();
        }
        return new StartRunResponse(sessionId, identification.runId(), state.status, input);
    }

    public StartRunResponse approve(String runId, ApprovalSubmission submission) {
        MutableRun state = this.runs.get(runId);
        if (state == null) {
            throw new RunNotFoundException(runId);
        }
        synchronized (state) {
            if (state.approvalDecision != null) {
                if (sameDecision(state.approvalDecision, submission)) {
                    return new StartRunResponse(state.sessionId, state.runId, state.status, state.input);
                }
                throw new ApprovalConflictException("A different decision has already been submitted");
            }
            if (!"INTERRUPTED".equals(state.status) || state.approvalRequest == null) {
                throw new ApprovalConflictException("This run is not waiting for an approval");
            }
            if (!state.approvalRequest.approvalId().equals(submission.approvalId())) {
                throw new ApprovalConflictException("Approval ID does not match the pending request");
            }
            ApprovalDecision decision = new ApprovalDecision(
                    submission.approvalId(),
                    submission.approved(),
                    submission.comment(),
                    state.approvalRequest.description());
            state.approvalDecision = decision;
            state.status = "RUNNING";
            state.updatedAt = Instant.now();
            append(state, "approval.submitted", "approval", "Human approval decision received");
            try {
                this.consumers.execute(() -> consume(state, decision));
            }
            catch (RejectedExecutionException exception) {
                state.approvalDecision = null;
                state.status = "INTERRUPTED";
                state.updatedAt = Instant.now();
                append(state, "approval.deferred", "approval", "Execution capacity is full; approval remains pending");
                throw new RunCapacityExceededException();
            }
            return new StartRunResponse(state.sessionId, state.runId, state.status, state.input);
        }
    }

    public RunSnapshot get(String runId) {
        MutableRun state = this.runs.get(runId);
        if (state == null) {
            throw new RunNotFoundException(runId);
        }
        return snapshot(state);
    }

    public SseEmitter stream(String runId, long afterSequence) {
        MutableRun state = this.runs.get(runId);
        if (state == null) {
            throw new RunNotFoundException(runId);
        }
        SseEmitter emitter = new SseEmitter(0L);
        AtomicLong cursor = new AtomicLong(Math.max(0, afterSequence));
        AtomicReference<ScheduledFuture<?>> taskRef = new AtomicReference<>();
        Runnable cleanup = () -> {
            ScheduledFuture<?> task = taskRef.get();
            if (task != null) {
                task.cancel(false);
            }
        };
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(ignored -> cleanup.run());
        ScheduledFuture<?> task = this.eventStreams.scheduleWithFixedDelay(() -> {
            try {
                List<RunEventView> pending = this.journal.findByRunIdAfter(runId, cursor.get());
                for (RunEventView event : pending) {
                    emitter.send(SseEmitter.event()
                            .id(Long.toString(event.sequence()))
                            .data(event));
                    cursor.set(event.sequence());
                }
                if (isTerminal(state.status) && this.journal.findByRunIdAfter(runId, cursor.get()).isEmpty()) {
                    emitter.complete();
                    cleanup.run();
                }
            }
            catch (Exception exception) {
                emitter.completeWithError(exception);
                cleanup.run();
            }
        }, 50, 250, TimeUnit.MILLISECONDS);
        taskRef.set(task);
        return emitter;
    }

    private boolean sameDecision(ApprovalDecision existing, ApprovalSubmission submitted) {
        return existing.approvalId().equals(submitted.approvalId())
                && existing.approved() == submitted.approved()
                && java.util.Objects.equals(existing.comment(), submitted.comment());
    }

    private boolean isTerminal(String status) {
        return "COMPLETED".equals(status) || "FAILED".equals(status) || "INTERRUPTED".equals(status);
    }

    private void consume(MutableRun state, ApprovalDecision decision) {
        state.status = "RUNNING";
        state.updatedAt = Instant.now();
        append(state, decision == null ? "run.started" : "run.resumed", "",
                decision == null ? "Agent execution started" : "Agent execution resumed");
        try (AgentRun<DemoOutcome> run = decision == null
                ? this.agent.run(state.input, state.identification)
                : this.agent.resumeRun(state.identification, decision)) {
            Source<AgentEvent> events = run.events();
            while (events.receiveNext()) {
                project(events.next(), state);
            }
            if ("RUNNING".equals(state.status)) {
                state.status = "COMPLETED";
                append(state, "run.stream.completed", "", "Agent event stream completed");
            }
        }
        catch (Exception exception) {
            state.status = "FAILED";
            state.failureCode = exception.getClass().getSimpleName();
            append(state, "run.failed", "", "Agent execution failed");
        }
        finally {
            state.updatedAt = Instant.now();
        }
    }

    private void project(AgentEvent event, MutableRun state) {
        String type = event.getClass().getSimpleName();
        String summary = "Agent execution event";
        if (event instanceof RunEvent.RunStartedEvent) {
            summary = "Agent run started";
        }
        else if (event instanceof RunEvent.RunCompletedEvent completed) {
            summary = "Agent run completed";
            Object output = completed.output();
            if (output != null) {
                String text = String.valueOf(output);
                state.output = text.length() > MAX_OUTPUT_LENGTH
                        ? text.substring(0, MAX_OUTPUT_LENGTH) + "\n[Output truncated]"
                        : text;
            }
        }
        else if (event instanceof ToolEvent.ToolCallStartedEvent started) {
            summary = "Tool started: " + safeToolName(started.name());
        }
        else if (event instanceof ToolEvent.ToolCallCompletedEvent completed) {
            summary = "Tool completed: " + safeToolName(completed.name());
        }
        else if (event instanceof ToolEvent.ToolCallFailedEvent failed) {
            summary = "Tool failed: " + safeToolName(failed.name());
        }
        else if (event instanceof RunEvent.RunInterruptedEvent interrupted) {
            summary = "Agent requires human interaction";
            if (interrupted.payload() instanceof ApprovalRequest request) {
                state.approvalRequest = request;
            }
        }
        else if (event instanceof RunEvent.RunFailedEvent failed) {
            summary = "Agent run failed";
            state.failureCode = failed.error().getClass().getSimpleName();
        }
        if (event instanceof RunEvent.RunInterruptedEvent) {
            state.status = "INTERRUPTED";
        }
        else if (event instanceof RunEvent.RunCompletedEvent) {
            state.status = "COMPLETED";
        }
        else if (event instanceof RunEvent.RunFailedEvent) {
            state.status = "FAILED";
        }
        state.updatedAt = Instant.now();
        append(state, type, event.path(), summary);
    }

    private String safeToolName(String name) {
        if (name == null) {
            return "unknown";
        }
        String sanitized = name.replaceAll("[^A-Za-z0-9_.-]", "");
        return sanitized.substring(0, Math.min(sanitized.length(), 80));
    }

    private void append(MutableRun state, String type, String path, String summary) {
        this.journal.append(state.sessionId, state.runId, type, path, summary);
    }

    private RunSnapshot snapshot(MutableRun state) {
        List<RunEventView> events = this.journal.findByRunId(state.runId);
        return new RunSnapshot(state.sessionId, state.runId, state.status,
                state.startedAt, state.updatedAt, events, state.input, state.output,
                state.approvalRequest, state.failureCode);
    }

    @Override
    public void close() {
        this.consumers.shutdownNow();
        this.eventStreams.shutdownNow();
    }

    private static final class MutableRun {
        private final String sessionId;
        private final RunIdentification identification;
        private final String runId;
        private final String input;
        private final Instant startedAt;
        private volatile Instant updatedAt;
        private volatile String status = "ACCEPTED";
        private volatile String output;
        private volatile ApprovalRequest approvalRequest;
        private volatile ApprovalDecision approvalDecision;
        private volatile String failureCode;

        private MutableRun(String sessionId, RunIdentification identification, String input, Instant startedAt) {
            this.sessionId = sessionId;
            this.identification = identification;
            this.runId = identification.runId();
            this.input = input;
            this.startedAt = startedAt;
            this.updatedAt = startedAt;
        }
    }
}