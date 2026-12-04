# Enterprise Agentic AI Workspace Showcase

This directory is the product integration boundary for the Enterprise Agentic AI Workspace built on this fork.

The showcase is intended to be a real application integration—not a static marketing page or a UI-only mock. The Spring AI Agent modules remain the execution foundation; product concerns live outside the framework packages.

## Product experience

The Operational Command Center design is the accepted baseline:

- Agent conversation and task submission
- Live run timeline and execution details
- Context panel for active skills, tools, knowledge and evidence
- Human-in-the-loop approval with explicit approve/reject outcomes
- Run history, artifacts and operational insights
- Skills, tools, knowledge and workspace administration

## Architecture boundary

The application layer must consume public APIs from the existing Spring AI Agent modules. Do not copy framework classes into the showcase or change upstream framework behavior merely to satisfy UI needs.

Recommended logical modules:

- `showcase-web`: React, TypeScript, Vite, installable PWA
- `showcase-api`: Spring Boot application/API, authentication and authorization
- `showcase-runtime-adapter`: adapters around the fork's agent, graph, tool, event, checkpoint, session and A2A APIs
- `showcase-persistence`: application-owned workspaces, run metadata, approvals, skill versions and audit records
- `showcase-knowledge`: document ingestion, indexing, retrieval and source-grounded citations

These are logical boundaries; they should become build modules only when dependency and deployment decisions are validated.

## Integration principles

1. The server is authoritative for identity, authorization, run state, tool permissions and approval policy.
2. The browser never receives model-provider credentials, tool secrets or unrestricted execution capabilities.
3. Every run event has a stable event ID, run ID, sequence, timestamp, event type and schema version.
4. Event-stream reconnects reconcile against the authoritative run API; they must not restart or duplicate execution.
5. Approval decisions are idempotent and bound to the exact pending operation and run version.
6. Checkpoint/resume behavior is validated against the framework's actual contracts before exposing recovery controls.
7. Citations resolve to stored source documents and concrete page/section locations; no synthetic evidence.
8. Metrics are displayed only when emitted by a real instrumented source.
9. Framework functionality is exposed through supported APIs; unsupported product capabilities are implemented as separate application services.
10. No claim of end-to-end integration is made until the corresponding backend path and automated test exist.

## Framework capability coverage

See [INTEGRATION_MATRIX.md](./INTEGRATION_MATRIX.md) for the mapping between existing framework modules, intended product surfaces, and required verification.

## Local development

The application build commands will be documented here when the web and application module manifests are introduced. Do not infer that this directory is currently a runnable application merely because this integration boundary exists.

## Delivery gates

- [ ] Framework API compatibility verified against this fork's exact commit
- [ ] Backend application and secure API contracts implemented
- [ ] Web workspace connected to real backend endpoints
- [ ] Run event streaming, reconnect and reconciliation tested
- [ ] Approval lifecycle and idempotency tested
- [ ] Checkpoint/session behavior tested
- [ ] Tool permissions and secret redaction tested
- [ ] Knowledge ingestion and source citations tested
- [ ] A2A integration tested with a real remote agent
- [ ] Desktop, tablet and mobile PWA behavior validated
- [ ] CI, security checks and deployment documentation complete
