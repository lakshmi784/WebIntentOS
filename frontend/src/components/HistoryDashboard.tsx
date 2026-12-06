import type { WorkflowHistoryItem } from '../services/historyApi'
import { useEffect, useState } from 'react'

import {
  getWorkflowHistory,
  getExecutionHistory,
  getExecutionDetails,
} from '../services/historyApi'

import type {
  WorkflowExecutionResult,
} from '../types/workflow'

import ExecutionResults from './ExecutionResults'
import './HistoryDashboard.css'

export default function HistoryDashboard() {
  const [workflows, setWorkflows] = useState<WorkflowHistoryItem[]>([])
  const [executions, setExecutions] = useState<WorkflowExecutionResult[]>([])
  const [selected, setSelected] = useState<WorkflowExecutionResult | null>(null)

  const [tab, setTab] = useState<'workflows' | 'executions'>('workflows')
  const [search, setSearch] = useState('')
  const [status, setStatus] = useState('ALL')
  const [loading, setLoading] = useState(true)
  const [detailLoading, setDetailLoading] = useState(false)
  const [error, setError] = useState('')

  async function loadHistory() {
    setLoading(true)
    setError('')

    try {
      const [plans, results] = await Promise.all([
        getWorkflowHistory(),
        getExecutionHistory(),
      ])

      setWorkflows(plans)
      setExecutions(results)
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Unable to load history'
      )
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void loadHistory()
  }, [])

  async function viewExecution(executionId: string) {
    setDetailLoading(true)
    setError('')

    try {
      const result = await getExecutionDetails(executionId)
      setSelected(result)
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Unable to load execution details'
      )
    } finally {
      setDetailLoading(false)
    }
  }

  const query = search.trim().toLowerCase()

  const lifecycle = (item: WorkflowHistoryItem) => item.lifecycleStatus ?? item.status

  const filteredWorkflows = workflows.filter(item =>
    `${item.title} ${item.instruction} ${item.workflowId}`
      .toLowerCase()
      .includes(query) &&
    (status === 'ALL' || lifecycle(item) === status)
  )

  const filteredExecutions = executions.filter(item =>
    `${item.title} ${item.instruction} ${item.executionId}`
      .toLowerCase()
      .includes(query) &&
    (status === 'ALL' || item.status === status)
  )

  const completed = executions.filter(
    item => item.status === 'COMPLETED'
  ).length

  const waiting = workflows.filter(
    item => ['WAITING_APPROVAL', 'PENDING_REVIEW'].includes(lifecycle(item))
  ).length

  function formatDate(value: string) {
    const date = new Date(value)

    return Number.isNaN(date.getTime())
      ? value
      : date.toLocaleString('en-IN')
  }

  return (
    <section className="history-dashboard">
      <div className="history-heading">
        <div>
          <span className="history-eyebrow">
            WORKFLOW INTELLIGENCE
          </span>

          <h2>Workflow History</h2>

          <p>
            Explore saved workflows and historical execution results.
          </p>
        </div>

        <button
          className="history-primary"
          onClick={loadHistory}
          disabled={loading || detailLoading}
        >
          {loading ? 'Refreshing...' : 'Refresh History'}
        </button>
      </div>

      <div className="history-metrics">
        {[
          ['Saved Workflows', workflows.length],
          ['Total Executions', executions.length],
          ['Completed Executions', completed],
          ['Awaiting Approval', waiting],
        ].map(([label, value]) => (
          <div className="history-metric" key={label}>
            <span>{label}</span>
            <strong>{value}</strong>
            <small>Latest 50 records</small>
          </div>
        ))}
      </div>

      <div className="history-notice">
        Persistent workflow history is available.
        Security auditing and role-based user authorization are enabled.
      </div>

      {error && (
        <div className="history-error" role="alert">
          {error}
        </div>
      )}

      <div className="history-panel">
        <div className="history-toolbar">
          <div className="history-tabs">
            <button
              className={tab === 'workflows' ? 'active' : ''}
              onClick={() => {
                setTab('workflows')
                setStatus('ALL')
                setSelected(null)
              }}
            >
              Workflows ({workflows.length})
            </button>

            <button
              className={tab === 'executions' ? 'active' : ''}
              onClick={() => {
                setTab('executions')
                setStatus('ALL')
                setSelected(null)
              }}
            >
              Executions ({executions.length})
            </button>
          </div>

          <div className="history-filters">
            <input
              aria-label="Search history"
              placeholder="Search history..."
              value={search}
              onChange={event => setSearch(event.target.value)}
            />

            <select
              aria-label="Filter by status"
              value={status}
              onChange={event => setStatus(event.target.value)}
            >
              <option value="ALL">All statuses</option>

              {(tab === 'workflows'
                ? ['PLANNED', 'WAITING_APPROVAL', 'PENDING_REVIEW', 'APPROVED', 'REJECTED', 'COMPLETED', 'FAILED', 'BLOCKED', 'PENDING', 'RUNNING']
                : [
                    'COMPLETED',
                    'FAILED',
                    'WAITING_APPROVAL',
                    'BLOCKED',
                    'PENDING',
                    'RUNNING',
                  ]
              ).map(value => (
                <option key={value} value={value}>
                  {value.replaceAll('_', ' ')}
                </option>
              ))}
            </select>
          </div>
        </div>

        {loading ? (
          <div className="history-empty">Loading history...</div>
        ) : (
          <div className="history-table-wrap">
            {tab === 'workflows' ? (
              <table className="history-table">
                <thead>
                  <tr>
                    <th>Workflow</th>
                    <th>Status</th>
                    <th>Risk</th>
                    <th>Steps</th>
                    <th>Created</th>
                  </tr>
                </thead>

                <tbody>
                  {filteredWorkflows.map(item => (
                    <tr key={item.workflowId}>
                      <td>
                        <strong>{item.title}</strong>
                        <small>{item.instruction}</small>
                        <small>{item.workflowId}</small>
                      </td>
                      <td>
                        <span className={`history-status ${lifecycle(item).toLowerCase()}`}>
                          {lifecycle(item).replaceAll('_', ' ')}
                        </span>
                      </td>
                      <td>{item.riskLevel}</td>
                      <td>{item.totalSteps}</td>
                      <td>{formatDate(item.createdAt)}</td>
                    </tr>
                  ))}

                  {filteredWorkflows.length === 0 && (
                    <tr>
                      <td colSpan={5} className="history-empty">
                        No matching workflows found.
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            ) : (
              <table className="history-table">
                <thead>
                  <tr>
                    <th>Execution</th>
                    <th>Status</th>
                    <th>Progress</th>
                    <th>Duration</th>
                    <th>Started</th>
                    <th>Action</th>
                  </tr>
                </thead>

                <tbody>
                  {filteredExecutions.map(item => (
                    <tr key={item.executionId}>
                      <td>
                        <strong>{item.title}</strong>
                        <small>{item.executionId}</small>
                      </td>
                      <td>
                        <span className={`history-status ${item.status.toLowerCase()}`}>
                          {item.status.replaceAll('_', ' ')}
                        </span>
                      </td>
                      <td>
                        {item.completedSteps}/{item.totalSteps}
                      </td>
                      <td>{item.durationMs} ms</td>
                      <td>{formatDate(item.startedAt)}</td>
                      <td>
                        <button
                          className="history-view"
                          disabled={detailLoading}
                          onClick={() => viewExecution(item.executionId)}
                        >
                          View Details
                        </button>
                      </td>
                    </tr>
                  ))}

                  {filteredExecutions.length === 0 && (
                    <tr>
                      <td colSpan={6} className="history-empty">
                        No matching executions found.
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            )}
          </div>
        )}
      </div>

      {detailLoading && (
        <div className="history-empty">
          Loading execution details...
        </div>
      )}

      {selected && (
        <div className="history-detail">
          <div className="history-heading">
            <h2>Historical Execution Details</h2>

            <button
              className="history-view"
              onClick={() => setSelected(null)}
            >
              Close Details
            </button>
          </div>

          <ExecutionResults execution={selected} />
        </div>
      )}
    </section>
  )
}
