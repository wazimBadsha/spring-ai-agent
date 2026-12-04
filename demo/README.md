# Spring AI Agent — Enterprise Operations Demo

This is the applied enterprise demonstration of the Spring AI Agent framework in this repository. It is a real application boundary, not a replacement for the framework and not a UI-only mock.

## Demonstration objective

Demonstrate the framework in a realistic enterprise workflow: submit an operation request, use a tool-backed agent graph to prepare a plan, pause for an authorized human decision, checkpoint and resume the same run, and record the resulting demonstration outcome.

The Operational Command Center includes:
- Agent task submission and conversation context
- Execution status and a replayable in-process event timeline
- Typed human approval and rejection controls
- SessionFeature-backed conversation continuity within the running process
- Run history and completed agent output
- Runtime context for agent configuration and the read-only sample tool
- Responsive layout and a static-asset PWA shell

## Verified framework contracts

- Agent supports synchronous result, asynchronous run, and resume operations.
- AgentRun exposes mutually exclusive event, message, output and result views; its event stream is single-consumer and not replayable.
- RunIdentification separates sessionId from runId.
- RunEvent, AgentLifecycleEvent, NodeEvent, ToolEvent, model and conversation events expose execution progress at different levels.
- AgentNodes.interrupt emits a typed payload and resumes with the typed value supplied to Agent.resumeRun.
- CheckpointFeature snapshots successful graph steps and FileCheckpointStore persists checkpoint files for development use.
- A2A client/server modules provide remote-agent interoperability.

See [INTEGRATION_MATRIX.md](./INTEGRATION_MATRIX.md) for source-backed API mapping and constraints.

## Application boundaries

The demo is an independent Spring Boot build under backend and a React/TypeScript/Vite PWA under frontend. It is deliberately outside the root Maven reactor because framework modules must not acquire Spring Boot dependencies. Build/install the framework artifacts first, then build the demo backend against the exact fork snapshot version.

## Current implementation status

Implemented:
- Real ModelGraphAgent configured from the fork's graph and model APIs
- ToolCallLoop with a read-only sample service-status tool
- POST /api/runs and GET /api/runs/{runId}
- Bounded asynchronous consumption of AgentRun.events()
- Safe event projection with stable event IDs, per-run sequence and schema version
- SSE delivery and Last-Event-ID replay within the lifetime of the process
- Typed AgentNodes.interrupt approval payload and approval/rejection API
- CheckpointFeature with FileCheckpointStore and Agent.resumeRun using the original run identity
- Simulated local operation outcome after approval; no external system is changed
- React workspace with task submission, SSE timeline, output and approval controls
- PWA manifest and static-asset service worker; API and actuator data are excluded from caching
- CI workflow for root artifact installation, backend tests and frontend build

Not yet implemented or verified:
- Authentication, workspace isolation and RBAC
- Durable run/event/approval storage and restart-safe API resume
- Production-grade checkpoint storage and retention/cleanup
- Governed tool administration, skill catalog and external integration credentials
- Knowledge ingestion, access-filtered retrieval and citation provenance
- A2A workflow, OpenTelemetry export and production metrics
- End-to-end build/test execution, accessibility audit and production deployment

## Security and correctness contracts

1. Backend authorization must govern identity, workspace membership, tool policy, approval policy and run ownership.
2. Provider credentials and tool secrets remain server-side.
3. The framework event stream is consumed once; the application owns replay and reconnection.
4. Browser event envelopes contain only a schema version, event ID, run ID, per-run sequence, timestamp, type, safe path and summary.
5. Current event replay and approval metadata are in-process only; durable application storage is required before multi-instance or restart-safe deployment.
6. Raw model and tool event payloads may contain sensitive data and are not forwarded.
7. Approval decisions are bound to the pending approval ID and original run; repeated identical submissions are idempotent within the process, while conflicting decisions are rejected.
8. Checkpoint resume can re-execute an interrupted node/tool round; side-effecting tools need idempotency keys and policy checks.
9. The sample service registry is fixture data, not live production health telemetry.
10. The post-approval operation ledger is a simulation and does not call external systems.
11. The service worker caches only static application assets and deliberately excludes API and actuator routes.

## Delivery gates

- [x] Independent application build boundary
- [x] Real model-backed graph agent and read-only tool integration
- [x] Typed human approval and checkpoint-resume code path
- [x] In-process SSE replay/reconnect contract
- [ ] Build and automated test verification
- [ ] Authentication and workspace authorization
- [ ] Durable run/event/approval storage and restart-safe resume
- [ ] Governed external tools, side-effect controls and secret redaction
- [ ] Knowledge retrieval and source-level citations
- [ ] A2A client/server workflow
- [ ] Observability export, accessibility audit and production deployment

A checked item indicates implementation exists; it does not imply production readiness unless the relevant tests and deployment gates also pass.
