import { useEffect, useMemo, useState } from "react";
import api from "../services/api";

const paymentDefaults = {
  accountHolder: "",
  upiId: "",
  mobile: ""
};

function makeDemoRef() {
  const rand = Math.random().toString(16).slice(2, 10).toUpperCase();
  return `OVD-DEMO-${rand}`;
}

export default function OverdueBooksPage() {
  const [items, setItems] = useState([]);
  const [selectedId, setSelectedId] = useState(null);
  const [paymentForm, setPaymentForm] = useState(paymentDefaults);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [processing, setProcessing] = useState(false);

  async function loadPage() {
    const { data } = await api.get("/borrow-records/my-overdues");
    setItems(data);
    if (data.length && selectedId == null) {
      setSelectedId(data[0].borrowRecordId);
    }
  }

  useEffect(() => {
    loadPage();
  }, []);

  const selected = useMemo(
    () => items.find((entry) => entry.borrowRecordId === selectedId) || null,
    [items, selectedId]
  );

  async function handlePay(event) {
    event.preventDefault();
    if (!selected) return;

    setProcessing(true);
    setMessage("");
    setError("");
    try {
      const paymentReference = makeDemoRef();
      await api.post("/borrow-records/my-overdues/pay-demo", {
        borrowRecordId: selected.borrowRecordId,
        paymentProvider: "Razorpay Demo",
        paymentReference
      });
      setMessage(`Payment recorded with ${paymentReference}. Your overdue fine is now cleared for this borrowing.`);
      setPaymentForm(paymentDefaults);
      await loadPage();
    } catch (err) {
      setError(err.response?.data?.message || "Unable to record payment right now.");
    } finally {
      setProcessing(false);
    }
  }

  return (
    <div className="members-layout">
      <section className="panel reveal-up">
        <div className="toolbar">
          <div>
            <p className="eyebrow">Overdues</p>
            <h2>Overdue books and fines</h2>
            <p className="auth-copy">Pay the overdue fine using a temporary Razorpay demo checkout and keep your account clear.</p>
          </div>
          <button onClick={loadPage}>Refresh</button>
        </div>

        {message && <p className="success">{message}</p>}
        {error && <p className="error">{error}</p>}

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Book</th>
                <th>Due</th>
                <th>Days overdue</th>
                <th>Total fine</th>
                <th>Outstanding</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {items.length ? (
                items.map((entry) => (
                  <tr
                    key={entry.borrowRecordId}
                    className={entry.borrowRecordId === selectedId ? "row-selected" : ""}
                    onClick={() => setSelectedId(entry.borrowRecordId)}
                    style={{ cursor: "pointer" }}
                  >
                    <td>{entry.bookTitle}</td>
                    <td>{entry.dueDate}</td>
                    <td>{entry.daysOverdue}</td>
                    <td>Rs. {entry.totalFine}</td>
                    <td>Rs. {entry.outstandingFine}</td>
                    <td>{entry.paid ? "Paid" : "Payment due"}</td>
                  </tr>
                ))
              ) : (
                <tr>
                  <td colSpan="6">No overdue books right now.</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </section>

      <section className="panel reveal-up delay-1">
        <p className="eyebrow">Demo Checkout</p>
        <h2>{selected ? "Pay overdue fine" : "Select an overdue borrowing"}</h2>
        {selected ? (
          selected.paid ? (
            <div className="checkout-card">
              <div className="checkout-header">
                <div>
                  <span className="eyebrow">Status</span>
                  <h3>{selected.bookTitle}</h3>
                </div>
                <strong>Paid</strong>
              </div>
              <p className="auth-copy">
                This overdue fine has been recorded as paid{selected.paymentReference ? ` (ref: ${selected.paymentReference}).` : "."}
              </p>
            </div>
          ) : (
            <form className="grid-form" onSubmit={handlePay}>
              <div className="full-span checkout-card">
                <div className="checkout-header">
                  <div>
                    <span className="eyebrow">Razorpay Demo</span>
                    <h3>{selected.bookTitle}</h3>
                  </div>
                  <strong>Rs. {selected.outstandingFine}</strong>
                </div>
                <p className="auth-copy">
                  This is a demo payment page for your project presentation. After payment, the fine will be marked as cleared for this overdue borrowing.
                </p>
              </div>

              <input
                placeholder="Account holder name"
                value={paymentForm.accountHolder}
                onChange={(e) => setPaymentForm({ ...paymentForm, accountHolder: e.target.value })}
                required
              />
              <input
                placeholder="UPI ID"
                value={paymentForm.upiId}
                onChange={(e) => setPaymentForm({ ...paymentForm, upiId: e.target.value })}
                required
              />
              <input
                placeholder="Mobile number"
                value={paymentForm.mobile}
                onChange={(e) => setPaymentForm({ ...paymentForm, mobile: e.target.value })}
                required
              />
              <div className="full-span payment-rail">
                <div className="payment-chip active">UPI</div>
                <div className="payment-chip">Card</div>
                <div className="payment-chip">Netbanking</div>
              </div>
              <button type="submit" disabled={processing}>
                {processing ? "Processing..." : `Pay Rs. ${selected.outstandingFine}`}
              </button>
            </form>
          )
        ) : (
          <p className="auth-copy">Click an overdue record on the left to open the demo checkout.</p>
        )}
      </section>
    </div>
  );
}

