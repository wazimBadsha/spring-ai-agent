# Enterprise operations demo backend

This is an independent Spring Boot application. It intentionally does not join the framework's root Maven reactor, preserving the framework's dependency boundary.

## Implemented execution workflow

- Builds a real ModelGraphAgent from the fork's graph APIs and configured Spring AI ChatModel.
- Uses ToolCallLoop and a read-only sample service-status tool.
- Enables SessionFeature with an in-memory SessionService so repeated runs in one session share conversation history.
- Accepts a run through POST /api/runs and returns session ID, run ID and submitted input.
- Consumes the framework's single AgentRun.events() stream on a bounded worker pool.
- Projects safe lifecycle metadata, completed output and a typed approval request into an application-owned run journal.
- Uses AgentNodes.interrupt with ApprovalDecision as the typed resume value.
- Enables CheckpointFeature with FileCheckpointStore so completed graph steps can be restored for resume.
- Resumes with Agent.resumeRun using the original RunIdentification.
- Records an approved or rejected outcome in a local demonstration ledger only; no external system is modified.
- Exposes GET /api/runs/{runId}, POST /api/runs/{runId}/approval and GET /api/runs/{runId}/events.
- SSE uses per-run event sequence IDs, schema-versioned safe event envelopes and Last-Event-ID replay while the process remains alive.
- Applies a configurable concurrency limit and returns HTTP 503 when the execution queue is full.
- Never forwards raw model/tool event payloads to the browser.

## Explicit limitations

The session repository, run registry, pending approval projection, operation ledger and event journal are process-local. They are lost on restart and are not shared across application instances. File checkpoints survive a process restart, but the application does not yet persist the pending approval record or run-to-session projection needed to safely resume through the API after restart. Authentication, workspace authorization, durable run/event/approval storage, skills, knowledge retrieval, A2A configuration and OpenTelemetry export are not yet implemented. Do not expose this development endpoint publicly.

## Local build

Use Java 17 or newer and Maven. First build and install the fork artifacts from the repository root:

    ./mvnw -DskipTests install

Then start the backend:

    cd demo/backend
    export OPENAI_API_KEY=...
    mvn spring-boot:run

The frontend is a separate Vite application under demo/frontend. Start it with npm install and npm run dev; Vite proxies API calls to localhost:8080.
