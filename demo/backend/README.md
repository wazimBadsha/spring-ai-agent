# Enterprise operations demo backend

This is an independent Spring Boot application. It intentionally does not join the framework's root Maven reactor, which keeps the framework's dependency boundary intact.

## Current vertical slice

- Creates a real Spring AI Agent using ChatClientAgent and the configured Spring AI ChatClient.
- Accepts a run through POST /api/runs.
- Consumes the AgentRun event stream on a managed consumer thread.
- Projects safe event metadata into an application-owned event journal.
- Exposes GET /api/runs/{runId} for the run snapshot and event timeline.
- Does not serialize raw model/tool payloads into the browser projection.

The event journal and run registry are process-local scaffolding for this first vertical slice. They are not production persistence, multi-instance safe, or suitable for a production deployment.

## Local build

Use Java 17 or newer and Maven. First build and install the fork artifacts from the repository root:

    ./mvnw -DskipTests install

Then start the backend:

    cd demo/backend
    export OPENAI_API_KEY=...
    mvn spring-boot:run

The frontend is a separate Vite application under demo/frontend. Start it with npm install and npm run dev; Vite proxies API calls to localhost:8080.

## Next integration gates

Authentication and workspace authorization, persistent run/event storage, replayable SSE, typed approval persistence and resume, checkpoint/session stores, tool policy, knowledge retrieval and A2A configuration remain future implementation work. Do not expose this development endpoint publicly until authentication and authorization are in place.
