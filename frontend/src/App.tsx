import RecentActivity from './components/RecentActivity'
import OverviewMetrics from './components/OverviewMetrics'

import { useState, useSyncExternalStore } from 'react'
import type { FormEvent } from 'react'
import './App.css'
import { requestApproval } from './services/approvalApi'
import { generateWorkflow, executeSavedWorkflow } from './services/workflowApi'
import type { WorkflowPlan, WorkflowExecutionResult } from './types/workflow'
import ExecutionResults from './components/ExecutionResults'
import HistoryDashboard from './components/HistoryDashboard'
import AuditDashboard from './components/AuditDashboard'
import ApprovalDashboard from './components/ApprovalDashboard'
import BackendStatus from './components/BackendStatus'
import LoginPage from './components/LoginPage'
import { getSession, subscribeSession, clearSession } from './services/authSession'
import type { UserProfile } from './types/auth'
type Page =
  | 'Overview'
  | 'Workflow Center'
  | 'Approvals'
  | 'Execution Monitor'
  | 'Audit History'

const navigation: { label: Page; icon: string }[] = [
  { label: 'Overview', icon: '⌂' },
  { label: 'Workflow Center', icon: '◇' },
  { label: 'Approvals', icon: '✓' },
  { label: 'Execution Monitor', icon: '◷' },
  { label: 'Audit History', icon: '≡' },
]

const examples = [
  'Find all failed payments today and group them by failure reason.',
  'Generate a report of all failed payments today.',
  'Identify failed payments that need finance follow-up.',
  'Assign unresolved failed payments to the Finance Team',
]

const pageDescriptions: Record<
  Exclude<Page, 'Overview'>,
  { eyebrow: string; title: string; description: string; icon: string }
> = {
  'Workflow Center': {
    eyebrow: 'WORKFLOW MANAGEMENT',
    title: 'Workflow Center',
    description:
      'Review and manage workflows generated from your business instructions.',
    icon: '◇',
  },
  Approvals: {
    eyebrow: 'HUMAN OVERSIGHT',
    title: 'Approval Center',
    description:
      'Review sensitive actions and authorize them before execution.',
    icon: '✓',
  },
  'Execution Monitor': {
    eyebrow: 'LIVE OPERATIONS',
    title: 'Execution Monitor',
    description:
      'Track workflow steps, execution progress and verification results.',
    icon: '◷',
  },
  'Audit History': {
    eyebrow: 'ACCOUNTABILITY',
    title: 'Audit History',
    description:
      'Review recorded activity, execution outcomes and recovery events.',
    icon: '≡',
  },
}

