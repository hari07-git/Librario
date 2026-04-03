import { useEffect, useState } from "react";
import api from "../services/api";
import { useAuth } from "../context/AuthContext";

export default function ReservationsPage() {
  const { auth } = useAuth();
  const isMember = auth.roles.includes("ROLE_MEMBER");
  const isStaff = auth.roles.some((role) => ["ROLE_ADMIN", "ROLE_LIBRARIAN"].includes(role));

  const [myReservations, setMyReservations] = useState([]);
  const [pendingReservations, setPendingReservations] = useState([]);
  const [readyReservations, setReadyReservations] = useState([]);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  async function loadPage() {
    setMessage("");
    setError("");
    const [myResp, pendingResp, readyResp] = await Promise.all([
      isMember ? api.get("/reservations/me").catch(() => ({ data: [] })) : Promise.resolve({ data: [] }),
      isStaff ? api.get("/reservations/pending").catch(() => ({ data: [] })) : Promise.resolve({ data: [] }),
      isStaff ? api.get("/reservations/ready").catch(() => ({ data: [] })) : Promise.resolve({ data: [] })
    ]);
    setMyReservations(myResp.data);
    setPendingReservations(pendingResp.data);
    setReadyReservations(readyResp.data);
  }

  useEffect(() => {
    loadPage();
  }, []);

  async function approve(id) {
    await api.post(`/reservations/${id}/approve`);
    loadPage();
  }

  async function reject(id) {
    await api.post(`/reservations/${id}/reject`);
    loadPage();
  }

  async function cancel(id) {
    try {
      await api.post(`/reservations/${id}/cancel`);
      setMessage("Reservation cancelled.");
      setError("");
      loadPage();
    } catch (err) {
      setMessage("");
      setError(err.response?.data?.message || "Unable to cancel reservation.");
    }
  }

  async function fulfill(id) {
    await api.post(`/reservations/${id}/fulfill`);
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

      {isMember && (
        <section className="panel reveal-up">
          <div className="toolbar">
            <div>
              <p className="eyebrow">My holds</p>
              <h2>My Reservations</h2>
            </div>
            <button onClick={loadPage}>Refresh</button>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Book</th>
                  <th>Status</th>
                  <th>Reserved</th>
                  <th>Expires</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {myReservations.length ? myReservations.map((row) => (
                  <tr key={row.id}>
                    <td>{row.bookTitle}</td>
                    <td>{row.status}</td>
                    <td>{row.reservedAt?.slice(0, 10) || "-"}</td>
                    <td>{row.expiresAt ? new Date(row.expiresAt).toLocaleString() : "-"}</td>
                    <td>
                      <button className="secondary-button" onClick={() => cancel(row.id)} disabled={row.status === "FULFILLED"}>
                        Cancel
                      </button>
                    </td>
                  </tr>
                )) : (
                  <tr>
                    <td colSpan="5">No reservations yet. Reserve unavailable books from the Books page.</td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </section>
      )}

      {isStaff && (
        <section className="panel reveal-up delay-1">
          <div className="toolbar">
            <div>
              <p className="eyebrow">Staff queue</p>
              <h2>Pending reservations</h2>
            </div>
            <button onClick={loadPage}>Refresh</button>
          </div>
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
                {pendingReservations.length ? pendingReservations.map((row) => (
                  <tr key={row.id}>
                    <td>{row.memberName}</td>
                    <td>{row.bookTitle}</td>
                    <td>{row.reservedAt?.slice(0, 10) || "-"}</td>
                    <td className="actions">
                      <button onClick={() => approve(row.id)}>Approve</button>
                      <button className="secondary-button" onClick={() => reject(row.id)}>Reject</button>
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

      {isStaff && (
        <section className="panel reveal-up delay-2">
          <div className="toolbar">
            <div>
              <p className="eyebrow">Pickup window</p>
              <h2>Ready for pickup</h2>
            </div>
            <button onClick={loadPage}>Refresh</button>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Member</th>
                  <th>Book</th>
                  <th>Ready</th>
                  <th>Expires</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {readyReservations.length ? readyReservations.map((row) => (
                  <tr key={row.id}>
                    <td>{row.memberName}</td>
                    <td>{row.bookTitle}</td>
                    <td>{row.readyAt ? new Date(row.readyAt).toLocaleString() : "-"}</td>
                    <td>{row.expiresAt ? new Date(row.expiresAt).toLocaleString() : "-"}</td>
                    <td>
                      <button onClick={() => fulfill(row.id)}>Mark fulfilled</button>
                    </td>
                  </tr>
                )) : (
                  <tr>
                    <td colSpan="5">No ready reservations.</td>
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
