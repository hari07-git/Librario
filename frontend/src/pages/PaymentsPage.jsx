import { useEffect, useMemo, useState } from "react";
import api from "../services/api";

function formatType(type) {
  switch (type) {
    case "MEMBERSHIP":
      return "Membership";
    case "OVERDUE_FINE":
      return "Overdue fine";
    case "DAMAGE_FEE":
      return "Damage fee";
    default:
      return type || "Payment";
  }
}

export default function PaymentsPage() {
  const [payments, setPayments] = useState([]);
  const [selectedId, setSelectedId] = useState(null);
  const [error, setError] = useState("");

  async function loadPage() {
    setError("");
    try {
      const { data } = await api.get("/payments/me");
      setPayments(data);
      if (data.length && selectedId == null) {
        setSelectedId(data[0].id);
      }
    } catch (err) {
      setError(err.response?.data?.message || "Unable to load payments.");
    }
  }

  useEffect(() => {
    loadPage();
  }, []);

  const selected = useMemo(
    () => payments.find((p) => p.id === selectedId) || null,
    [payments, selectedId]
  );

  function printReceipt() {
    window.print();
  }

  return (
    <div className="members-layout">
      <section className="panel reveal-up">
        <div className="toolbar">
          <div>
            <p className="eyebrow">Payments</p>
            <h2>Payment history and receipts</h2>
            <p className="auth-copy">Track membership payments, fines, and demo checkout references for your project.</p>
          </div>
          <button onClick={loadPage}>Refresh</button>
        </div>
        {error && <p className="error">{error}</p>}

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Type</th>
                <th>Amount</th>
                <th>Status</th>
                <th>Reference</th>
                <th>Created</th>
              </tr>
            </thead>
            <tbody>
              {payments.length ? payments.map((p) => (
                <tr
                  key={p.id}
                  className={p.id === selectedId ? "row-selected" : ""}
                  onClick={() => setSelectedId(p.id)}
                  style={{ cursor: "pointer" }}
                >
                  <td>{formatType(p.type)}</td>
                  <td>Rs. {p.amount}</td>
                  <td>{p.status}</td>
                  <td>{p.reference}</td>
                  <td>{p.createdAt ? new Date(p.createdAt).toLocaleString() : "-"}</td>
                </tr>
              )) : (
                <tr>
                  <td colSpan="5">No payments yet.</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </section>

      <section className="panel reveal-up delay-1">
        <p className="eyebrow">Receipt</p>
        <h2>{selected ? "Payment receipt" : "Select a payment"}</h2>
        {selected ? (
          <div className="checkout-card">
            <div className="checkout-header">
              <div>
                <span className="eyebrow">{formatType(selected.type)}</span>
                <h3>{selected.bookTitle || selected.membershipPlanName || "Librario Payment"}</h3>
              </div>
              <strong>Rs. {selected.amount}</strong>
            </div>
            <div className="table-wrap" style={{ background: "transparent" }}>
              <table>
                <tbody>
                  <tr>
                    <th>Provider</th>
                    <td>{selected.provider}</td>
                  </tr>
                  <tr>
                    <th>Reference</th>
                    <td>{selected.reference}</td>
                  </tr>
                  <tr>
                    <th>Status</th>
                    <td>{selected.status}</td>
                  </tr>
                  <tr>
                    <th>Created</th>
                    <td>{selected.createdAt ? new Date(selected.createdAt).toLocaleString() : "-"}</td>
                  </tr>
                  <tr>
                    <th>Paid</th>
                    <td>{selected.paidAt ? new Date(selected.paidAt).toLocaleString() : "-"}</td>
                  </tr>
                </tbody>
              </table>
            </div>
            <button className="secondary-button" type="button" onClick={printReceipt}>
              Print receipt
            </button>
          </div>
        ) : (
          <p className="auth-copy">Pick a row on the left to view receipt details.</p>
        )}
      </section>
    </div>
  );
}

