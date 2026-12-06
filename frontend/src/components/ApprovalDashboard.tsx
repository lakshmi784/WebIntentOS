import { useCallback, useEffect, useState } from "react";

import {
  getApprovals,
  getApprovalSummary,
  reviewApproval,
  executeApprovedWorkflow,
} from "../services/approvalApi";

import type {
  ApprovalResponse,
  ApprovalStatus,
  ApprovalSummaryResponse,
} from "../types/approval";

import type { UserProfile } from "../types/auth";

import "./ApprovalDashboard.css";

interface Props {
  user: UserProfile;
}

type StatusFilter = "ALL" | ApprovalStatus | "EXECUTED";

function displayStatus(approval: ApprovalResponse) {
  return approval.executedAt ? "EXECUTED" : approval.status;
}

function formatDate(value: string | null) {
  return value ? new Date(value).toLocaleString("en-IN") : "-";
}

export default function ApprovalDashboard({ user }: Props) {
  const [approvals, setApprovals] = useState<ApprovalResponse[]>([]);
  const [summary, setSummary] = useState<ApprovalSummaryResponse | null>(null);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [search, setSearch] = useState("");
  const [filter, setFilter] = useState<StatusFilter>("ALL");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [reviewComment, setReviewComment] = useState("");
  const [reviewBusy, setReviewBusy] = useState(false);
  const [reviewMessage, setReviewMessage] = useState("");
  const [reviewError, setReviewError] = useState("");

  const selected = approvals.find(
    (item) => item.approvalId === selectedId
  );

  const loadApprovals = useCallback(async () => {
    setLoading(true);
    setError("");

    try {
      const [records, statistics] = await Promise.all([
        getApprovals(),
        getApprovalSummary(),
      ]);

      setApprovals(records);
      setSummary(statistics);
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : "Unable to load approval requests."
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadApprovals();
  }, [loadApprovals]);

  const isReviewer =
    user.role === "MANAGER" ||
    user.role === "ADMIN";

  const canReview =
    Boolean(selected) &&
    isReviewer &&
    selected?.status === "PENDING" &&
    selected.requestedById !== user.userId &&
    !selected.executedAt;

  const canApprove =
    canReview &&
    Boolean(selected?.paymentScope.length) &&
    selected?.targetTeam === "Finance Team";

  const canExecuteApproved =
    selected?.status === "APPROVED" &&
    selected.requestedById === user.userId &&
    selected.reviewedById !== null &&
    selected.reviewedById !== user.userId &&
    Boolean(selected.reviewedAt) &&
    selected.paymentScope.length > 0 &&
    selected.targetTeam === "Finance Team" &&
    !selected.executedAt &&
    selected.executedBy === null;

  async function handleApprovedExecution() {
    if (
      !selected ||
      !canExecuteApproved ||
      reviewBusy ||
      loading ||
      error
    ) {
      return;
    }

    const confirmed = window.confirm(
      `Execute approval #${selected.approvalId}?\n\n` +
      `Payment records: ${selected.paymentScope.length}\n` +
      `Target team: ${selected.targetTeam}\n\n` +
      "This operation will update the recorded payment assignments."
    );

    if (!confirmed) {
      return;
    }

    setReviewBusy(true);
    setReviewError("");
    setReviewMessage("");

    try {
      const result = await executeApprovedWorkflow(
        selected.approvalId
      );

      setApprovals((previous) =>
        previous.map((item) =>
          item.approvalId === result.approvalId
            ? {
                ...item,
                executedAt: result.executedAt,
                executedBy: result.executedBy,
              }
            : item
        )
      );

      setReviewMessage(
        `Execution completed successfully. ` +
        `${result.updatedPayments} payment records ` +
        `assigned to ${result.targetTeam}.`
      );
    } catch (err) {
      setReviewError(
        err instanceof Error
          ? err.message
          : "Unable to execute the approved workflow."
      );
    } finally {
      await loadApprovals();
      setReviewBusy(false);
    }
  }

  function openApproval(approvalId: number) {
    setSelectedId(approvalId);
    setReviewComment("");
    setReviewMessage("");
    setReviewError("");
  }

  async function handleReview(
    decision: "APPROVED" | "REJECTED"
  ) {
    if (!selected || !canReview || reviewBusy || loading) {
      return;
    }

    if (decision === "APPROVED" && !canApprove) {
      setReviewError(
        "This request does not have a valid payment scope."
      );
      return;
    }

    const comment = reviewComment.trim();

    if (!comment || comment.length > 2000) {
      setReviewError(
        "Enter a review comment between 1 and 2000 characters."
      );
      return;
    }

    const confirmed = window.confirm(
      `${decision === "APPROVED" ? "Approve" : "Reject"} ` +
      `approval #${selected.approvalId}?\n\n` +
      `Payment records: ${selected.paymentScope.length}\n` +
      `Target team: ${selected.targetTeam ?? "Not specified"}\n\n` +
      "This decision cannot be changed through this dashboard."
    );

    if (!confirmed) {
      return;
    }

    setReviewBusy(true);
    setReviewError("");
    setReviewMessage("");

    try {
      const updated = await reviewApproval(
        selected.approvalId,
        {
          decision,
          comment,
        }
      );

      setApprovals((previous) =>
        previous.map((item) =>
          item.approvalId === updated.approvalId
            ? updated
            : item
        )
      );

      setReviewComment("");

      setReviewMessage(
        `Approval #${updated.approvalId} was ` +
        `${updated.status.toLowerCase()} successfully.`
      );
    } catch (err) {
      setReviewError(
        err instanceof Error
          ? err.message
          : "Unable to submit the approval decision."
      );
    } finally {
      await loadApprovals();
      setReviewBusy(false);
    }
  }

  const visibleApprovals = approvals.filter((item) => {
    const query = search.trim().toLowerCase();

    const matchesSearch = [
      item.approvalId,
      item.workflowTitle,
      item.instruction,
      item.requestedByName,
      item.targetTeam,
    ]
      .join(" ")
      .toLowerCase()
      .includes(query);

    const matchesStatus =
      filter === "ALL" ||
      (filter === "EXECUTED"
        ? Boolean(item.executedAt)
        : item.status === filter);

    return matchesSearch && matchesStatus;
  });

  const metrics = [
    {
      label: "Total requests",
      value: summary?.totalRequests,
      color: "purple",
    },
    {
      label: "Pending review",
      value: summary?.pendingRequests,
      color: "orange",
    },
    {
      label: "Approved",
      value: summary?.approvedRequests,
      color: "green",
    },
    {
      label: "Rejected",
      value: summary?.rejectedRequests,
      color: "red",
    },
  ];

  return (
    <section className="approval-dashboard">
      <header className="approval-heading">
        <div>
          <span className="approval-eyebrow">
            GOVERNANCE & CONTROL
          </span>

          <h1>Approval Center</h1>

          <p>
            Review and monitor sensitive business operations.
          </p>
        </div>

        <button
          className="approval-refresh"
          disabled={loading || reviewBusy}
          onClick={() => void loadApprovals()}
        >
          {loading ? "Refreshing..." : "Refresh"}
        </button>
      </header>

      <div className="approval-access">
        <strong>{user.role} ACCESS</strong>

        <span>
          {user.role === "EMPLOYEE"
            ? "You can view your own approval requests."
            : "You can review approval requests across the system."}
        </span>
      </div>

      {error && (
        <div className="approval-error" role="alert">
          {error}
        </div>
      )}

      <div className="approval-metrics">
        {metrics.map((metric) => (
          <article
            className={`approval-metric ${metric.color}`}
            key={metric.label}
          >
            <span>{metric.label}</span>
            <strong>{metric.value ?? "-"}</strong>
          </article>
        ))}
      </div>

      <div className="approval-panel">
        <div className="approval-panel-header">
          <div>
            <h2>Approval requests</h2>
            <p>Latest requests available to your account.</p>
          </div>
        </div>

        <div className="approval-toolbar">
          <input
            type="search"
            aria-label="Search approval requests"
            placeholder="Search requests, teams or users..."
            value={search}
            onChange={(event) => setSearch(event.target.value)}
          />

          <select
            aria-label="Filter approval status"
            value={filter}
            onChange={(event) =>
              setFilter(event.target.value as StatusFilter)
            }
          >
            <option value="ALL">All statuses</option>
            <option value="PENDING">Pending</option>
            <option value="APPROVED">Approved</option>
            <option value="REJECTED">Rejected</option>
            <option value="EXECUTED">Executed</option>
          </select>
        </div>

        {loading ? (
          <div className="approval-empty">
            Loading approval requests...
          </div>
        ) : visibleApprovals.length === 0 ? (
          <div className="approval-empty">
            No matching approval requests.
          </div>
        ) : (
          <div className="approval-table-wrapper">
            <table className="approval-table">
              <thead>
                <tr>
                  <th>Request</th>
                  <th>Requested by</th>
                  <th>Risk</th>
                  <th>Status</th>
                  <th>Requested at</th>
                  <th>Action</th>
                </tr>
              </thead>

              <tbody>
                {visibleApprovals.map((item) => (
                  <tr key={item.approvalId}>
                    <td>
                      <strong>{item.workflowTitle}</strong>
                      <small>Approval #{item.approvalId}</small>
                    </td>

                    <td>{item.requestedByName}</td>

                    <td>
                      <span className="approval-risk">
                        {item.riskLevel}
                      </span>
                    </td>

                    <td>
                      <span
                        className={`approval-status ${displayStatus(item).toLowerCase()}`}
                      >
                        {displayStatus(item)}
                      </span>
                    </td>

                    <td>{formatDate(item.requestedAt)}</td>

                    <td>
                      <button
                        className="approval-view" disabled={reviewBusy}
                        onClick={() =>
                          openApproval(item.approvalId)
                        }
                      >
                        View details
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        <div className="approval-table-footer">
          Showing {visibleApprovals.length} of {approvals.length}
          {" "}loaded requests
        </div>
      </div>

      {selected && (
        <article className="approval-panel approval-details">
          <div className="approval-panel-header">
            <div>
              <h2>Approval #{selected.approvalId}</h2>
              <p>{selected.workflowTitle}</p>
            </div>

            <button
              className="approval-view" disabled={reviewBusy}
              onClick={() => setSelectedId(null)}
            >
              Close
            </button>
          </div>

          <div className="approval-detail-grid">
            {[
              ["Instruction", selected.instruction],
              ["Status", displayStatus(selected)],
              ["Risk level", selected.riskLevel],
              ["Target team", selected.targetTeam ?? "-"],
              ["Requested by", selected.requestedByName],
              ["Reviewed by", selected.reviewedByName ?? "-"],
              ["Requested at", formatDate(selected.requestedAt)],
              ["Reviewed at", formatDate(selected.reviewedAt)],
              ["Executed at", formatDate(selected.executedAt)],
              ["Executed by", selected.executedBy ?? "-"],
            ].map(([label, value]) => (
              <div key={label}>
                <span>{label}</span>
                <strong>{value}</strong>
              </div>
            ))}
          </div>

          <div className="approval-note">
            <h3>Request reason</h3>
            <p>{selected.requestReason}</p>
          </div>

          {selected.reviewComment && (
            <div className="approval-note">
              <h3>Review comment</h3>
              <p>{selected.reviewComment}</p>
            </div>
          )}

          <div className="approval-scope">
  <div className="approval-scope-heading">
    <div>
      <h3>Payment action scope</h3>
      <p>
        Original payment snapshot captured when this
        approval was requested.
      </p>
    </div>

    <span className="approval-scope-count">
      {selected.paymentScope.length} records
    </span>
  </div>

  {selected.paymentScope.length === 0 ? (
    <div className="approval-scope-warning">
      This legacy request has no recorded payment
      scope and cannot be executed.
    </div>
  ) : (
    <>
      <div className="approval-scope-summary">
        <div className="approval-scope-stat">
          <span>Payment records</span>
          <strong>{selected.paymentScope.length}</strong>
        </div>

        <div className="approval-scope-stat">
          <span>Target team</span>
          <strong>{selected.targetTeam ?? "-"}</strong>
        </div>

        {Array.from(
          new Set(
            selected.paymentScope.map(
              (payment) => payment.currency
            )
          )
        ).map((currency) => (
          <div
            className="approval-scope-stat"
            key={currency}
          >
            <span>Total amount ({currency})</span>

            <strong>
              {selected.paymentScope
                .filter(
                  (payment) =>
                    payment.currency === currency
                )
                .reduce(
                  (total, payment) =>
                    total + payment.amount,
                  0
                )
                .toLocaleString("en-IN", {
                  style: "currency",
                  currency,
                })}
            </strong>
          </div>
        ))}
      </div>

      <div className="approval-table-wrapper">
        <table className="approval-table approval-scope-table">
          <thead>
            <tr>
              <th>Payment reference</th>
              <th>Amount</th>
              <th>Status at request</th>
              <th>Failure reason</th>
              <th>Team at request</th>
              <th>Resolution at request</th>
              <th>Created at</th>
            </tr>
          </thead>

          <tbody>
            {selected.paymentScope.map((payment) => (
              <tr key={payment.paymentId}>
                <td>
                  <strong>
                    {payment.paymentReference}
                  </strong>
                  <small>ID: {payment.paymentId}</small>
                </td>

                <td>
                  {payment.amount.toLocaleString(
                    "en-IN",
                    {
                      style: "currency",
                      currency: payment.currency,
                    }
                  )}
                </td>

                <td>
                  <span
                    className={
                      payment.paymentStatus === "FAILED"
                        ? "approval-status rejected"
                        : "approval-status pending"
                    }
                  >
                    {payment.paymentStatus}
                  </span>
                </td>

                <td>
                  {payment.failureReason ?? "-"}
                </td>

                <td>
                  {payment.assignedTeam?.trim() ||
                    "Unassigned"}
                </td>

                <td>
                  <span
                    className={
                      payment.resolved
                        ? "approval-status approved"
                        : "approval-status pending"
                    }
                  >
                    {payment.resolved
                      ? "Resolved"
                      : "Unresolved"}
                  </span>
                </td>

                <td>
                  {formatDate(payment.createdAt)}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <div className="approval-scope-footer">
        {selected.executedAt ? (
          <div className="approval-scope-success">
            Approved payment assignment completed on{" "}
            {formatDate(selected.executedAt)}.
            The table above shows the original
            approval snapshot, not live payment data.
          </div>
        ) : selected.status === "REJECTED" ? (
          <div className="approval-scope-warning">
            This request was rejected and cannot
            be executed.
          </div>
        ) : (
          <div className="approval-scope-info">
            Execution is restricted to the recorded
            payment scope. The backend must validate
            the records again before making changes.
          </div>
        )}
      </div>
    </>
  )}
</div>

          {reviewMessage && (
            <div
              className="approval-review-success"
              role="status"
            >
              {reviewMessage}
            </div>
          )}

          {reviewError && (
            <div
              className="approval-review-error"
              role="alert"
            >
              {reviewError}
            </div>
          )}

          {selected.status === "APPROVED" &&
            !selected.executedAt && (
              <div className="approval-review-panel">
                <h3>Approved workflow execution</h3>

                {canExecuteApproved ? (
                  <>
                    <div className="approval-scope-success">
                      Independent approval received.
                      This workflow is ready for execution.
                    </div>

                    <p>
                      Execute the approved assignment of{" "}
                      {selected.paymentScope.length} payment
                      records to {selected.targetTeam}.
                      The backend will validate the recorded
                      scope before updating any records.
                    </p>

                    <div className="approval-review-actions">
                      <button
                        type="button"
                        className="approval-execute-button"
                        disabled={
                          reviewBusy ||
                          loading ||
                          Boolean(error)
                        }
                        onClick={() =>
                          void handleApprovedExecution()
                        }
                      >
                        {reviewBusy
                          ? "Executing workflow..."
                          : "Execute approved workflow"}
                      </button>
                    </div>
                  </>
                ) : (
                  <div className="approval-scope-warning">
                    {selected.requestedById !== user.userId
                      ? "Only the original requester can execute this approved workflow."
                      : "This approval does not meet the execution requirements."}
                  </div>
                )}
              </div>
            )}

          {selected.executedAt && (
            <div className="approval-review-panel">
              <h3>Execution completed</h3>

              <div className="approval-scope-success">
                This approved workflow has already been
                executed. Repeated execution is not allowed.
              </div>

              <p>
                Executed at: {formatDate(selected.executedAt)}
              </p>

              <p>
                Executed by user ID: {selected.executedBy}
              </p>
            </div>
          )}

          {selected.status === "PENDING" && (
            <div className="approval-review-panel">
              <h3>Review decision</h3>

              {canReview ? (
                <>
                  <p>
                    Review the recorded payment scope
                    before submitting your decision.
                    Approval does not execute the workflow.
                  </p>

                  {!canApprove && (
                    <div className="approval-scope-warning">
                      This request cannot be approved
                      because it has no valid payment
                      assignment scope. You may reject it.
                    </div>
                  )}

                  <label htmlFor="review-comment">
                    Review comment (required)
                  </label>

                  <textarea
                    id="review-comment"
                    value={reviewComment}
                    onChange={(event) =>
                      setReviewComment(event.target.value)
                    }
                    placeholder="Explain the reason for your decision..."
                    maxLength={2000}
                    rows={4}
                    disabled={reviewBusy || loading}
                  />

                  <div className="approval-review-counter">
                    {reviewComment.length}/2000 characters
                  </div>

                  <div className="approval-review-actions">
                    <button
                      type="button"
                      className="approval-approve-button"
                      disabled={
                        !canApprove ||
                        reviewBusy ||
                        loading ||
                        !reviewComment.trim()
                      }
                      onClick={() =>
                        void handleReview("APPROVED")
                      }
                    >
                      {reviewBusy
                        ? "Processing..."
                        : "Approve request"}
                    </button>

                    <button
                      type="button"
                      className="approval-reject-button"
                      disabled={
                        reviewBusy ||
                        loading ||
                        !reviewComment.trim()
                      }
                      onClick={() =>
                        void handleReview("REJECTED")
                      }
                    >
                      {reviewBusy
                        ? "Processing..."
                        : "Reject request"}
                    </button>
                  </div>
                </>
              ) : (
                <div className="approval-scope-info">
                  {selected.requestedById === user.userId
                    ? "You cannot review your own approval request. An independent manager or administrator must review it."
                    : "Only authorized managers and administrators can review this request."}
                </div>
              )}
            </div>
          )}

        </article>
      )}
    </section>
  );
}
