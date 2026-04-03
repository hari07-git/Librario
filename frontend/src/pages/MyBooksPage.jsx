import { useEffect, useMemo, useState } from "react";
import api from "../services/api";

export default function MyBooksPage() {
  const [history, setHistory] = useState([]);
  const [requests, setRequests] = useState([]);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [returnDraft, setReturnDraft] = useState({
    borrowRecordId: null,
    damaged: false,
    damageNotes: "",
    step: "options",
    payerName: "",
    upiId: "",
    mobile: ""
  });

  const damageFee = 200;

  async function loadPage() {
    const [historyResponse, requestsResponse] = await Promise.all([
      api.get("/borrow-records/my-history").catch(() => ({ data: [] })),
      api.get("/borrow-records/requests/my").catch(() => ({ data: [] }))
    ]);
    setHistory(historyResponse.data);
    setRequests(requestsResponse.data);
  }

  useEffect(() => {
    loadPage();
  }, []);

  const activeBooks = useMemo(
    () => history.filter((record) => !record.returned),
    [history]
  );

  const returnedBooks = useMemo(
    () => history.filter((record) => record.returned),
    [history]
  );

  async function returnBook(payload) {
    try {
      const { data } = await api.post("/borrow-records/my-return", payload);
      setMessage(`Book returned successfully. Penalty: Rs. ${data.penalty}`);
      setError("");
      setReturnDraft({
        borrowRecordId: null,
        damaged: false,
        damageNotes: "",
        step: "options",
        payerName: "",
        upiId: "",
        mobile: ""
      });
      loadPage();
    } catch (err) {
      setMessage("");
      setError(err.response?.data?.message || "Unable to return book.");
    }
  }

  async function confirmReturn() {
    if (!returnDraft.borrowRecordId) return;
    if (!returnDraft.damaged) {
      returnBook({ borrowRecordId: returnDraft.borrowRecordId, damaged: false });
      return;
    }
    setReturnDraft((current) => ({ ...current, step: "payment" }));
  }

  function payDamageFeeAndReturn() {
    const ref = `DMG-DEMO-${Math.random().toString(16).slice(2, 10).toUpperCase()}`;
    returnBook({
      borrowRecordId: returnDraft.borrowRecordId,
      damaged: true,
      damageNotes: returnDraft.damageNotes,
      damagePaymentProvider: "Razorpay Demo",
      damagePaymentReference: ref
    });
  }

  async function renewBook(borrowRecordId) {
    try {
      await api.post("/borrow-records/my-renew", { borrowRecordId });
      setMessage("Book renewed successfully.");
      setError("");
      loadPage();
    } catch (err) {
      setMessage("");
      setError(err.response?.data?.message || "Unable to renew book.");
    }
  }

  return (
    <div className="members-stack">
      <section className="panel reveal-up">
        <div className="toolbar">
          <div>
            <p className="eyebrow">Member Shelf</p>
            <h2>My Books</h2>
          </div>
          <button onClick={loadPage}>Refresh</button>
        </div>

        <div className="cards">
          <article className="panel stat-card accent-teal">
            <span>Currently Borrowed</span>
            <strong>{activeBooks.length}</strong>
          </article>
          <article className="panel stat-card accent-amber">
            <span>Pending Requests</span>
            <strong>{requests.filter((item) => item.status === "PENDING").length}</strong>
          </article>
          <article className="panel stat-card accent-navy">
            <span>Returned Books</span>
            <strong>{returnedBooks.length}</strong>
          </article>
        </div>
        {message && <p className="success">{message}</p>}
        {error && <p className="error">{error}</p>}
      </section>

      <div className="members-layout">
        <section className="panel reveal-up delay-1">
          <p className="eyebrow">Borrowed Now</p>
          <h2>Active books</h2>
          <div className={returnDraft.borrowRecordId ? "return-split" : ""}>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Book</th>
                    <th>Issued</th>
                    <th>Due</th>
                    <th>Status</th>
                    <th>Renewals</th>
                    <th>Renew</th>
                    <th>Return</th>
                  </tr>
                </thead>
                <tbody>
                  {activeBooks.length ? activeBooks.map((record) => (
                    <tr key={record.id}>
                      <td>{record.bookTitle}</td>
                      <td>{record.issueDate}</td>
                      <td>{record.dueDate}</td>
                      <td>{record.overdue ? "Overdue" : "On time"}</td>
                      <td>{record.renewalCount}</td>
                      <td><button className="secondary-button" onClick={() => renewBook(record.id)}>Renew</button></td>
                      <td>
                        <button
                          onClick={() => {
                            setMessage("");
                            setError("");
                            setReturnDraft({
                              borrowRecordId: record.id,
                              damaged: false,
                              damageNotes: "",
                              step: "options",
                              payerName: "",
                              upiId: "",
                              mobile: ""
                            });
                          }}
                        >
                          Return Book
                        </button>
                      </td>
                    </tr>
                  )) : (
                    <tr>
                      <td colSpan="7">No active borrowed books.</td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>

            {returnDraft.borrowRecordId && (
              <div className="return-box">
                <p className="eyebrow">{returnDraft.step === "payment" ? "Damage Fee Payment" : "Return Options"}</p>

                {returnDraft.step === "options" ? (
                  <>
                    <label className="toggle-line">
                      <input
                        type="checkbox"
                        checked={returnDraft.damaged}
                        onChange={(e) => setReturnDraft({ ...returnDraft, damaged: e.target.checked })}
                      />
                      Report book damaged (requires payment)
                    </label>
                    {returnDraft.damaged && (
                      <>
                        <p className="auth-copy">Damage fee (demo): Rs. {damageFee}. You’ll pay this before return completes.</p>
                        <textarea
                          placeholder="Describe the damage (optional)"
                          value={returnDraft.damageNotes}
                          onChange={(e) => setReturnDraft({ ...returnDraft, damageNotes: e.target.value })}
                        />
                      </>
                    )}
                    <div className="toolbar-inline">
                      <button onClick={confirmReturn}>{returnDraft.damaged ? "Continue to Payment" : "Confirm Return"}</button>
                      <button
                        className="secondary-button"
                        onClick={() => setReturnDraft({
                          borrowRecordId: null,
                          damaged: false,
                          damageNotes: "",
                          step: "options",
                          payerName: "",
                          upiId: "",
                          mobile: ""
                        })}
                      >
                        Cancel
                      </button>
                    </div>
                  </>
                ) : (
                  <>
                    <div className="checkout-card">
                      <div className="checkout-header">
                        <div>
                          <span className="eyebrow">Razorpay Demo</span>
                          <h3>Damage fee payment</h3>
                        </div>
                        <strong>Rs. {damageFee}</strong>
                      </div>
                      <p className="auth-copy">Complete this demo payment to finalize the damaged return.</p>
                    </div>
                    <input
                      placeholder="Payer name"
                      value={returnDraft.payerName}
                      onChange={(e) => setReturnDraft({ ...returnDraft, payerName: e.target.value })}
                      required
                    />
                    <input
                      placeholder="UPI ID"
                      value={returnDraft.upiId}
                      onChange={(e) => setReturnDraft({ ...returnDraft, upiId: e.target.value })}
                      required
                    />
                    <input
                      placeholder="Mobile number"
                      value={returnDraft.mobile}
                      onChange={(e) => setReturnDraft({ ...returnDraft, mobile: e.target.value })}
                      required
                    />
                    <div className="toolbar-inline">
                      <button onClick={payDamageFeeAndReturn}>Pay and Return</button>
                      <button className="secondary-button" onClick={() => setReturnDraft({ ...returnDraft, step: "options" })}>
                        Back
                      </button>
                    </div>
                  </>
                )}
              </div>
            )}
          </div>
        </section>

        <section className="panel reveal-up delay-2">
          <p className="eyebrow">Borrow Requests</p>
          <h2>Request status</h2>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Book</th>
                  <th>Status</th>
                  <th>Requested</th>
                </tr>
              </thead>
              <tbody>
                {requests.length ? requests.map((request) => (
                  <tr key={request.id}>
                    <td>{request.bookTitle}</td>
                    <td>{request.status}</td>
                    <td>{request.requestDate}</td>
                  </tr>
                )) : (
                  <tr>
                    <td colSpan="3">No borrow requests yet.</td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </section>
      </div>

      <section className="panel reveal-up delay-3">
        <p className="eyebrow">Reading History</p>
        <h2>Returned books</h2>
        <div className="table-wrap">
          <table>
            <thead>
                <tr>
                  <th>Book</th>
                  <th>Issued</th>
                  <th>Returned</th>
                  <th>Renewals</th>
                  <th>Penalty</th>
                  <th>Fine Paid</th>
                </tr>
            </thead>
            <tbody>
              {returnedBooks.length ? returnedBooks.map((record) => (
                <tr key={record.id}>
                  <td>{record.bookTitle}</td>
                  <td>{record.issueDate}</td>
                  <td>{record.returnDate}</td>
                  <td>{record.renewalCount}</td>
                  <td>{record.penalty}</td>
                  <td>{record.penalty > 0 ? (record.finePaid ? "Paid" : "Unpaid") : "-"}</td>
                </tr>
              )) : (
                <tr>
                  <td colSpan="6">No returned books yet.</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  );
}
