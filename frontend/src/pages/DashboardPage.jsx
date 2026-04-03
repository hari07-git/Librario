import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import api from "../services/api";
import { useAuth } from "../context/AuthContext";

export default function DashboardPage() {
  const { auth } = useAuth();
  const [stats, setStats] = useState({ books: 0, members: 0, borrowings: 0, plans: 0, approvals: 0 });
  const [membershipOverview, setMembershipOverview] = useState({ activeMembership: null, latestPurchaseRequest: null });
  const [alerts, setAlerts] = useState([]);
  const [notifications, setNotifications] = useState([]);

  const isMember = auth.roles.includes("ROLE_MEMBER");
  const isAdmin = auth.roles.includes("ROLE_ADMIN");
  const hasLibrarianAccess = auth.roles.some((role) => ["ROLE_ADMIN", "ROLE_LIBRARIAN"].includes(role));

  useEffect(() => {
    Promise.all([
      api.get("/books"),
      api.get("/members").catch(() => ({ data: [] })),
      api.get("/borrow-records/active").catch(() => ({ data: [] })),
      api.get("/plans").catch(() => ({ data: [] })),
      api.get("/users/pending-approvals").catch(() => ({ data: [] })),
      api.get("/books/alerts").catch(() => ({ data: [] })),
      api.get("/notifications/me").catch(() => ({ data: [] }))
    ]).then(([books, members, borrowings, plans, approvals, alertsResponse, notificationsResponse]) => {
      setStats({
        books: books.data.length,
        members: members.data.length,
        borrowings: borrowings.data.length,
        plans: plans.data.length,
        approvals: approvals.data.length
      });
      setAlerts(alertsResponse.data);
      setNotifications(notificationsResponse.data);
    });

    if (isMember) {
      api.get("/membership-purchases/me")
        .then(({ data }) => setMembershipOverview(data))
        .catch(() => setMembershipOverview({ activeMembership: null, latestPurchaseRequest: null }));
    }
  }, [isMember]);

  const memberStatusLabel = membershipOverview.activeMembership
    ? `Approved · ${membershipOverview.activeMembership.membershipPlan.name}`
    : membershipOverview.latestPurchaseRequest?.status === "PENDING"
      ? "Payment submitted · waiting for admin"
      : "No membership yet";

  return (
    <div className="dashboard-stack">
      <section className="panel hero-panel">
        <div>
          <p className="eyebrow">Operations Snapshot</p>
          <h2>Keep shelves moving and memberships current.</h2>
          <p className="hero-copy">
            {isMember
              ? "Browse the catalog freely, then buy membership only when you want to borrow books from the library."
              : "Milestone 1 and 2 features are grouped here for daily librarian workflows: catalog maintenance, member onboarding, issue-return handling, and plan administration."}
          </p>
        </div>
        <div className="hero-metrics">
          <div>
            <span>{isMember ? "Books You Can Browse" : "Catalog Coverage"}</span>
            <strong>{stats.books}</strong>
          </div>
          <div>
            <span>{isMember ? "Membership Status" : isAdmin ? "Pending Approvals" : "Live Borrowers"}</span>
            <strong>{isMember ? memberStatusLabel : isAdmin ? stats.approvals : stats.members}</strong>
          </div>
        </div>
      </section>
      {hasLibrarianAccess && (
        <section className="panel reveal-up delay-1">
          <div className="toolbar">
            <div>
              <p className="eyebrow">Quick Actions</p>
              <h2>Staff shortcuts</h2>
            </div>
          </div>
          <div className="quick-action-row">
            <Link className="inline-cta" to="/app/books/new">Add Book</Link>
            <Link className="inline-cta" to="/app/members/new">Add Member</Link>
            {isAdmin && <Link className="inline-cta" to="/app/plans">Edit Plans</Link>}
            <Link className="inline-cta" to="/app/borrow">Issue / Return</Link>
          </div>
        </section>
      )}
      <section className="cards">
        <article className="panel stat-card accent-teal">
          <span>Books</span>
          <strong>{stats.books}</strong>
        </article>
        <article className="panel stat-card accent-amber">
          <span>{isMember ? "Plans Available" : "Members"}</span>
          <strong>{isMember ? stats.plans : stats.members}</strong>
        </article>
        <article className="panel stat-card accent-red">
          <span>{isMember ? "My Next Step" : "Active Loans"}</span>
          <strong>{isMember ? (membershipOverview.activeMembership ? "Borrow" : "Join") : stats.borrowings}</strong>
        </article>
        <article className="panel stat-card accent-navy">
          <span>{isAdmin ? "Approvals" : "Plans"}</span>
          <strong>{isAdmin ? stats.approvals : stats.plans}</strong>
        </article>
      </section>
      <section className="dashboard-grid">
        <article className="panel insight-card">
          <p className="eyebrow">Milestone 1</p>
          <h3>Identity and Catalog</h3>
          <p>Use the Books section for searchable inventory, availability, and role-based maintenance.</p>
        </article>
        <article className="panel insight-card">
          <p className="eyebrow">{isMember ? "Member Flow" : "Milestone 2"}</p>
          <h3>{isMember ? "Borrow When You Need It" : "Membership and Circulation"}</h3>
          {isMember ? (
            <>
              <p>Browse books without restrictions. Buy a membership only when you decide to borrow, then wait for admin approval.</p>
              {!membershipOverview.activeMembership && (
                <Link className="inline-cta" to="/app/membership">Open Buy Membership</Link>
              )}
            </>
          ) : (
            <p>Members, plans, and issue-return workflows are organized for front-desk operations.</p>
          )}
        </article>
        <article className="panel insight-card">
          <p className="eyebrow">Milestone 3</p>
          <h3>Alerts and Notifications</h3>
          <p>
            {hasLibrarianAccess
              ? `${alerts.length} active admin alerts and ${notifications.filter((item) => !item.read).length} unread notifications are available.`
              : `${notifications.filter((item) => !item.read).length} unread notifications are waiting in your notification center.`}
          </p>
          <Link className="inline-cta" to="/app/notifications">Open Notifications</Link>
        </article>
      </section>
    </div>
  );
}
