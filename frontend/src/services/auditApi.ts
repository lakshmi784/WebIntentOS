import { authenticatedFetch } from "./authenticatedFetch";

export interface AuditEvent {
  id: number;
  actorUserId: number | null;
  actorRole: string | null;
  action: string;
  outcome: string;
  workflowId: string | null;
  approvalId: number | null;
  details: string;
  createdAt: string;
}

export interface AuditPageResponse {
  events: AuditEvent[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  hasNext: boolean;
}

export async function getAuditEvents(
  page = 0,
  size = 20,
  action = ""
): Promise<AuditPageResponse> {
  const params = new URLSearchParams({
    page: String(page),
    size: String(size),
  });

  if (action) {
    params.set("action", action);
  }

  const response = await authenticatedFetch(
    `/api/audit/events?${params.toString()}`,
    { method: "GET" }
  );

  if (!response.ok) {
    throw new Error(
      `Unable to retrieve audit events (${response.status}).`
    );
  }

  return response.json() as Promise<AuditPageResponse>;
}