function Workspace({ user }: { user: UserProfile }) {
  const initials = user.fullName
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((part) => part.charAt(0).toUpperCase())
    .join('')
  const [activePage, setActivePage] = useState<Page>('Overview')
  const [intent, setIntent] = useState('')
  const [notice, setNotice] = useState('')
  const [workflow, setWorkflow] = useState<WorkflowPlan | null>(null)
  const [isPlanning, setIsPlanning] = useState(false)
  const [execution, setExecution] = useState<WorkflowExecutionResult | null>(null)
  const [isExecuting, setIsExecuting] = useState(false)
  const [executionError, setExecutionError] = useState('')
  const [isRequestingApproval, setIsRequestingApproval] = useState(false)
  const [approvalRequestError, setApprovalRequestError] = useState('')
  const [requestedWorkflowIds, setRequestedWorkflowIds] = useState<string[]>([])

  const canRequestApproval =
    workflow?.status === 'WAITING_APPROVAL' &&
    workflow.riskLevel === 'HIGH' &&
    workflow.approvalRequired &&
    workflow.supported &&
    workflow.instruction.trim().toLowerCase() ===
      'assign unresolved failed payments to the finance team'

  const approvalAlreadyRequested =
    workflow !== null &&
    requestedWorkflowIds.includes(workflow.workflowId)

  async function handleRequestApproval() {
    if (
      !workflow ||
      !canRequestApproval ||
      approvalAlreadyRequested ||
      isRequestingApproval ||
      isPlanning ||
      isExecuting
    ) {
      return
    }

    const workflowId = workflow.workflowId

    const confirmed = window.confirm(
      'Submit this sensitive workflow for independent approval?\n\n' +
      workflow.instruction +
      '\n\nNo payment records will be modified by requesting approval.'
    )

    if (!confirmed) {
      return
    }

    setIsRequestingApproval(true)
    setApprovalRequestError('')

    try {
      const approval = await requestApproval(workflowId)

      setRequestedWorkflowIds((previous) =>
        previous.includes(approval.workflowId)
          ? previous
          : [...previous, approval.workflowId]
      )

      setActivePage('Approvals')
    } catch (error) {
      setApprovalRequestError(
        error instanceof Error
          ? error.message
          : 'Unable to request approval. Please try again.'
      )
    } finally {
      setIsRequestingApproval(false)
    }
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()

    const trimmedIntent = intent.trim()

    if (!trimmedIntent || isPlanning || isExecuting || isRequestingApproval) {
      return
    }

    setIsPlanning(true)
    setNotice('Generating your workflow...')

    try {
      const plan = await generateWorkflow(trimmedIntent)

      setWorkflow(plan)
      setApprovalRequestError('')
      setExecution(null)
      setExecutionError('')
      setNotice('')
      setActivePage('Workflow Center')
    } catch (error) {
      setNotice(
        error instanceof Error
          ? error.message
          : 'Unable to generate workflow. Please try again.',
      )
    } finally {
      setIsPlanning(false)
    }
  }

  async function handleExecute() {
    if (
      !workflow ||
      workflow.status !== 'PLANNED' ||
      workflow.riskLevel !== 'LOW' ||
      workflow.approvalRequired ||
      !workflow.supported ||
      isExecuting ||
      isPlanning
    ) {
      return
    }

    setIsExecuting(true)
    setExecutionError('')
    setExecution(null)

    try {
      const response = await executeSavedWorkflow(workflow.workflowId)

      setExecution(response)



      setActivePage('Execution Monitor')
    } catch (error) {
      setExecutionError(
        error instanceof Error
          ? error.message
          : 'Unable to execute workflow. Please try again.',
      )
    } finally {
      setIsExecuting(false)
    }
  }

  function chooseExample(example: string) {
    setIntent(example)
    setNotice('')
  }

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <div className="brand-mark">W</div>
          <div className="brand-text">
            <strong>
              WebIntent<span>OS</span>
            </strong>
            <small>INTELLIGENT WORKSPACE</small>
          </div>
        </div>

        <div className="workspace-selector">
          <div className="workspace-avatar">W</div>
          <div className="workspace-details">
            <strong>My Workspace</strong>
            <small>Personal environment</small>
          </div>
          <span className="selector-arrow">⌄</span>
        </div>

        <div className="navigation-label">WORKSPACE</div>

        <nav className="navigation">
          {navigation.map((item) => (
            <button
              key={item.label}
              type="button"
              className={`nav-item ${activePage === item.label ? 'active' : ''}`}
              onClick={() => {
                setActivePage(item.label)
                setNotice('')
              }}
            >
              <span className="nav-icon">{item.icon}</span>
              <span>{item.label}</span>
            </button>
          ))}
        </nav>

        <div className="sidebar-spacer" />

        <div className="security-card">
          <div className="security-icon">✳</div>
          <strong>Safety by design</strong>
          <p>
            Every operation is validated before execution. Sensitive actions
            require approval.
          </p>
          <span className="security-status">
            <span className="status-dot" />
            Controlled execution
          </span>
        </div>

        <div className="profile-area">
          <div className="profile-avatar">{initials}</div>
          <div className="profile-details">
            <strong>{user.fullName}</strong>
            <small>{user.role}</small>
          </div>
          <button type="button" className="logout-button" onClick={clearSession}>Logout</button>
        </div>
      </aside>

      <main className="main-panel">
        <header className="topbar">
          <div className="breadcrumbs">
            <span>Workspace</span>
            <span className="breadcrumb-separator">/</span>
            <strong>{activePage}</strong>
          </div>

          <div className="topbar-actions">
            <BackendStatus />
            <div className="topbar-avatar" title={user.email}>{initials}</div>
          </div>
        </header>

        <div className="page-content">
          {activePage === 'Overview' ? (
            <>
              <section className="welcome-section">
                <div className="welcome-copy">
                  <div className="eyebrow">
                    <span className="eyebrow-dot" />
                    INTELLIGENT WORKFLOW PLATFORM
                  </div>

                  <h1>
                    Make work happen
                    <br />
                    <span>with just your intent.</span>
                  </h1>

                  <p className="welcome-description">
                    Describe the outcome you want. WebIntentOS is designed to
                    plan the steps, validate permissions and keep every action
                    accountable.
                  </p>
                </div>

                <div className="welcome-visual">
                  <div className="visual-orbit orbit-one" />
                  <div className="visual-orbit orbit-two" />
                  <div className="visual-core">W</div>
                  <div className="visual-caption">
                    <strong>Intent in. Outcomes out.</strong>
                    <span>Controlled by design</span>
                  </div>
                </div>
              </section>

              <section className="composer-card">
                <div className="section-heading">
                  <div>
                    <div className="section-kicker">START WITH AN OUTCOME</div>
                    <h2>What would you like to accomplish?</h2>
                    <p>
                      Describe your business objective in ordinary language.
                    </p>
                  </div>
                  <div className="composer-tag">
                    <span>✧</span> INTENT COMPOSER
                  </div>
                </div>

                <form onSubmit={handleSubmit}>
                  <label className="visually-hidden" htmlFor="intent-input">
                    Enter your business instruction
                  </label>

                  <textarea
                    id="intent-input"
                    value={intent}
                    onChange={(event) => {
                      setIntent(event.target.value)
                      setNotice('')
                    }}
                    placeholder="For example: Find today's failed payments, group them by failure reason, prepare a report and identify cases that need finance follow-up..."
                    rows={4}
                  />

                  <div className="composer-footer">
                    <span>
                      You can review a proposed workflow before any action is
                      executed.
                    </span>
                    <button
                      className="primary-button"
                      type="submit"
                      disabled={!intent.trim() || isPlanning || isExecuting || isRequestingApproval}
                    >
                      {isPlanning ? 'Generating workflow...' : 'Generate Workflow'} <span>→</span>
                    </button>
                  </div>
                </form>

                {notice && (
                  <div className="notice-message" role="status">
                    <span>ⓘ</span>
                    {notice}
                  </div>
                )}

                <div className="example-prompts">
                  <span className="examples-label">TRY AN EXAMPLE</span>
                  {examples.map((example, index) => (
                    <button
                      type="button"
                      className="example-chip"
                      key={example}
                      onClick={() => chooseExample(example)}
                    >
                      {index === 0 ? '↗' : index === 1 ? '▤' : '＋'}{' '}
                      {index === 0
                        ? 'Analyze failed payments'
                        : index === 1
                          ? 'Prepare a report'
                          : index === 2 ? 'Find finance follow-ups' : 'Assign payments to Finance'}
                    </button>
                  ))}
                </div>
              </section>

              <OverviewMetrics />

              <section className="bottom-grid">
                <div className="content-card activity-card">
                  <div className="card-heading">
                    <div>
                      <h3>Recent activity</h3>
                      <p>Latest recorded activity available to your account</p>
                    </div>
                    <button
                      type="button"
                      className="text-button"
                      onClick={() => setActivePage('Audit History')}
                    >
                      View history →
                    </button>
                  </div>

                  <RecentActivity />
                </div>

                <div className="content-card process-card">
                  <div className="card-heading">
                    <div>
                      <h3>How it works</h3>
                      <p>From instruction to verified outcome</p>
                    </div>
                  </div>

                  <div className="process-list">
                    <div className="process-item">
                      <span className="process-number">01</span>
                      <div>
                        <strong>Understand intent</strong>
                        <small>Interpret the business objective</small>
                      </div>
                    </div>
                    <div className="process-item">
                      <span className="process-number">02</span>
                      <div>
                        <strong>Plan and validate</strong>
                        <small>Generate steps and check permissions</small>
                      </div>
                    </div>
                    <div className="process-item">
                      <span className="process-number">03</span>
                      <div>
                        <strong>Execute and verify</strong>
                        <small>Run approved actions and verify results</small>
                      </div>
                    </div>
                    <div className="process-item">
                      <span className="process-number">04</span>
                      <div>
                        <strong>Record activity</strong>
                        <small>Maintain an auditable history</small>
                      </div>
                    </div>
                  </div>
                </div>
              </section>
            </>
          ) : (
            <section className="subpage">
{activePage !== 'Approvals' && (<>
<div className="eyebrow">
                <span className="eyebrow-dot" />
                {pageDescriptions[activePage].eyebrow}
              </div>

              <div className="subpage-heading">
                <div>
                  <h1>{pageDescriptions[activePage].title}</h1>
                  <p>{pageDescriptions[activePage].description}</p>
                </div>
                <div className="subpage-icon">
                  {pageDescriptions[activePage].icon}
                </div>
              </div>
</>)}

              {activePage === 'Approvals' ? (
                <ApprovalDashboard user={user} />
              ) : activePage === 'Audit History' ? (
                <>
                  <AuditDashboard user={user} />
                  <HistoryDashboard />
                </>
              ) : activePage === 'Execution Monitor' && isExecuting ? (
                <div className="content-card">
                  <h3>Executing workflow...</h3>
                  <p>Please wait for the backend response.</p>
                </div>
              ) : activePage === 'Execution Monitor' && execution ? (
                <ExecutionResults execution={execution} />
              ) : activePage === 'Workflow Center' && workflow ? (
                <div className="content-card workflow-draft-card">
                  <div className="card-heading">
                    <div>
                      <h3>{workflow.title}</h3>
                      <p>{workflow.workflowId}</p>
                    </div>
                    <span className="draft-status">
                      Plan: {workflow.status}
                    </span>
                  </div>

                  <p className="workflow-draft-text">
                    {workflow.instruction}
                  </p>

                  <div className="draft-disclaimer">
                    {workflow.message}
                  </div>

                  <div
                    className="metrics-grid"
                    style={{ marginTop: 24 }}
                  >
                    <div className="metric-card">
                      <div className="metric-top">
                        <span>Risk level</span>
                      </div>
                      <strong>{workflow.riskLevel}</strong>
                    </div>

                    <div className="metric-card">
                      <div className="metric-top">
                        <span>Total steps</span>
                      </div>
                      <strong>{workflow.totalSteps}</strong>
                    </div>

                    <div className="metric-card">
                      <div className="metric-top">
                        <span>Approval required</span>
                      </div>
                      <strong>
                        {workflow.approvalRequired ? 'Yes' : 'No'}
                      </strong>
                    </div>

                    <div className="metric-card">
                      <div className="metric-top">
                        <span>Supported</span>
                      </div>
                      <strong>
                        {workflow.supported ? 'Yes' : 'No'}
                      </strong>
                    </div>
                  </div>

                  <div style={{ marginTop: 24 }}>
                    <h3>Interpreted intent</h3>

                    <div
                      className="process-list"
                      style={{ marginTop: 16 }}
                    >
                      {[
                        ['Domain', workflow.intent.domain],
                        ['Operation', workflow.intent.operation],
                        ['Payment status', workflow.intent.paymentStatus],
                        ['Date filter', workflow.intent.dateFilter],
                        ['Group by', workflow.intent.groupBy],
                      ].map(([label, value]) => (
                        <div className="process-item" key={label}>
                          <div>
                            <strong>{label}</strong>
                            <small>{value.replaceAll('_', ' ')}</small>
                          </div>
                        </div>
                      ))}
                    </div>
                  </div>

                  <div style={{ marginTop: 28 }}>
                    <h3>Generated workflow steps</h3>

                    <div
                      className="process-list"
                      style={{ marginTop: 16 }}
                    >
                      {workflow.steps.map((step) => (
                        <div
                          className="process-item"
                          key={step.stepNumber}
                        >
                          <span className="process-number">
                            {String(step.stepNumber).padStart(2, '0')}
                          </span>

                          <div style={{ flex: 1 }}>
                            <strong>{step.title}</strong>
                            <small>{step.description}</small>
                            <small>
                              Risk: {step.riskLevel}
                              {' | '}
                              Status: {step.status}
                            </small>
                          </div>
                        </div>
                      ))}
                    </div>
                  </div>

                  <div style={{ marginTop: 24 }}>
                    {workflow.status === 'WAITING_APPROVAL' ? (
                      <div className="draft-disclaimer">
                        Sensitive workflow requires independent approval before execution. Requesting approval does not modify payment records.
                      </div>
                    ) : workflow.status === 'BLOCKED' ? (
                      <div className="draft-disclaimer">
                        This instruction is blocked by the operation
                        policy. Execution is unavailable.
                      </div>
                    ) : (
                      <div className="draft-disclaimer">
                        Workflow generated successfully.
                        Review the steps and execute this read-only demo workflow when ready.
                      </div>
                    )}
                  </div>

                  {workflow.status === 'WAITING_APPROVAL' && (
                    <div
                      className="content-card"
                      style={{ marginTop: 20 }}
                    >
                      <h3>Independent approval required</h3>

                      {canRequestApproval ? (
                        <>
                          <p
                            style={{
                              marginTop: 12,
                              fontSize: 13,
                              lineHeight: 1.8,
                            }}
                          >
                            Submit this workflow for review by an
                            independent manager or administrator.
                            The backend will capture the eligible
                            payment records for approval.
                          </p>

                          <div
                            className="draft-disclaimer"
                            style={{ marginBottom: 16 }}
                          >
                            Target team: Finance Team.
                            No payment records are modified until
                            approval and authorized execution.
                          </div>

                          <button
                            type="button"
                            className="primary-button"
                            disabled={
                              isRequestingApproval ||
                              approvalAlreadyRequested ||
                              isPlanning ||
                              isExecuting
                            }
                            onClick={() =>
                              void handleRequestApproval()
                            }
                          >
                            {isRequestingApproval
                              ? 'Submitting approval request...'
                              : approvalAlreadyRequested
                                ? 'Approval already requested'
                                : 'Request Approval'}
                          </button>
                        </>
                      ) : (
                        <div className="draft-disclaimer">
                          This sensitive instruction is not
                          supported by the current approval
                          execution engine.
                          No action will be performed.
                        </div>
                      )}

                      <button
                        type="button"
                        className="text-button"
                        style={{ marginLeft: 12 }}
                        disabled={isRequestingApproval}
                        onClick={() => setActivePage('Approvals')}
                      >
                        Open Approval Center
                      </button>

                      {approvalRequestError && (
                        <div
                          className="notice-message"
                          role="alert"
                        >
                          {approvalRequestError}
                        </div>
                      )}
                    </div>
                  )}

                  {executionError && (
                    <div className="notice-message" role="alert">
                      {executionError}
                    </div>
                  )}

                  {workflow.status === 'PLANNED' &&
                    workflow.riskLevel === 'LOW' &&
                    workflow.supported &&
                    !workflow.approvalRequired && (
                      <div style={{ marginTop: 20 }}>
                        <button
                          type="button"
                          className="primary-button"
                          disabled={isExecuting || isPlanning}
                          onClick={handleExecute}
                        >
                          {isExecuting
                            ? 'Executing workflow...'
                            : 'Execute Workflow'}
                        </button>

                        <p style={{ marginTop: 12, fontSize: 13 }}>
                          Local demo: read-only database operations.
                          User access is enforced. Security audit events are recorded in the database.
                        </p>
                      </div>
                    )}

                  <div style={{ marginTop: 20 }}>
                    <button
                      type="button"
                      className="primary-button"
                      onClick={() => setActivePage('Overview')}
                    >
                      Create another workflow
                    </button>
                  </div>
                </div>
              ) : (
                <div className="content-card empty-state-card">
                  <div className="empty-state-icon">
                    {pageDescriptions[activePage].icon}
                  </div>
                  <h3>
                    {activePage === 'Workflow Center'
                      ? 'No workflows available yet'
                        : activePage === 'Execution Monitor'
                          ? 'No executions to monitor'
                          : 'No audit records available yet'}
                  </h3>
                  <p>
                    {activePage === 'Workflow Center'
                      ? 'Start from the Overview page by describing a business objective.'
                      : 'Execute a workflow to view its results, or open Audit History to review previous executions.'}
                  </p>
                  {activePage === 'Workflow Center' && (
                    <button
                      type="button"
                      className="primary-button"
                      onClick={() => setActivePage('Overview')}
                    >
                      Create a workflow <span>→</span>
                    </button>
                  )}
                </div>
              )}
            </section>
          )}

          <footer className="app-footer">
            <span>WebIntentOS · SNH-WD-05</span>
            <span>Tell us the outcome, not the navigation.</span>
          </footer>
        </div>
      </main>
    </div>
  )
}

function App() {
  const session = useSyncExternalStore(
    subscribeSession,
    getSession
  )

  if (!session) {
    return <LoginPage />
  }

  return (
    <Workspace
      key={session.user.userId}
      user={session.user}
    />
  )
}

export default App
