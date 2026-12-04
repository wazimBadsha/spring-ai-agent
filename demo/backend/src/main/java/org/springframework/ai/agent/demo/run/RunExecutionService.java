package org.springframework.ai.agent.demo.run;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import io.spring.streamsource.Source;
import org.springframework.ai.agent.Agent;
import org.springframework.ai.agent.AgentEvent;
import org.springframework.ai.agent.AgentRun;
import org.springframework.ai.agent.RunEvent;
import org.springframework.ai.agent.RunIdentification;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Bridges the framework's single-consumer AgentRun event stream into a safe,
 * application-owned event journal. Raw model and tool payloads are deliberately
 * not serialized or sent to browsers.
 */
@Service
public class RunExecutionService implements AutoCloseable {

    private final Agent<String, String> agent;
    private final RunEventJournal journal;
    private final ExecutorService consumers = Executors.newCachedThreadPool();
    private final Map<String, MutableRun> runs = new ConcurrentHashMap<>();

    public RunExecutionService(Agent<String, String> agent, RunEventJournal journal) {
        this.agent = agent;
        this.journal = journal;
    }

    public StartRunResponse start(StartRunRequest request) {
        String sessionId = StringUtils.hasText(request.sessionId())
                ? request.sessionId().trim()
                : RunIdentification.random().sessionId();
        RunIdentification identification = RunIdentification.forSession(sessionId);
        MutableRun state = new MutableRun(sessionId, identification.runId(), Instant.now());
        this.runs.put(identification.runId(), state);
        append(state, "run.accepted", "", "Agent run accepted");
        this.consumers.submit(() -> consume(request.message().trim(), identification, state));
        return new StartRunResponse(sessionId, identification.runId(), state.status);
    }

    public RunSnapshot get(String runId) {
        MutableRun state = this.runs.get(runId);
        if (state == null) {
            throw new RunNotFoundException(runId);
        }
        return snapshot(state);
    }

    private void consume(String input, RunIdentification identification, MutableRun state) {
        state.status = "RUNNING";
        state.updatedAt = Instant.now();
        append(state, "run.started", "", "Agent execution started");
        try (AgentRun<String> run = this.agent.run(input, identification)) {
            Source<AgentEvent> events = run.events();
            while (events.receiveNext()) {
                AgentEvent event = events.next();
                project(event, state);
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
        else if (event instanceof RunEvent.RunCompletedEvent) {
            summary = "Agent run completed";
        }
        else if (event instanceof RunEvent.RunInterruptedEvent) {
            summary = "Agent requires human interaction";
        }
        else if (event instanceof RunEvent.RunFailedEvent) {
            summary = "Agent run failed";
        }
        if (event instanceof RunEvent.RunCompletedEvent completed) {
            Object output = completed.output();
            state.output = output == null ? null : String.valueOf(output);
        }
        append(state, type, event.path(), summary);
        if (event instanceof RunEvent.RunInterruptedEvent) {
            state.status = "INTERRUPTED";
        }
        else if (event instanceof RunEvent.RunCompletedEvent) {
            state.status = "COMPLETED";
        }
        else if (event instanceof RunEvent.RunFailedEvent failed) {
            state.status = "FAILED";
            state.failureCode = failed.error().getClass().getSimpleName();
        }
        state.updatedAt = Instant.now();
    }

    private void append(MutableRun state, String type, String path, String summary) {
        this.journal.append(state.sessionId, state.runId, type, path, summary);
    }

    private RunSnapshot snapshot(MutableRun state) {
        List<RunEventView> events = this.journal.findByRunId(state.runId);
        return new RunSnapshot(state.sessionId, state.runId, state.status,
                state.startedAt, state.updatedAt, events, state.output, state.failureCode);
    }

    @Override
    public void close() {
        this.consumers.shutdownNow();
    }

    private static final class MutableRun {
        private final String sessionId;
        private final String runId;
        private final Instant startedAt;
        private volatile Instant updatedAt;
        private volatile String status = "ACCEPTED";
        private volatile String output;
        private volatile String failureCode;

        private MutableRun(String sessionId, String runId, Instant startedAt) {
            this.sessionId = sessionId;
            this.runId = runId;
            this.startedAt = startedAt;
            this.updatedAt = startedAt;
        }
    }
}