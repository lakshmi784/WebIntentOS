export type ApprovalStatus =
  | "PENDING"
  | "APPROVED"
  | "REJECTED";

export interface PaymentScopeItem {
  paymentId: number;
  paymentReference: string;
  amount: number;
  currency: string;
  paymentStatus: string;
  failureReason: string | null;
  createdAt: string;
  assignedTeam: string | null;
  resolved: boolean;
}

export interface ApprovalResponse {
  approvalId: number;
  workflowId: string;
  workflowTitle: string;
  instruction: string;
  riskLevel: string;
  status: ApprovalStatus;
  requestedById: number;
  requestedByName: string;
  reviewedById: number | null;
  reviewedByName: string | null;
  requestReason: string;
  reviewComment: string | null;
  requestedAt: string;
  reviewedAt: string | null;
  targetTeam: string | null;
  paymentScope: PaymentScopeItem[];
  executedAt: string | null;
  executedBy: number | null;
}

export interface ApprovalDecisionRequest {
  decision: "APPROVED" | "REJECTED";
  comment: string;
}

export interface ApprovalSummaryResponse {
  totalRequests: number;
  pendingRequests: number;
  approvedRequests: number;
  rejectedRequests: number;
}

export interface ApprovedExecutionResponse {
  approvalId: number;
  workflowId: string;
  status: "COMPLETED";
  targetTeam: string;
  updatedPayments: number;
  paymentIds: number[];
  executedBy: number;
  executedAt: string;
  message: string;
}
