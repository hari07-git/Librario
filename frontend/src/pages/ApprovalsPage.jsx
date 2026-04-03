import { useEffect, useMemo, useState } from "react";
import api from "../services/api";

const tabs = ["Borrow Requests", "Membership Purchases", "Reservations", "User Approvals"];

export default function ApprovalsPage() {
  const [activeTab, setActiveTab] = useState(tabs[0]);
  const [borrowRequests, setBorrowRequests] = useState([]);
  const [membershipPurchases, setMembershipPurchases] = useState([]);
  const [reservations, setReservations] = useState([]);
  const [userApprovals, setUserApprovals] = useState([]);
  const [selectedBorrowIds, setSelectedBorrowIds] = useState(new Set());
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  async function loadPage() {
    setMessage("");
    setError("");
    try {
      const [borrowResp, purchaseResp, reservationResp, userResp] = await Promise.all([
        api.get("/borrow-records/requests/pending").catch(() => ({ data: [] })),
        api.get("/membership-purchases/pending").catch(() => ({ data: [] })),
        api.get("/reservations/pending").catch(() => ({ data: [] })),
        api.get("/users/pending-approvals").catch(() => ({ data: [] }))
      ]);
      setBorrowRequests(borrowResp.data);
      setMembershipPurchases(purchaseResp.data);
      setReservations(reservationResp.data);
      setUserApprovals(userResp.data);
      setSelectedBorrowIds(new Set());
    } catch (err) {
      setError(err.response?.data?.message || "Unable to load approvals.");
    }
  }

  useEffect(() => {
    loadPage();
  }, []);

  const borrowSelected = useMemo(() => Array.from(selectedBorrowIds), [selectedBorrowIds]);

  async function approveBorrow(id, note) {
    await api.post(`/borrow-records/requests/${id}/approve`, note ? { note } : null);
  }

  async function rejectBorrow(id, note) {
    await api.post(`/borrow-records/requests/${id}/reject`, note ? { note } : null);
  }

  async function bulkApproveBorrow() {
    if (!borrowSelected.length) return;
    setError("");
    const note = window.prompt("Optional approval note (leave blank for none):", "") || "";
    try {
      await Promise.all(borrowSelected.map((id) => approveBorrow(id, note)));
      setMessage(`Approved ${borrowSelected.length} borrow requests.`);
      loadPage();
    } catch (err) {
      setError(err.response?.data?.message || "Bulk approve failed.");
    }
  }

  async function bulkRejectBorrow() {
    if (!borrowSelected.length) return;
    const note = window.prompt("Rejection reason (recommended):", "") || "";
    try {
      await Promise.all(borrowSelected.map((id) => rejectBorrow(id, note)));
      setMessage(`Rejected ${borrowSelected.length} borrow requests.`);
      loadPage();
    } catch (err) {
      setError(err.response?.data?.message || "Bulk reject failed.");
    }
  }

  async function approveMembershipPurchase(id) {
    await api.post(`/membership-purchases/${id}/approve`);
    setMessage("Membership purchase approved.");
    loadPage();
  }

  async function approveMembershipPurchaseCash(id) {
    const reference = window.prompt("Cash reference (optional):", "") || "";
    await api.post(`/membership-purchases/${id}/approve-offline`, null, {
      params: { provider: "Offline Cash", reference: reference || undefined }
    });
    setMessage("Membership purchase approved (cash recorded).");
    loadPage();
  }

  async function rejectMembershipPurchase(id) {
    const note = window.prompt("Rejection reason (optional):", "") || "";
    await api.post(`/membership-purchases/${id}/reject`, note ? { note } : null);
    setMessage("Membership purchase rejected.");
    loadPage();
  }

  async function approveReservation(id) {
    await api.post(`/reservations/${id}/approve`);
    setMessage("Reservation approved.");
    loadPage();
  }

  async function rejectReservation(id) {
    await api.post(`/reservations/${id}/reject`);
    setMessage("Reservation rejected.");
    loadPage();
  }

  async function approveUser(userId) {
    const membershipPlanId = Number(window.prompt("Enter membershipPlanId to approve this user (e.g. 1):", "1"));
    if (!membershipPlanId) return;
    await api.post(`/users/pending-approvals/${userId}/approve`, { membershipPlanId });
    setMessage("User approved.");
    loadPage();
  }

  return (
    <div className="members-stack">
      {(message || error) && (
        <section className="panel reveal-up">
          {message && <p className="success">{message}</p>}
          {error && <p className="error">{error}</p>}
        </section>
      )}

      <section className="panel reveal-up">
        <div className="toolbar">
          <div>
            <p className="eyebrow">Approvals</p>
            <h2>Staff approval queue</h2>
            <p className="auth-copy">Approve or reject borrow requests, membership purchases, and reservations from one screen.</p>
          </div>
          <button onClick={loadPage}>Refresh</button>
        </div>
        <div className="filter-chips">
          {tabs.map((tab) => (
            <button
              key={tab}
              className={`payment-chip ${activeTab === tab ? "active" : ""}`}
              onClick={() => setActiveTab(tab)}
            >
              {tab}
            </button>
          ))}
        </div>
      </section>

      {activeTab === "Borrow Requests" && (
        <section className="panel reveal-up delay-1">
          <div className="toolbar">
            <div>
              <p className="eyebrow">Borrow approvals</p>
              <h2>Pending borrow requests</h2>
            </div>
            <div className="toolbar-inline">
              <button className="secondary-button" onClick={bulkApproveBorrow} disabled={!borrowSelected.length}>Approve selected</button>
              <button className="secondary-button" onClick={bulkRejectBorrow} disabled={!borrowSelected.length}>Reject selected</button>
            </div>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th />
                  <th>Member</th>
                  <th>Book</th>
                  <th>Requested</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {borrowRequests.length ? borrowRequests.map((row) => (
                  <tr key={row.id}>
                    <td>
                      <input
                        type="checkbox"
                        checked={selectedBorrowIds.has(row.id)}
                        onChange={(e) => {
                          const next = new Set(selectedBorrowIds);
                          if (e.target.checked) next.add(row.id);
                          else next.delete(row.id);
                          setSelectedBorrowIds(next);
                        }}
                      />
                    </td>
                    <td>{row.memberName}</td>
                    <td>{row.bookTitle}</td>
                    <td>{row.requestDate}</td>
                    <td className="actions">
                      <button onClick={() => approveBorrow(row.id)}>Approve</button>
                      <button className="secondary-button" onClick={() => rejectBorrow(row.id, window.prompt("Rejection reason:", "") || "")}>Reject</button>
                    </td>
                  </tr>
                )) : (
                  <tr>
                    <td colSpan="5">No pending borrow requests.</td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </section>
      )}

      {activeTab === "Membership Purchases" && (
        <section className="panel reveal-up delay-1">
          <p className="eyebrow">Membership purchases</p>
          <h2>Pending membership payments</h2>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>User</th>
                  <th>Plan</th>
                  <th>Amount</th>
                  <th>Reference</th>
                  <th>Requested</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {membershipPurchases.length ? membershipPurchases.map((row) => (
                  <tr key={row.id}>
                    <td>{row.userName}</td>
                    <td>{row.membershipPlanName}</td>
                    <td>Rs. {row.amount}</td>
                    <td>{row.paymentReference}</td>
                    <td>{row.requestedAt ? row.requestedAt.slice(0, 10) : "-"}</td>
                    <td className="actions">
                      <button onClick={() => approveMembershipPurchase(row.id)}>Approve</button>
                      <button className="secondary-button" onClick={() => approveMembershipPurchaseCash(row.id)}>Approve (Cash)</button>
                      <button className="secondary-button" onClick={() => rejectMembershipPurchase(row.id)}>Reject</button>
                    </td>
                  </tr>
                )) : (
                  <tr>
                    <td colSpan="6">No pending membership purchases.</td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </section>
      )}

      {activeTab === "Reservations" && (
        <section className="panel reveal-up delay-1">
          <p className="eyebrow">Reservations</p>
          <h2>Pending reservations</h2>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Member</th>
                  <th>Book</th>
                  <th>Requested</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {reservations.length ? reservations.map((row) => (
                  <tr key={row.id}>
                    <td>{row.memberName}</td>
                    <td>{row.bookTitle}</td>
                    <td>{row.reservedAt ? row.reservedAt.slice(0, 10) : "-"}</td>
                    <td className="actions">
                      <button onClick={() => approveReservation(row.id)}>Approve</button>
                      <button className="secondary-button" onClick={() => rejectReservation(row.id)}>Reject</button>
                    </td>
                  </tr>
                )) : (
                  <tr>
                    <td colSpan="4">No pending reservations.</td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </section>
      )}

      {activeTab === "User Approvals" && (
        <section className="panel reveal-up delay-1">
          <p className="eyebrow">User approvals</p>
          <h2>Pending account approvals</h2>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>User</th>
                  <th>Email</th>
                  <th>Roles</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {userApprovals.length ? userApprovals.map((row) => (
                  <tr key={row.id}>
                    <td>{row.fullName}</td>
                    <td>{row.email}</td>
                    <td>{Array.isArray(row.roles) ? row.roles.join(", ") : "-"}</td>
                    <td>
                      <button onClick={() => approveUser(row.id)}>Approve</button>
                    </td>
                  </tr>
                )) : (
                  <tr>
                    <td colSpan="4">No pending user approvals.</td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </section>
      )}
    </div>
  );
}
