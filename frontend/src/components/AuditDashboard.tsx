import { useEffect, useState } from "react";
import { getAuditEvents } from "../services/auditApi";
import type { AuditPageResponse } from "../services/auditApi";
import type { UserProfile } from "../types/auth";
import "./AuditDashboard.css";

const actions = [
  "LOGIN_SUCCESS",
  "LOGIN_FAILED",
  "WORKFLOW_CREATED",
  "WORKFLOW_BLOCKED",
  "WORKFLOW_EXECUTED",
  "EXECUTION_FAILED",
  "EXECUTION_BLOCKED",
  "EXECUTION_HELD",
  "APPROVAL_REQUESTED",
  "APPROVAL_GRANTED",
  "APPROVAL_REJECTED",
  "APPROVED_WORKFLOW_EXECUTED",
  "ACCESS_DENIED",
  "APPROVAL_DENIED",
  "EXECUTION_DENIED",
  "EXECUTION_RECORDED",
];

function formatDate(value: string) {
  return new Date(value).toLocaleString("en-IN");
}

export default function AuditDashboard({
  user,
}: {
  user: UserProfile;
}) {
  const [data, setData] =
    useState<AuditPageResponse | null>(null);

  const [page, setPage] = useState(0);
  const [action, setAction] = useState("");
  const [refreshKey, setRefreshKey] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let cancelled = false;

    async function loadEvents() {
      setLoading(true);
      setError("");
      setData(null);

      try {
        const response = await getAuditEvents(
          page,
          20,
          action
        );

        if (!cancelled) {
          setData(response);
        }
      } catch (err) {
        if (!cancelled) {
          setError(
            err instanceof Error
              ? err.message
              : "Unable to load audit history."
          );
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    }

    void loadEvents();

    return () => {
      cancelled = true;
    };
  }, [page, action, refreshKey]);

  const events = data?.events ?? [];

  const successful = events.filter(
    (event) => event.outcome === "SUCCESS"
  ).length;

  const denied = events.filter(
    (event) =>
      event.outcome === "DENIED" ||
      event.outcome === "BLOCKED"
  ).length;

  const failed = events.filter(
    (event) => event.outcome === "FAILED"
  ).length;

  return (
    <section className="security-audit-dashboard">
      <div className="security-audit-header">
        <div>
          <span className="security-audit-eyebrow">
            SECURITY &amp; ACCOUNTABILITY
          </span>

          <h2>Security Audit History</h2>

          <p>
            Persistent records of authentication,
            workflow activity and security decisions.
          </p>
        </div>

        <button
          type="button"
          className="primary-button"
          disabled={loading}
          onClick={() =>
            setRefreshKey((value) => value + 1)
          }
        >
          {loading ? "Loading..." : "Refresh"}
        </button>
      </div>

      <div className="security-audit-access">
        {user.role === "ADMIN"
          ? "Administrator access: all recorded audit events."
          : "Personal access: only events associated with your account."}
      </div>

      <div className="security-audit-metrics">
        <div className="security-audit-metric">
          <span>Total matching events</span>
          <strong>{data?.totalElements ?? "-"}</strong>
          <small>All matching database records</small>
        </div>

        <div className="security-audit-metric audit-green">
          <span>Successful actions</span>
          <strong>{data ? successful : "-"}</strong>
          <small>Current page</small>
        </div>

        <div className="security-audit-metric audit-orange">
          <span>Denied or blocked</span>
          <strong>{data ? denied : "-"}</strong>
          <small>Current page</small>
        </div>

        <div className="security-audit-metric audit-red">
          <span>Failed actions</span>
          <strong>{data ? failed : "-"}</strong>
          <small>Current page</small>
        </div>
      </div>

      <div className="security-audit-panel">
        <div className="security-audit-toolbar">
          <div>
            <h3>Activity records</h3>
            <p>Newest events appear first.</p>
          </div>

          <label className="security-audit-filter">
            Filter by action

            <select
              value={action}
              onChange={(event) => {
                setAction(event.target.value);
                setPage(0);
              }}
            >
              <option value="">All actions</option>

              {actions.map((item) => (
                <option key={item} value={item}>
                  {item.replaceAll("_", " ")}
                </option>
              ))}
            </select>
          </label>
        </div>

        {error && (
          <div
            className="security-audit-error"
            role="alert"
          >
            {error}
          </div>
        )}

        {loading ? (
          <div className="security-audit-empty" role="status">
            Loading persistent audit records...
          </div>
        ) : !error && events.length === 0 ? (
          <div className="security-audit-empty">
            No audit events found for this filter.
          </div>
        ) : !error ? (
          <div className="security-audit-table-wrapper">
            <table className="security-audit-table">
              <thead>
                <tr>
                  <th>Event</th>
                  <th>Actor</th>
                  <th>Outcome</th>
                  <th>Details</th>
                  <th>Recorded at</th>
                </tr>
              </thead>

              <tbody>
                {events.map((event) => (
                  <tr key={event.id}>
                    <td>
                      <strong>
                        {event.action.replaceAll("_", " ")}
                      </strong>
                      <small>Event #{event.id}</small>
                    </td>

                    <td>
                      <strong>
                        {event.actorRole ?? "Anonymous"}
                      </strong>

                      <small>
                        {event.actorUserId === null
                          ? "Unauthenticated"
                          : `User #${event.actorUserId}`}
                      </small>
                    </td>

                    <td>
                      <span
                        className={
                          "security-audit-status " +
                          `audit-${event.outcome.toLowerCase()}`
                        }
                      >
                        {event.outcome}
                      </span>
                    </td>

                    <td>
                      {event.details}

                      {event.workflowId && (
                        <small>
                          Workflow: {event.workflowId}
                        </small>
                      )}

                      {event.approvalId !== null && (
                        <small>
                          Approval #{event.approvalId}
                        </small>
                      )}
                    </td>

                    <td>
                      {formatDate(event.createdAt)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : null}

        <div className="security-audit-footer">
          <span>
            {data
              ? `Page ${data.totalPages === 0 ? 0 : page + 1} of ${data.totalPages}`
              : "Audit history"}
          </span>

          <div className="security-audit-pagination">
            <button
              type="button"
              disabled={page === 0 || loading}
              onClick={() =>
                setPage((value) => Math.max(0, value - 1))
              }
            >
              Previous
            </button>

            <button
              type="button"
              disabled={!data?.hasNext || loading}
              onClick={() =>
                setPage((value) => value + 1)
              }
            >
              Next
            </button>
          </div>
        </div>
      </div>
    </section>
  );
}
