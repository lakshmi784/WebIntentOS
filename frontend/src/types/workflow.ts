export type RiskLevel = 'LOW' | 'MEDIUM' | 'HIGH' | 'UNKNOWN'

export type PolicyDecision =
  | 'ALLOWED'
  | 'APPROVAL_REQUIRED'
  | 'BLOCKED'

export type WorkflowStepStatus =
  | 'PENDING'
  | 'WAITING_APPROVAL'
  | 'RUNNING'
  | 'COMPLETED'
  | 'FAILED'
  | 'SKIPPED'
  | 'BLOCKED'

export type ExecutionStatus =
  | 'PENDING'
  | 'RUNNING'
  | 'COMPLETED'
  | 'FAILED'
  | 'BLOCKED'
  | 'WAITING_APPROVAL'

export interface IntentRequest {
  instruction: string
}

export interface IntentResponse {
  instruction: string
  domain: string
  operation: string
  paymentStatus: string
  dateFilter: string
  groupBy: string
  riskLevel: RiskLevel
  approvalRequired: boolean
  supported: boolean
  message: string
}

export interface PolicyResult {
  domain: string
  operation: string
  decision: PolicyDecision
  riskLevel: RiskLevel
  approvalRequired: boolean
  executionAllowed: boolean
  reason: string
  evaluatedAt: string
}

export interface WorkflowStep {
  stepNumber: number
  action: string
  title: string
  description: string
  status: WorkflowStepStatus
  riskLevel: RiskLevel
  approvalRequired: boolean
}

export interface WorkflowPlan {
  workflowId: string
  instruction: string
  intent: IntentResponse
  title: string
  description: string
  status: 'PLANNED' | 'WAITING_APPROVAL' | 'BLOCKED'
  riskLevel: RiskLevel
  approvalRequired: boolean
  supported: boolean
  totalSteps: number
  steps: WorkflowStep[]
  createdAt: string
  message: string
}

export interface Payment {
  id: number
  paymentReference: string
  amount: number
  currency: string
  paymentStatus: string
  failureReason: string | null
  createdAt: string
  assignedTeam: string | null
  resolved: boolean
}

export interface PaymentExecutionResult {
  operation: string
  paymentStatus: string
  dateFilter: string
  totalPayments: number
  successfulPayments: number
  failedPayments: number
  pendingPayments: number
  unresolvedPayments: number
  totalAmount: number | null
  amountsByCurrency: Record<string, number>
  failureReasons: Record<string, number>
  payments: Payment[]
  followUpPayments: Payment[]
  report: string | null
  message: string
}

export interface WorkflowExecutionResult {
  executionId: string
  workflowId: string
  instruction: string
  title: string
  status: ExecutionStatus
  riskLevel: RiskLevel
  approvalRequired: boolean
  policy: PolicyResult
  totalSteps: number
  completedSteps: number
  steps: WorkflowStep[]
  result: PaymentExecutionResult | null
  startedAt: string
  completedAt: string
  durationMs: number
  message: string
}
