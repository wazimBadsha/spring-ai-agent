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

export type ApprovalRequest = {
  approvalId: string;
  title: string;
  description: string;
};

export type ApprovalSubmission = {
  approvalId: string;
  approved: boolean;
  comment?: string;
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
  approvalRequest?: ApprovalRequest;
  failureCode?: string;
};

export type StartRunResponse = {
  sessionId: string;
  runId: string;
  status: string;
  input: string;
};