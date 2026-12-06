import { useEffect, useState } from "react";
import { getAuditEvents } from "../services/auditApi";
import type { AuditEvent } from "../services/auditApi";

export default function RecentActivity() {

  const [events, setEvents] = useState<AuditEvent[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let cancelled = false;

    async function loadActivity() {

      try {
        const response = await getAuditEvents(0, 5);

        if (!cancelled) {
          setEvents(response.events);
        }

      } catch (error) {

        if (!cancelled) {
          setError(
            error instanceof Error
              ? error.message
              : "Unable to load recent activity."
          );
        }

      } finally {

        if (!cancelled) {
          setLoading(false);
        }
      }
    }

    void loadActivity();

    return () => {
      cancelled = true;
    };
  }, []);

  if (loading) {
    return (
      <div className="empty-activity">
        Loading recent activity...
      </div>
    );
  }

  if (error) {
    return (
      <div className="notice-message" role="alert">
        {error}
      </div>
    );
  }

  if (events.length === 0) {
    return (
      <div className="empty-activity">
        <strong>No recorded activity yet</strong>
        <p>New workspace events will appear here.</p>
      </div>
    );
  }

  return (
    <div className="process-list">
      {events.map(event => (
        <div className="process-item" key={event.id}>

          <span className="process-number">
            {event.outcome === "SUCCESS" ? "+" : "!"}
          </span>

          <div style={{ minWidth: 0, flex: 1 }}>

            <strong>
              {event.action.replaceAll("_", " ")}
            </strong>

            <small>
              {event.details}
            </small>

            <small>
              {event.actorRole ?? "Anonymous"}
              {" | "}
              {event.outcome}
              {" | "}
              {new Date(event.createdAt).toLocaleString("en-IN")}
            </small>

          </div>
        </div>
      ))}
    </div>
  );
}
