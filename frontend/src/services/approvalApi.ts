import { authenticatedFetch } from "./authenticatedFetch";

import type {
  ApprovalStatus,
  ApprovalResponse,
  ApprovalDecisionRequest,
  ApprovalSummaryResponse,
  ApprovedExecutionResponse,
} from "../types/approval";

async function approvalRequest<T>(
  endpoint: string,
  options: RequestInit = {}
): Promise<T> {
  const response = await authenticatedFetch(
    endpoint,
    options
  );

  if (!response.ok) {
    let message = `Approval request failed (${response.status})`;

    try {
      const error = await response.json();

      if (typeof error.message === "string") {
        message = error.message;
      } else if (typeof error.detail === "string") {
        message = error.detail;
      }
    } catch {
      // Preserve the default error message.
    }

    throw new Error(message);
  }

  return response.json() as Promise<T>;
}

export function getApprovals(
  status?: ApprovalStatus
): Promise<ApprovalResponse[]> {
  const query = status
    ? `?status=${encodeURIComponent(status)}`
    : "";

  return approvalRequest<ApprovalResponse[]>(
    `/api/approvals${query}`
  );
}

export function getApprovalSummary():
  Promise<ApprovalSummaryResponse> {
  return approvalRequest<ApprovalSummaryResponse>(
    "/api/approvals/summary"
  );
}

export function getApproval(
  approvalId: number
): Promise<ApprovalResponse> {
  return approvalRequest<ApprovalResponse>(
    `/api/approvals/${approvalId}`
  );
}

export function getWorkflowApproval(
  workflowId: string
): Promise<ApprovalResponse> {
  return approvalRequest<ApprovalResponse>(
    `/api/approvals/workflow/${encodeURIComponent(workflowId)}`
  );
}

export function requestApproval(
  workflowId: string
): Promise<ApprovalResponse> {
  return approvalRequest<ApprovalResponse>(
    `/api/approvals/request/${encodeURIComponent(workflowId)}`,
    {
      method: "POST",
    }
  );
}

export function reviewApproval(
  approvalId: number,
  decision: ApprovalDecisionRequest
): Promise<ApprovalResponse> {
  return approvalRequest<ApprovalResponse>(
    `/api/approvals/${approvalId}/decision`,
    {
      method: "PUT",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify(decision),
    }
  );
}

export function executeApprovedWorkflow(
  approvalId: number
): Promise<ApprovedExecutionResponse> {
  return approvalRequest<ApprovedExecutionResponse>(
    `/api/approvals/${approvalId}/execute`,
    {
      method: "POST",
    }
  );
}
