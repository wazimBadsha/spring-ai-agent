# Spring AI Agent — Enterprise Operations Demo

This directory contains the applied enterprise demonstration of the Spring AI Agent framework in this repository.
It is an application built on the framework, not a replacement for the framework and not a UI-only mock.

## Demonstration objective

Show the framework operating as part of a realistic enterprise workflow: a user submits work, an agent plans and executes graph steps, invokes policy-controlled tools, pauses for a human decision when required, resumes from persisted state, and returns an evidence-backed result with an auditable execution history.

The interface is an Operational Command Center with:
- Agent conversation and task submission
- A live, ordered execution timeline
- Context for the active agent, skills, tools, knowledge and evidence
- Explicit approval and rejection controls
- Session and run history, outputs and artifacts
- Operational health and trace details backed by real telemetry

## Framework facts verified in this fork

The integration is designed around APIs that exist in this repository, not hypothetical abstractions:

- `Agent<I, O>` supports synchronous `result`, asynchronous `run`, and `resumeRun` / `resumeResult` operations.
- `AgentRun` exposes one consumable view at a time: events, messages, output or result. These views are mutually exclusive, and the event stream is not replayed.
- `RunIdentification` separates the conversation `sessionId` from the individual `runId`; `forSession` creates a new run in an existing session.
- `RunEvent`, `AgentLifecycleEvent`, `NodeEvent`, `ToolEvent`, model events and conversation events expose execution progress at different levels.
- Agent builders support typed listeners, hooks and interceptors. Listener delivery is asynchronous; interceptors and hooks execute inline.
- `CheckpointFeature` stores resumable state through `CheckpointStore`. The repository includes in-memory and file-backed stores.
- `SessionFeature` persists the main conversation through Spring AI's `SessionService`.
- Human interaction interrupts a run with a typed payload. An asynchronous run emits `RunInterruptedEvent`; the run can be resumed with the same run identification and the supplied answer.
- The A2A client and server modules provide remote-agent interoperability.

See [INTEGRATION_MATRIX.md](./INTEGRATION_MATRIX.md) for the source-backed integration map and important constraints.

## Application architecture

Keep application code outside the framework modules. The demo is a separate application build so the framework's root build rule—which deliberately prevents Spring Boot dependencies from entering framework modules—remains intact.

Proposed application boundaries:
- `backend`: Spring Boot API, identity integration, authorization, run orchestration and event delivery
- `frontend`: React, TypeScript, Vite and installable PWA
- `backend/persistence`: workspaces, run projections, approval decisions, audit records and event sequence
- `backend/runtime`: Spring AI Agent adapters and configured agent definitions
- `backend/knowledge`: document ingestion, access-filtered retrieval and citation provenance

The root framework reactor is built and installed first; the independent demo application then resolves the exact fork artifacts at the repository revision. The application must not silently substitute a different released framework version.

## Runtime and security contracts

1. The backend is authoritative for identity, workspace membership, permissions, tool policy, approval policy and run state.
2. Model-provider credentials and tool secrets remain server-side.
3. The adapter consumes the single `AgentRun.events()` stream on a managed virtual thread and publishes a sanitized, persisted application event stream.
4. Application event envelopes include a stable event ID, run ID, monotonically increasing sequence, timestamp, type and schema version.
5. Reconnect uses persisted event IDs and an authoritative run snapshot. It never starts a second agent execution.
6. The raw framework event payloads can contain model or tool input/output. They must be classified, redacted and minimized before persistence or browser delivery.
7. An approval is bound to the exact interrupted run, expected payload and authorized workspace actor. Decisions are idempotent and audited.
8. Checkpoint resume is not assumed to mean “continue after the exact interrupted instruction”: the framework documents that the interrupted graph node or tool round may execute again. Side-effecting tools therefore need idempotency keys and policy checks.
9. Checkpoint and session features are top-level agent features; the framework rejects installing their run hooks on nested subagents.
10. Knowledge citations must resolve to stored documents and real page/section metadata. No synthetic citations or demo-only fabricated metrics.
11. Static PWA assets may be cached; sensitive conversation, approval and run data are not cached by default.

## Build strategy

The root Maven project enforces that framework modules do not depend on Spring Boot. Do not add the application as a normal child of the root Maven parent. Keep its build independent and document the two-stage local/CI build once the application manifests are added.

## Delivery gates

- [ ] Application build is independent from framework module policy
- [ ] Backend API and workspace authorization implemented
- [ ] Real agent run and typed event projection connected
- [ ] SSE replay/reconnect and run reconciliation tested
- [ ] Human approval, idempotency and resume tested
- [ ] Session and checkpoint persistence tested across process restart
- [ ] Tool permissions, idempotency and secret redaction tested
- [ ] Knowledge retrieval and source-level citations tested
- [ ] A2A client/server path demonstrated
- [ ] Frontend connected to real APIs, including empty/loading/running/approval/completed/failed states
- [ ] Responsive PWA, accessibility, CI and deployment validated

Until a gate has an implementation and automated verification, it must be reported as planned rather than complete.
