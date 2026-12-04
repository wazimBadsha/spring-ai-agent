# Enterprise operations demo backend

This is an independent Spring Boot application. It intentionally does not join the framework's root Maven reactor, preserving the framework's dependency boundary.

## Implemented execution vertical slice

- Creates a real Spring AI Agent using ChatClientAgent and the configured Spring AI ChatClient.
- Accepts a run through POST /api/runs and returns its session ID, run ID and submitted input.
- Consumes the framework's single AgentRun.events() stream on a bounded worker pool.
- Projects safe lifecycle metadata and the completed text output into an application-owned run journal.
- Exposes GET /api/runs/{runId} for the authoritative in-process run snapshot.
- Exposes GET /api/runs/{runId}/events as SSE, with per-run event sequence IDs and Last-Event-ID replay while the process remains alive.
- Applies a configurable execution concurrency limit and rejects excess submissions with HTTP 503.
- Does not serialize raw model or tool payloads into the browser projection.

## Explicit limitations

The run registry and event journal are in-memory only. They are lost on restart, are not shared across instances, and are not production persistence. SSE replay is therefore limited to the lifetime of one backend process. Authentication, workspace authorization, typed approval persistence/resume, session/checkpoint stores, tool policy, knowledge retrieval, A2A configuration and OpenTelemetry export are not yet implemented. Do not expose this development endpoint publicly until authentication and authorization are in place.

## Local build

Use Java 17 or newer and Maven. First build and install the fork artifacts from the repository root:

    ./mvnw -DskipTests install

Then start the backend:

    cd demo/backend
    export OPENAI_API_KEY=...
    mvn spring-boot:run

The frontend is a separate Vite application under demo/frontend. Start it with npm install and npm run dev; Vite proxies API calls to localhost:8080.
