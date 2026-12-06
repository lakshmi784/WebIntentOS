import type { WorkflowExecutionResult } from '../types/workflow'

interface Props {
  execution: WorkflowExecutionResult
}

function formatAmount(amount: number, currency: string) {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency,
  }).format(amount)
}

function ExecutionResults({ execution }: Props) {
  const result = execution.result

  const maxFailureCount = Math.max(
    1,
    ...Object.values(result?.failureReasons ?? {}),
  )

  const metrics = result
    ? [
        ['Total payments', result.totalPayments],
        ['Successful payments', result.successfulPayments],
        ['Failed payments', result.failedPayments],
        ['Pending payments', result.pendingPayments],
        ['Unresolved failures', result.unresolvedPayments],
        ['Duration', `${execution.durationMs} ms`],
      ]
    : []

  return (
    <div style={{ display: 'grid', gap: 24, marginTop: 24 }}>
      <div className="content-card">
        <div className="card-heading">
          <div>
            <h3>{execution.title}</h3>
            <p>{execution.executionId}</p>
          </div>
          <span className="draft-status">
            {execution.status}
          </span>
        </div>

        <p className="workflow-draft-text">
          {execution.instruction}
        </p>

        <div className="draft-disclaimer">
          {execution.message}
        </div>

        <div style={{ marginTop: 20 }}>
          <strong>Policy: {execution.policy.decision}</strong>
          <p style={{ marginTop: 8 }}>
            {execution.policy.reason}
          </p>
        </div>

        <div style={{ marginTop: 20 }}>
          <strong>
            {execution.completedSteps} of {execution.totalSteps}
            {' steps completed'}
          </strong>

          <progress
            value={execution.completedSteps}
            max={Math.max(1, execution.totalSteps)}
            style={{
              display: 'block',
              width: '100%',
              height: 12,
              marginTop: 12,
              accentColor: '#7357e8',
            }}
          />
        </div>
      </div>

      {result && (
        <>
          <div className="content-card">
            <div className="card-heading">
              <div>
                <h3>Payment intelligence</h3>
                <p>Results retrieved from the database</p>
              </div>
            </div>

            <div
              className="metrics-grid"
              style={{ marginTop: 20 }}
            >
              {metrics.map(([label, value]) => (
                <div className="metric-card" key={label}>
                  <div className="metric-top">
                    <span>{label}</span>
                  </div>
                  <strong>{value}</strong>
                </div>
              ))}
            </div>

            <div style={{ marginTop: 24 }}>
              <h3>Payment amounts by currency</h3>

              {Object.entries(result.amountsByCurrency).map(
                ([currency, amount]) => (
                  <div
                    key={currency}
                    style={{ marginTop: 12 }}
                  >
                    <strong style={{ fontSize: 24 }}>
                      {formatAmount(amount, currency)}
                    </strong>
                  </div>
                ),
              )}

              {Object.keys(result.amountsByCurrency).length === 0 && (
                <p>No matching payment amounts.</p>
              )}
            </div>
          </div>

          <div className="content-card">
            <div className="card-heading">
              <div>
                <h3>Failure reason analysis</h3>
                <p>Distribution of failed payment records</p>
              </div>
            </div>

            <div style={{ display: 'grid', gap: 20 }}>
              {Object.entries(result.failureReasons)
                .sort((a, b) => b[1] - a[1])
                .map(([reason, count]) => (
                  <div key={reason}>
                    <div
                      style={{
                        display: 'flex',
                        justifyContent: 'space-between',
                        gap: 12,
                        marginBottom: 8,
                      }}
                    >
                      <span>
                        {reason.replaceAll('_', ' ')}
                      </span>
                      <strong>{count}</strong>
                    </div>

                    <div
                      style={{
                        background: '#eeeaf8',
                        borderRadius: 8,
                        height: 12,
                        overflow: 'hidden',
                      }}
                    >
                      <div
                        style={{
                          width: `${count / maxFailureCount * 100}%`,
                          height: '100%',
                          background: '#7357e8',
                          borderRadius: 8,
                        }}
                      />
                    </div>
                  </div>
                ))}

              {Object.keys(result.failureReasons).length === 0 && (
                <p>No payment failures found.</p>
              )}
            </div>
          </div>

          <div className="content-card">
            <div className="card-heading">
              <div>
                <h3>Payment records</h3>
                <p>{result.payments.length} matching records</p>
              </div>
            </div>

            <div style={{ overflowX: 'auto' }}>
              <table
                style={{
                  width: '100%',
                  borderCollapse: 'collapse',
                  textAlign: 'left',
                  fontSize: 13,
                }}
              >
                <thead>
                  <tr style={{ background: '#f5f3fb' }}>
                    {[
                      'Reference',
                      'Amount',
                      'Status',
                      'Failure reason',
                      'Team',
                      'Resolved',
                    ].map((heading) => (
                      <th
                        key={heading}
                        style={{ padding: 12 }}
                      >
                        {heading}
                      </th>
                    ))}
                  </tr>
                </thead>

                <tbody>
                  {result.payments.map((payment) => (
                    <tr
                      key={payment.id}
                      style={{
                        borderBottom: '1px solid #e9e7ef',
                      }}
                    >
                      <td style={{ padding: 12 }}>
                        {payment.paymentReference}
                      </td>
                      <td style={{ padding: 12 }}>
                        {formatAmount(
                          payment.amount,
                          payment.currency,
                        )}
                      </td>
                      <td style={{ padding: 12 }}>
                        {payment.paymentStatus}
                      </td>
                      <td style={{ padding: 12 }}>
                        {payment.failureReason?.replaceAll('_', ' ') ?? '-'}
                      </td>
                      <td style={{ padding: 12 }}>
                        {payment.assignedTeam ?? 'Unassigned'}
                      </td>
                      <td style={{ padding: 12 }}>
                        {payment.resolved ? 'Yes' : 'No'}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>

              {result.payments.length === 0 && (
                <p style={{ padding: 16 }}>
                  No matching payments found.
                </p>
              )}
            </div>
          </div>

          <div className="content-card">
            <div className="card-heading">
              <div>
                <h3>Finance follow-ups</h3>
                <p>
                  {result.followUpPayments.length}
                  {' unresolved failed payments'}
                </p>
              </div>
            </div>

            <div className="process-list">
              {result.followUpPayments.map((payment) => (
                <div
                  className="process-item"
                  key={payment.id}
                >
                  <span className="process-number">!</span>

                  <div style={{ flex: 1 }}>
                    <strong>{payment.paymentReference}</strong>
                    <small>
                      {payment.failureReason?.replaceAll('_', ' ') ?? 'Unknown reason'}
                    </small>
                    <small>
                      {formatAmount(payment.amount, payment.currency)}
                      {' | '}
                      {payment.assignedTeam ?? 'Unassigned'}
                    </small>
                  </div>
                </div>
              ))}

              {result.followUpPayments.length === 0 && (
                <p>No unresolved failed payments found.</p>
              )}
            </div>
          </div>

          {result.report && (
            <div className="content-card">
              <div className="card-heading">
                <div>
                  <h3>Generated business report</h3>
                  <p>Prepared by the workflow execution engine</p>
                </div>
              </div>

              <pre
                style={{
                  whiteSpace: 'pre-wrap',
                  overflowWrap: 'anywhere',
                  background: '#f6f5fa',
                  padding: 20,
                  borderRadius: 12,
                  lineHeight: 1.8,
                  fontSize: 13,
                }}
              >
                {result.report}
              </pre>
            </div>
          )}
        </>
      )}

      <div className="content-card">
        <div className="card-heading">
          <div>
            <h3>Execution timeline</h3>
            <p>Actual step outcomes returned by the backend</p>
          </div>
        </div>

        <div className="process-list">
          {execution.steps.map((step) => (
            <div
              className="process-item"
              key={step.stepNumber}
            >
              <span
                className="process-number"
                style={{
                  color:
                    step.status === 'COMPLETED'
                      ? '#15803d'
                      : step.status === 'FAILED'
                        ? '#dc2626'
                        : '#64748b',
                }}
              >
                {String(step.stepNumber).padStart(2, '0')}
              </span>

              <div style={{ flex: 1 }}>
                <strong>{step.title}</strong>
                <small>{step.description}</small>
                <small>Status: {step.status}</small>
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  )
}

export default ExecutionResults
