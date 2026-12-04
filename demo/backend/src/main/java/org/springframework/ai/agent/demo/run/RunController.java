package org.springframework.ai.agent.demo.run;

import org.springframework.http.HttpStatus;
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