# Framework-to-Product Integration Matrix

This matrix distinguishes capabilities present in the fork from product functionality that still needs to be implemented and verified.

| Framework capability / module | Product surface | Integration responsibility | Verification required |
|---|---|---|---|
| Core Agent API, lifecycle and run results | Agent Workspace, Run History | Create runs, expose lifecycle and terminal outcomes | API integration tests |
| Graph agents and graph DSL | Workflow execution timeline | Translate graph/node lifecycle into safe run events | Branching, failure and resume tests |
| Built-in agent nodes and tool-call loop | Agent execution | Surface model/tool steps without leaking internal payloads | Tool-loop integration tests |
| Tool APIs, callbacks and interceptors | Tools Registry, execution details | Policy enforcement, safe summaries, redaction and audit | Allow/deny and secret-redaction tests |
| Agent hooks, listeners and run publishers | Live execution timeline | Versioned event contract and SSE delivery | Ordering, duplicate and reconnect tests |
| Human-in-the-loop interaction | Approval Inbox and approval card | Persist decision, authorize exact operation, resume safely | Approve/reject/idempotency tests |
| Checkpoint module | Run recovery | Durable checkpoint storage and resume orchestration | Process restart and recovery tests |
| Session module | Conversations | Session identity and lifecycle integration | Isolation and continuity tests |
| Conversation support | Conversation history | Persist and retrieve conversation state under tenant scope | Access isolation tests |
| Parallel execution | Execution timeline | Represent concurrent work and aggregate outcomes | Concurrency and cancellation tests |
| Structured output support | Generated artifacts | Validate schemas and persist typed results | Invalid/partial output tests |
| A2A client | Remote agent tools | Discover/connect to configured remote agents | Contract and failure tests |
| A2A server | Agent exposure | Publish explicitly authorized agent capabilities | Authentication and protocol tests |
| Test support and scripted models | CI test harness | Deterministic runtime integration tests | Repeatable no-secret CI tests |

## Product capabilities not supplied automatically by the agent framework

These require application-level implementation; they must not be presented as already provided by the framework:

- User authentication, tenant/workspace membership and RBAC
- Versioned skill catalog, publication workflow and policy bindings
- Tool catalog administration, credential vault integration and approval policies
- Document upload, parsing, chunking, vector indexing and access-filtered retrieval
- Citation provenance and document/page-level source navigation
- Persistent run/approval/audit database and retention policy
- PWA shell, responsive UI, offline-safe behavior and accessibility
- Operational dashboards, metrics pipeline and OpenTelemetry export configuration
- Deployment, secrets management, backups and production hardening

## Integration status

At the time this matrix was added, this directory contains the integration plan only. No backend endpoint, frontend screen, database schema, PWA behavior or end-to-end workflow is certified as implemented by this document.
