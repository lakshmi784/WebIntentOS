import { useEffect, useState } from "react";
import { authenticatedFetch } from "../services/authenticatedFetch";

interface DashboardSummary {
  totalWorkflows: number;
  successfulExecutions: number;
  failedExecutions: number;
  pendingApprovals: number;
  completedApprovals: number;
  totalAuditEvents: number;
  role: string;
}

export default function OverviewMetrics() {
  const [data, setData] = useState<DashboardSummary | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [refreshKey, setRefreshKey] = useState(0);

  useEffect(() => {
    let cancelled = false;

    async function loadDashboard() {
      setLoading(true);
      setError("");

      try {
        const response = await authenticatedFetch(
          "/api/dashboard/summary",
          { method: "GET" }
        );

        if (!response.ok) {
          throw new Error(
            `Dashboard request failed (${response.status})`
          );
        }

        const summary: DashboardSummary = await response.json();

        if (!cancelled) {
          setData(summary);
        }
      } catch (error) {
        if (!cancelled) {
          setData(null);
          setError(
            error instanceof Error
              ? error.message
              : "Unable to load dashboard statistics."
          );
        }
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    }

    void loadDashboard();

    return () => {
      cancelled = true;
    };
  }, [refreshKey]);

  const metrics = [
    {
      label: "Workflows created",
      value: data?.totalWorkflows,
      icon: "W",
      color: "purple",
      description: "Persistent workflow plans",
    },
    {
      label: "Pending approvals",
      value: data?.pendingApprovals,
      icon: "...",
      color: "orange",
      description: "Awaiting independent review",
    },
    {
      label: "Successful executions",
      value: data?.successfulExecutions,
      icon: "+",
      color: "green",
      description: "Completed execution history records",
    },
    {
      label: "Failed executions",
      value: data?.failedExecutions,
      icon: "!",
      color: "red",
      description: "Failed execution history records",
    },
    {
      label: "Completed approvals",
      value: data?.completedApprovals,
      icon: "A",
      color: "green",
      description: "Approved actions already executed",
    },
    {
      label: "Security audit events",
      value: data?.totalAuditEvents,
      icon: "S",
      color: "purple",
      description: "Persistent accountability records",
    },
  ];

  return (
    <section className="overview-section">
      <div className="section-title-row">
        <div>
          <div className="section-kicker">
            WORKSPACE OVERVIEW
          </div>
          <h2>At a glance</h2>
          <p className="data-note">
            {data?.role === "ADMIN"
              ? "Organization-wide statistics"
              : data?.role === "MANAGER"
                ? "Personal activity and organization approvals"
                : "Personal workspace statistics"}
          </p>
        </div>

        <button
          type="button"
          className="text-button"
          disabled={loading}
          onClick={() => setRefreshKey((value) => value + 1)}
        >
          {loading ? "Loading..." : "Refresh metrics"}
        </button>
      </div>

      {error && (
        <div className="notice-message" role="alert">
          {error}
        </div>
      )}

      <div
        className="metrics-grid"
        style={{
          gridTemplateColumns:
            "repeat(auto-fit, minmax(180px, 1fr))",
        }}
        aria-busy={loading}
      >
        {metrics.map((metric) => (
          <div className="metric-card" key={metric.label}>
            <div className="metric-top">
              <span>{metric.label}</span>
              <span className={`metric-icon ${metric.color}`}>
                {metric.icon}
              </span>
            </div>

            <strong>{loading ? "..." : metric.value ?? "-"}</strong>

            <small>{metric.description}</small>
          </div>
        ))}
      </div>
    </section>
  );
}
