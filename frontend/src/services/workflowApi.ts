import type {
  IntentRequest,
  IntentResponse,
  PolicyResult,
  WorkflowPlan,
  WorkflowExecutionResult,
} from '../types/workflow'

import { authenticatedFetch } from './authenticatedFetch'

async function postRequest<T>(
  endpoint: string,
  instruction: string
): Promise<T> {
  const cleanedInstruction = instruction.trim()

  if (!cleanedInstruction) {
    throw new Error('Please enter a valid instruction.')
  }

  const request: IntentRequest = {
    instruction: cleanedInstruction,
  }

  const response = await authenticatedFetch(endpoint, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Accept: 'application/json',
    },
    body: JSON.stringify(request),
  })

  if (!response.ok) {
    throw new Error(
      `Backend request failed (${response.status}). Please try again.`
    )
  }

  return (await response.json()) as T
}

export function interpretIntent(
  instruction: string
): Promise<IntentResponse> {
  return postRequest<IntentResponse>(
    '/api/intents/interpret',
    instruction
  )
}

export function evaluatePolicy(
  instruction: string
): Promise<PolicyResult> {
  return postRequest<PolicyResult>(
    '/api/policies/evaluate',
    instruction
  )
}

export function generateWorkflow(
  instruction: string
): Promise<WorkflowPlan> {
  return postRequest<WorkflowPlan>(
    '/api/workflows/plan',
    instruction
  )
}

export function executeWorkflow(
  instruction: string
): Promise<WorkflowExecutionResult> {
  return postRequest<WorkflowExecutionResult>(
    '/api/workflows/execute',
    instruction
  )
}

export async function executeSavedWorkflow(
  workflowId: string
): Promise<WorkflowExecutionResult> {
  const response = await authenticatedFetch(
    `/api/workflows/${encodeURIComponent(workflowId)}/execute`,
    {
      method: 'POST',
      headers: {
        Accept: 'application/json',
      },
    }
  )

  if (!response.ok) {
    throw new Error(
      `Workflow execution failed (${response.status})`
    )
  }

  return (await response.json()) as WorkflowExecutionResult
}
