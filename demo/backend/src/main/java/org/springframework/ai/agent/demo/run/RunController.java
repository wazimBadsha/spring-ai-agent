package org.springframework.ai.agent.demo.run;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.ai.agent.demo.ApprovalSubmission;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/runs")
public class RunController {

    private final RunExecutionService runs;

    public RunController(RunExecutionService runs) {
        this.runs = runs;
    }

    @PostMapping
    public StartRunResponse start(@Valid @RequestBody StartRunRequest request) {
        try {
            return this.runs.start(request);
        }
        catch (RunCapacityExceededException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Agent execution capacity is currently full");
        }
    }

    @PostMapping("/{runId}/approval")
    public StartRunResponse approve(
            @PathVariable String runId,
            @Valid @RequestBody ApprovalSubmission submission) {
        try {
            return this.runs.approve(runId, submission);
        }
        catch (RunNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Run not found");
        }
        catch (ApprovalConflictException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, exception.getMessage());
        }
        catch (RunCapacityExceededException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Agent execution capacity is currently full");
        }
    }

    @GetMapping(value = "/{runId}/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter events(
            @PathVariable String runId,
            @RequestHeader(name = "Last-Event-ID", required = false) String lastEventId,
            @RequestParam(name = "afterSequence", defaultValue = "0") long afterSequence) {
        if (lastEventId != null && !lastEventId.isBlank()) {
            try {
                afterSequence = Long.parseLong(lastEventId);
            }
            catch (NumberFormatException exception) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid event cursor");
            }
        }
        try {
            return this.runs.stream(runId, afterSequence);
        }
        catch (RunNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Run not found");
        }
    }

    @GetMapping("/{runId}")
    public RunSnapshot get(@PathVariable String runId) {
        try {
            return this.runs.get(runId);
        }
        catch (RunNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Run not found");
        }
    }
}