export type RunEvent = {
  schemaVersion: number;
  eventId: string;
  sessionId: string;
  runId: string;
  sequence: number;
  occurredAt: string;
  type: string;
  path: string;
  summary: string;
};

export type RunSnapshot = {
  sessionId: string;
  runId: string;
  status: "ACCEPTED" | "RUNNING" | "INTERRUPTED" | "COMPLETED" | "FAILED";
  startedAt: string;
  updatedAt: string;
  events: RunEvent[];
  input: string;
  output?: string;
  failureCode?: string;
};

export type StartRunResponse = {
  sessionId: string;
  runId: string;
  status: string;
  input: string;
};