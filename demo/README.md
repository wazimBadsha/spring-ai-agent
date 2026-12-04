# Spring AI Agent — Enterprise Operations Demo

This is the applied enterprise demonstration of the Spring AI Agent framework in this repository. It is a real application boundary, not a replacement for the framework and not a UI-only mock.

## Demonstration objective

Demonstrate the framework operating in an enterprise workflow: a user submits work, an agent executes it, emits typed lifecycle events, and returns an output with an inspectable run history. The full target extends this path with graph workflows, policy-controlled tools, human approvals, persisted checkpoints, sessions, knowledge retrieval, A2A and observability.

The Operational Command Center includes:
- Agent task submission and conversation context
- Execution status and an event timeline
- Runtime context for agent configuration, integrations and knowledge
- Run history and completed agent output
- Responsive layout and a static-asset PWA shell

## Verified framework contracts

- Agent supports synchronous result, asynchronous run, and resume operations.
- AgentRun exposes mutually exclusive event, message, output and result views; its event stream is single-consumer and not replayable.
- RunIdentification separates sessionId from runId.
- RunEvent, AgentLifecycleEvent, NodeEvent, ToolEvent, model and conversation events expose execution progress at different levels.
- Agent builders support listeners, hooks and interceptors with different execution semantics.
- CheckpointFeature and SessionFeature provide framework-level persistence integration points.
- Human interaction interrupts a run with a typed payload and can be resumed with the same run identification.
- A2A client/server modules provide remote-agent interoperability.

See [INTEGRATION_MATRIX.md](./INTEGRATION_MATRIX.md) for source-backed API mapping and constraints.

## Application boundaries

The demo is an independent Spring Boot build under backend and a React/TypeScript/Vite PWA under frontend. It is deliberately outside the root Maven reactor because framework modules must not acquire Spring Boot dependencies. Build/install the framework artifacts first, then build the demo backend against the exact fork snapshot version.

## Current implementation status

Implemented in the current branch:
- A real ChatClientAgent configured from the Spring AI ChatClient
- POST /api/runs and GET /api/runs/{runId}
- Bounded asynchronous run consumption using AgentRun.events()
- Safe event projection with stable event IDs, per-run sequence and schema version
- SSE delivery and Last-Event-ID replay within the lifetime of the process
- Completed text output and submitted input in the run snapshot
- React operational workspace with run submission, SSE timeline, output, responsive context/execution panels
- PWA manifest and static-asset service worker; API and actuator data are excluded from caching

Not yet implemented or verified:
- Authentication, workspace isolation and RBAC
- Durable run/event/approval storage and cross-restart replay
- Typed approval payload handling and authorized resume
- Durable SessionFeature and CheckpointFeature configuration
- Governed tools, skill catalog and side-effect idempotency
- Knowledge ingestion, access-filtered retrieval and citation provenance
- A2A workflow, trace export and production metrics
- Production deployment and end-to-end verification

## Security and correctness contracts

1. Backend authorization must govern identity, workspace membership, tool policy, approval policy and run ownership.
2. Provider credentials and tool secrets remain server-side.
3. The framework event stream is consumed once; the application owns replay and reconnection.
4. Browser event envelopes contain only a schema version, event ID, run ID, per-run sequence, timestamp, type, safe path and summary.
5. Current replay is in-process only; durable event storage is required before multi-instance or restart-safe deployment.
6. Raw model and tool event payloads may contain sensitive data and are not forwarded.
7. Approval decisions must bind to the exact interrupted run and typed payload, be authorized and idempotent.
8. Checkpoint resume can re-execute an interrupted node/tool round; side-effecting tools need idempotency keys and policy checks.
9. Knowledge citations must resolve to actual stored documents and page/section metadata.
10. The service worker caches only the static application shell/assets and deliberately excludes API and actuator routes.

## Delivery gates

- [x] Independent application build boundary
- [x] Real agent run and typed lifecycle event projection
- [x] In-process SSE replay/reconnect contract
- [ ] Build and automated test verification
- [ ] Authentication and workspace authorization
- [ ] Durable run/event storage and restart-safe replay
- [ ] Human approval, idempotency and resume
- [ ] Session and checkpoint persistence across restart
- [ ] Tool permissions, side-effect controls and secret redaction
- [ ] Knowledge retrieval and source-level citations
- [ ] A2A client/server workflow
- [ ] Observability export, accessibility audit and production deployment

A checked item indicates implementation exists; it does not imply production readiness unless the relevant tests and deployment gates also pass.
