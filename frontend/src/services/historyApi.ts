import type {
  WorkflowPlan,
  WorkflowExecutionResult,
} from '../types/workflow'

import { authenticatedFetch } from './authenticatedFetch'

async function getRequest<T>(endpoint: string): Promise<T> {
  const response = await authenticatedFetch(endpoint, {
    method: 'GET',
    headers: {
      Accept: 'application/json',
    },
  })

  if (!response.ok) {
    throw new Error(
      `History request failed (${response.status})`
    )
  }

  return (await response.json()) as T
}

export type WorkflowHistoryItem = WorkflowPlan & { lifecycleStatus?: string }

export function getWorkflowHistory(): Promise<WorkflowHistoryItem[]> {
  return getRequest<WorkflowHistoryItem[]>(
    '/api/history/workflows'
  )
}

export function getExecutionHistory(): Promise<WorkflowExecutionResult[]> {
  return getRequest<WorkflowExecutionResult[]>(
    '/api/history/executions'
  )
}

export function getExecutionDetails(
  executionId: string
): Promise<WorkflowExecutionResult> {
  return getRequest<WorkflowExecutionResult>(
    `/api/history/executions/${encodeURIComponent(executionId)}`
  )
}

export function getWorkflowExecutions(
  workflowId: string
): Promise<WorkflowExecutionResult[]> {
  return getRequest<WorkflowExecutionResult[]>(
    `/api/history/workflows/${encodeURIComponent(workflowId)}/executions`
  )
}

export function getSavedWorkflow(
  workflowId: string
): Promise<WorkflowPlan> {
  return getRequest<WorkflowPlan>(
    `/api/workflows/${encodeURIComponent(workflowId)}`
  )
}
