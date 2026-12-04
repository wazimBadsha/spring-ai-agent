import { type FormEvent, useEffect, useMemo, useState } from "react";
import {
  Activity, ArrowUpRight, Bot, CircleDot, Clock3,
  Command, FileText, Gauge, History, Layers3, LoaderCircle, PanelRight,
  Plus, Send, ShieldCheck, Sparkles, Wrench, XCircle
} from "lucide-react";
import type { ApprovalSubmission, RunEvent, RunSnapshot, StartRunResponse } from "./types";

const navItems = [
  { label: "Agent workspace", icon: Command, active: true },
  { label: "Skills library", icon: Sparkles },
  { label: "Knowledge", icon: FileText },
  { label: "Tools & integrations", icon: Wrench },
  { label: "Approvals", icon: ShieldCheck },
  { label: "Runs & history", icon: History },
  { label: "Observability", icon: Activity }
];

function statusTone(status?: string) {
  if (status === "COMPLETED") return "success";
  if (status === "FAILED") return "danger";
  if (status === "INTERRUPTED") return "warning";
  if (status === "RUNNING" || status === "ACCEPTED") return "running";
  return "neutral";
}

export default function App() {
  const [prompt, setPrompt] = useState("");
  const [activeRun, setActiveRun] = useState<RunSnapshot | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [approvalSubmitting, setApprovalSubmitting] = useState(false);
  const [approvalComment, setApprovalComment] = useState("");
  const [error, setError] = useState("");
  const [history, setHistory] = useState<RunSnapshot[]>([]);
  const [rightPanelOpen, setRightPanelOpen] = useState(true);

  useEffect(() => {
    if (!activeRun || ["COMPLETED", "FAILED", "INTERRUPTED"].includes(activeRun.status)) return;
    const afterSequence = activeRun.events.at(-1)?.sequence ?? 0;
    const stream = new EventSource(`/api/runs/${activeRun.runId}/events?afterSequence=${afterSequence}`);
    stream.onmessage = (message) => {
      try {
        const incoming = JSON.parse(message.data) as RunEvent;
        setActiveRun((current) => {
          if (!current || current.runId !== incoming.runId) return current;
          if (current.events.some((item) => item.eventId === incoming.eventId)) return current;
          return { ...current, events: [...current.events, incoming] };
        });
        if (["RunCompletedEvent", "RunFailedEvent", "RunInterruptedEvent"].includes(incoming.type)) {
          void fetch(`/api/runs/${activeRun.runId}`)
            .then((response) => {
              if (!response.ok) throw new Error("Unable to load final run state");
              return response.json() as Promise<RunSnapshot>;
            })
            .then((snapshot) => {
              setActiveRun(snapshot);
              setHistory((items) => [snapshot, ...items.filter((item) => item.runId !== snapshot.runId)].slice(0, 8));
            })
            .catch((cause: unknown) => setError(cause instanceof Error ? cause.message : "Unable to load final run state"));
        }
      } catch {
        setError("Received an invalid execution event");
      }
    };
    stream.onerror = () => {
      // EventSource reconnects automatically and sends Last-Event-ID for replay.
    };
    return () => stream.close();
  }, [activeRun?.runId, activeRun?.status]);

  const latestEvents = useMemo(() => activeRun?.events ?? [], [activeRun]);

  async function submitRun(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const message = prompt.trim();
    if (!message || submitting) return;
    setSubmitting(true);
    setError("");
    try {
      const response = await fetch("/api/runs", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ message, sessionId: activeRun?.sessionId })
      });
      if (!response.ok) throw new Error("Could not start the agent run");
      const started = (await response.json()) as StartRunResponse;
      setPrompt("");
      setActiveRun({
        ...started,
        status: "ACCEPTED",
        failureCode: undefined,
        startedAt: new Date().toISOString(),
        updatedAt: new Date().toISOString(),
        events: []
      });
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Unexpected error starting run");
    } finally {
      setSubmitting(false);
    }
  }

  async function submitApproval(approved: boolean) {
    if (!activeRun?.approvalRequest || approvalSubmitting) return;
    setApprovalSubmitting(true);
    setError("");
    const submission: ApprovalSubmission = {
      approvalId: activeRun.approvalRequest.approvalId,
      approved,
      comment: approvalComment.trim()
    };
    try {
      const response = await fetch(`/api/runs/${activeRun.runId}/approval`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(submission)
      });
      if (!response.ok) {
        const detail = await response.text();
        throw new Error(detail || "Unable to submit approval");
      }
      setActiveRun((current) => current && current.runId === activeRun.runId
        ? { ...current, status: "RUNNING" }
        : current);
      setApprovalComment("");
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Approval submission failed");
    } finally {
      setApprovalSubmitting(false);
    }
  }

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <div className="brand-mark"><Bot size={21} /></div>
          <div><strong>Spring AI Agent</strong><span>Enterprise operations</span></div>
        </div>
        <div className="workspace-switcher"><div className="workspace-avatar">E</div><div><strong>Enterprise workspace</strong><span>Development environment</span></div><ArrowUpRight size={15} /></div>
        <div className="nav-label">WORKSPACE</div>
        <nav>{navItems.map(({ label, icon: Icon, active }) => <button className={active ? "nav-item active" : "nav-item"} key={label}><Icon size={17} /><span>{label}</span>{label === "Approvals" && <i className="nav-dot" />}</button>)}</nav>
        <div className="sidebar-bottom"><div className="connection"><span className="connection-dot" /><span>Backend connection</span><strong>Local</strong></div><div className="profile"><div className="profile-avatar">AD</div><div><strong>Demo operator</strong><span>Workspace admin</span></div><PanelRight size={16} /></div></div>
      </aside>

      <main className="main-area">
        <header className="topbar">
          <div className="breadcrumbs"><span>Workspace</span><b>/</b><strong>Agent workspace</strong></div>
          <div className="top-actions"><span className="environment"><i /> DEMO ENVIRONMENT</span><button className="icon-button" aria-label="Toggle context panel" onClick={() => setRightPanelOpen((open) => !open)}><PanelRight size={18} /></button><div className="avatar-small">AD</div></div>
        </header>

        <div className={rightPanelOpen ? "workspace-grid" : "workspace-grid panel-hidden"}>
          <section className="conversation-column">
            <div className="page-heading"><div><div className="eyebrow"><span className="eyebrow-line" /> APPLIED AGENT OPERATIONS</div><h1>Agent workspace</h1><p>Run an agent task and inspect how Spring AI Agent executes it.</p></div><button className="new-run" onClick={() => { setActiveRun(null); setError(""); }}><Plus size={16} /> New run</button></div>
            <div className="agent-card"><div className="agent-icon"><Bot size={22} /></div><div className="agent-info"><strong>Enterprise assistant</strong><span><i /> Ready to receive a task</span></div><div className="agent-model"><span>MODEL</span><strong>Configured by backend</strong></div><div className="agent-model"><span>RUNTIME</span><strong>Spring AI Agent</strong></div></div>

            <div className="conversation-heading"><div><h2>Conversation</h2><span>{activeRun ? `Session ${activeRun.sessionId.slice(0, 8)}…` : "Start a new agent run"}</span></div><span className="live-label"><i /> LIVE WORKSPACE</span></div>
            <div className="conversation-body">
              {!activeRun ? <div className="empty-state"><div className="empty-illustration"><Sparkles size={26} /></div><h3>What would you like the agent to do?</h3><p>Submit a task to start a real Spring AI Agent execution. The run timeline will appear here as events arrive.</p><div className="suggestions"><button onClick={() => setPrompt("Explain the architecture of this application and identify its main components.")}>Explore an application architecture <ArrowUpRight size={14} /></button><button onClick={() => setPrompt("Create a concise operational summary for a software delivery team.")}>Prepare an operational summary <ArrowUpRight size={14} /></button></div></div> : <div className="run-conversation"><div className="message user-message"><div className="message-avatar">You</div><div><span className="message-label">YOUR TASK</span><p>{activeRun.input}</p></div></div><div className="message agent-message"><div className="message-avatar"><Bot size={17} /></div><div><span className="message-label">AGENT EXECUTION</span><p>{activeRun.status === "COMPLETED" ? (activeRun.output || "The agent execution completed without a text output.") : activeRun.status === "FAILED" ? "The agent execution failed. Review the run status and backend logs for diagnostics." : activeRun.status === "INTERRUPTED" ? "The agent has paused and is waiting for your approval decision." : "The agent is processing your request. Execution events are being collected from the framework stream."}</p><span className={`status-pill ${statusTone(activeRun.status)}`}>{activeRun.status}</span></div></div>
                {activeRun.status === "INTERRUPTED" && activeRun.approvalRequest && <div className="approval-card">
                  <div className="approval-heading"><ShieldCheck size={17} /><div><strong>{activeRun.approvalRequest.title}</strong><span>Human decision required before the workflow continues</span></div></div>
                  <p>{activeRun.approvalRequest.description}</p>
                  <textarea value={approvalComment} onChange={(event) => setApprovalComment(event.target.value)} placeholder="Optional approval or rejection comment…" rows={2} />
                  <div className="approval-actions">
                    <button type="button" className="reject-button" disabled={approvalSubmitting} onClick={() => void submitApproval(false)}>Reject</button>
                    <button type="button" className="approve-button" disabled={approvalSubmitting} onClick={() => void submitApproval(true)}>{approvalSubmitting ? <LoaderCircle className="spin" size={14} /> : <ShieldCheck size={14} />} Approve & resume</button>
                  </div>
                </div>}
              </div>}
              {error && <div className="error-banner"><XCircle size={16} />{error}</div>}
            </div>
            <form className="composer" onSubmit={submitRun}><textarea value={prompt} onChange={(event) => setPrompt(event.target.value)} placeholder="Describe the task you want the agent to perform…" rows={2} /><div className="composer-footer"><span><ShieldCheck size={14} /> Runs are executed by the configured backend agent</span><button type="submit" disabled={!prompt.trim() || submitting}>{submitting ? <LoaderCircle className="spin" size={16} /> : <Send size={16} />} Run agent</button></div></form>
            <div className="composer-note">Live agent runs, typed approval and checkpoint resume are connected. Authentication, durable run history, knowledge retrieval and production integrations remain future stages.</div>
          </section>

          <aside className="execution-column">
            <div className="panel-title"><div><h2>Execution</h2><span>Live run telemetry</span></div><span className="panel-icon"><Activity size={17} /></span></div>
            <div className="run-status-card"><div className="run-status-top"><span>RUN STATUS</span><span className={`status-pill ${statusTone(activeRun?.status)}`}>{activeRun?.status ?? "IDLE"}</span></div><div className="run-status-main">{activeRun ? activeRun.status : "No active run"}</div><div className="run-meta"><div><span>RUN ID</span><strong>{activeRun?.runId.slice(0, 12) ?? "—"}</strong></div><div><span>EVENTS</span><strong>{latestEvents.length}</strong></div></div></div>
            <div className="timeline-heading"><h3>Execution timeline</h3><span>{latestEvents.length} events</span></div>
            <div className="timeline">{latestEvents.length ? latestEvents.map((item) => <div className="timeline-item" key={item.eventId}><div className="timeline-marker"><CircleDot size={14} /></div><div className="timeline-content"><strong>{item.summary}</strong><span>{item.type} · {item.path || "root"}</span><time>{new Date(item.occurredAt).toLocaleTimeString()}</time></div></div>) : <div className="timeline-empty"><Clock3 size={19} /><span>Execution events will appear here.</span></div>}</div>
            <div className="insight-card"><div className="insight-icon"><Gauge size={17} /></div><div><strong>Execution observability</strong><p>Event sequence and run status are projected from the backend. Detailed traces and metrics will be connected in the observability stage.</p></div></div>
          </aside>

          {rightPanelOpen && <aside className="context-column"><div className="panel-title"><div><h2>Context</h2><span>Runtime environment</span></div><button className="subtle-icon" aria-label="Close context panel" onClick={() => setRightPanelOpen(false)}><XCircle size={16} /></button></div><section className="context-section"><div className="context-heading"><Layers3 size={16} /><strong>Agent configuration</strong></div><div className="context-row"><span>Agent type</span><strong>ModelGraphAgent</strong></div><div className="context-row"><span>Execution API</span><strong>Agent.run()</strong></div><div className="context-row"><span>Event source</span><strong>AgentRun.events()</strong></div></section><section className="context-section"><div className="context-heading"><Wrench size={16} /><strong>Integrations</strong></div><div className="context-row"><span>Tool</span><strong>lookupServiceStatus</strong></div><div className="integration-empty">Read-only sample registry; no live production health checks.</div></section><section className="context-section"><div className="context-heading"><FileText size={16} /><strong>Knowledge sources</strong></div><div className="integration-empty">Knowledge ingestion and retrieval are not connected yet.</div></section><section className="context-section"><div className="context-heading"><History size={16} /><strong>Recent runs</strong></div>{history.length ? history.map((run) => <button className="history-item" key={run.runId} onClick={() => setActiveRun(run)}><span className={`history-dot ${statusTone(run.status)}`} /><span>{run.runId.slice(0, 10)}</span><strong>{run.status}</strong></button>) : <div className="integration-empty">Completed and active runs will be listed here.</div>}</section><div className="security-note"><ShieldCheck size={16} /><span>Raw model and tool payloads are not exposed in the browser event projection.</span></div></aside>}
        </div>
      </main>
    </div>
  );
}