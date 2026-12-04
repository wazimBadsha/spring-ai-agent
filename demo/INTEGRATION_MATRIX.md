# Framework-to-Enterprise-Demo Integration Matrix

This matrix is based on source and integration tests in this fork. It distinguishes framework capability from application responsibility.

| Verified framework API / module | Evidence in repository | Enterprise application responsibility | Important constraint / test |
|---|---|---|---|
| `Agent<I,O>` | `spring-ai-agent/.../Agent.java` | Start, resume and project agent runs | Preserve sessionId/runId semantics |
| `AgentRun` asynchronous stream | `AgentRun.java`; `AsynchronousRunTests` | Consume events and bridge to SSE | Exactly one view per run; events are not replayed; consumer blocks |
| `RunIdentification` | `RunIdentification.java`; `RunIdentityTests` | Map authenticated workspace conversation to session ID | New run in existing session uses `forSession`; resume uses same run ID |
| Run lifecycle events | `RunEvent.java`, `RunListener.java` | Persist run start/completion/failure/interruption | Terminal run events have distinct semantics |
| Agent and graph lifecycle | `AgentLifecycleEvent.java`, `NodeEvent.java` | Render nested agent and node timeline | Preserve path hierarchy; don't expose arbitrary payloads |
| Model and conversation events | `model/ModelEvent.java`, `conversation/ConversationEvent.java` | Stream model frames and conversation updates | Apply content filtering and workspace access checks |
| Tool lifecycle | `tools/ToolEvent.java`, `ToolListener` | Show tool name, safe summary and outcome | Framework event arguments/results may contain sensitive data |
| Hooks, listeners, interceptors | `AbstractAgentBuilder.java` | Add audit, metrics, policy and safe event projection | Listeners are asynchronous; hooks/interceptors execute inline |
| Graph and model graph | `GraphAgent`, `ModelGraphAgent`, graph DSL | Define deterministic and model-driven workflows | Choose graph type based on whether nodes need model context |
| Human-in-the-loop | `InteractionRequiredException`, `RunInterruptedEvent`; `HumanInTheLoopTests` | Store approval request, authorize decision, resume | Resume payload is typed; verify expected payload and actor |
| Checkpoint recovery | `CheckpointFeature`, `CheckpointStore`, `FileCheckpointStore` | Supply durable production store and retention | Interrupted node/tool round can execute again; parallel branches are atomic |
| Conversation sessions | `SessionFeature` | Configure tenant-scoped `SessionService` | Main conversation only; append-only updates; top-level feature |
| A2A client/server | `spring-ai-agent-a2a-client`, `spring-ai-agent-a2a-server` | Configure trusted remote agents and exposure policy | Authentication, protocol failures and capability allowlists need tests |
| Scripted test model | `spring-ai-agent-test`, `integration-tests` | Deterministic offline application tests | Use no provider API key in CI |

## Application capabilities not supplied automatically by Spring AI Agent

- Authentication, tenant/workspace isolation, RBAC and user lifecycle
- Skill catalog, versioning, publication and policy bindings
- Tool administration, credential vault, approval policies and side-effect idempotency
- Document upload, parsing, chunking, vector indexing and access-filtered retrieval
- Citation provenance and document/page-level navigation
- Durable application run projection, event replay, approval records and audit retention
- Browser UI, PWA behavior, accessibility and safe caching
- Metrics export, OpenTelemetry collector/backend and operational dashboards
- Deployment, secrets management, backups and operational runbooks

## Integration status

This document records verified framework contracts and the application design. It does not claim that the backend, frontend, persistence, SSE bridge, knowledge pipeline or end-to-end enterprise workflow has already been implemented.
