import { useEffect, useState } from "react";
import api from "../services/api";
import { useAuth } from "../context/AuthContext";
import { useNavigate } from "react-router-dom";

export default function NotificationsPage() {
  const { auth } = useAuth();
  const navigate = useNavigate();
  const [notifications, setNotifications] = useState([]);
  const [alerts, setAlerts] = useState([]);
  const [typeFilter, setTypeFilter] = useState("ALL");
  const isStaff = auth.roles.some((role) => ["ROLE_ADMIN", "ROLE_LIBRARIAN"].includes(role));

  async function loadPage() {
    const requests = [api.get("/notifications/me")];
    if (isStaff) {
      requests.push(api.get("/books/alerts"));
    }
    const [notificationsResponse, alertsResponse] = await Promise.all(requests);
    setNotifications(notificationsResponse.data);
    setAlerts(alertsResponse?.data || []);
  }

  useEffect(() => {
    loadPage();
  }, []);

  async function markRead(id) {
    await api.post(`/notifications/${id}/read`);
    loadPage();
  }

  async function markAllRead() {
    await api.post("/notifications/read-all");
    loadPage();
  }

  async function toggleDamage(bookId, damaged) {
    await api.post(`/books/${bookId}/${damaged ? "restore" : "damage"}`);
    loadPage();
  }

  const types = Array.from(new Set(notifications.map((n) => n.type).filter(Boolean))).sort();
  const visibleNotifications = notifications.filter((n) => typeFilter === "ALL" || n.type === typeFilter);

  return (
    <div className="members-stack">
      {isStaff && (
        <section className="panel reveal-up">
          <div className="toolbar">
            <div>
              <p className="eyebrow">Admin Alerts</p>
              <h2>Low stock and damaged books</h2>
            </div>
            <button onClick={loadPage}>Refresh</button>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Book</th>
                  <th>Alert</th>
                  <th>Available</th>
                  <th>Threshold</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {alerts.length ? alerts.map((alert) => (
                  <tr key={`${alert.alertType}-${alert.id}`}>
                    <td>{alert.title}</td>
                    <td>{alert.alertType === "DAMAGED" ? "Damaged report" : "Low stock"}</td>
                    <td>{alert.availableCopies}/{alert.totalCopies}</td>
                    <td>{alert.lowStockThreshold}</td>
                    <td>
                      <button
                        className={alert.damaged ? "secondary-button" : ""}
                        onClick={() => toggleDamage(alert.id, alert.damaged)}
                      >
                        {alert.damaged ? "Mark Restored" : "Mark Damaged"}
                      </button>
                    </td>
                  </tr>
                )) : (
                  <tr>
                    <td colSpan="5">No current admin alerts.</td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </section>
      )}

      <section className="panel reveal-up delay-1">
        <div className="toolbar">
          <div>
            <p className="eyebrow">Notification Center</p>
            <h2>Recent updates</h2>
          </div>
          <div className="toolbar-inline">
            <button className="secondary-button" onClick={markAllRead}>Mark all read</button>
            <button onClick={loadPage}>Refresh</button>
          </div>
        </div>
        <div className="filter-chips">
          <button className={`payment-chip ${typeFilter === "ALL" ? "active" : ""}`} onClick={() => setTypeFilter("ALL")}>All</button>
          {types.map((t) => (
            <button key={t} className={`payment-chip ${typeFilter === t ? "active" : ""}`} onClick={() => setTypeFilter(t)}>
              {t}
            </button>
          ))}
        </div>
        <div className="notification-list">
          {visibleNotifications.length ? visibleNotifications.map((notification) => (
            <article
              key={notification.id}
              className={`notification-card ${notification.read ? "notification-card-read" : ""}`}
            >
              <div>
                <p className="eyebrow">{new Date(notification.createdAt).toLocaleString()}</p>
                <h3>{notification.title}</h3>
                <p className="auth-copy">{notification.message}</p>
              </div>
              <div className="notification-actions">
                {notification.linkPath && (
                  <button className="secondary-button" onClick={() => navigate(notification.linkPath)}>
                    Open
                  </button>
                )}
                {!notification.read && (
                  <button className="secondary-button" onClick={() => markRead(notification.id)}>
                    Mark as read
                  </button>
                )}
              </div>
            </article>
          )) : (
            <p className="auth-copy">No notifications yet.</p>
          )}
        </div>
      </section>
    </div>
  );
}
