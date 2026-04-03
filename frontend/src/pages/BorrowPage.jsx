import { useEffect, useState } from "react";
import api from "../services/api";

export default function BorrowPage() {
  const [members, setMembers] = useState([]);
  const [books, setBooks] = useState([]);
  const [activeRecords, setActiveRecords] = useState([]);
  const [pendingRequests, setPendingRequests] = useState([]);
  const [history, setHistory] = useState([]);
  const [issueForm, setIssueForm] = useState({ memberId: "", bookId: "" });
  const [returnModal, setReturnModal] = useState(null);
  const [returnForm, setReturnForm] = useState({
    damaged: false,
    damageFeeAmount: 200,
    damageNotes: "",
    collectDamageOffline: false,
    collectFineOffline: false,
    cashReference: "",
    onlineReference: ""
  });
  const [returnProcessing, setReturnProcessing] = useState(false);
  const [returnError, setReturnError] = useState("");
  const [approvingRequestId, setApprovingRequestId] = useState(null);
  const [rejectingRequestId, setRejectingRequestId] = useState(null);
  const [pendingDecisionMessage, setPendingDecisionMessage] = useState("");
  const [pendingDecisionError, setPendingDecisionError] = useState("");

  useEffect(() => {
    if (!returnError) return;
    // Clear stale server errors as soon as the librarian changes the return inputs.
    setReturnError("");
  }, [
    returnForm.damaged,
    returnForm.damageFeeAmount,
    returnForm.damageNotes,
    returnForm.collectDamageOffline,
    returnForm.collectFineOffline,
    returnForm.cashReference,
    returnForm.onlineReference
  ]);

  async function loadDependencies() {
    const [membersResponse, booksResponse, activeResponse, pendingResponse] = await Promise.all([
      api.get("/members"),
      api.get("/books"),
      api.get("/borrow-records/active"),
      api.get("/borrow-records/requests/pending")
    ]);
    setMembers(membersResponse.data);
    setBooks(booksResponse.data);
    setActiveRecords(activeResponse.data);
    setPendingRequests(pendingResponse.data);

    if (membersResponse.data[0]) {
      setIssueForm((current) => ({
        ...current,
        memberId: current.memberId || membersResponse.data[0].id,
        bookId: current.bookId || booksResponse.data.find((book) => book.available)?.id || ""
      }));
    }
  }

  useEffect(() => {
    loadDependencies();
  }, []);

  async function issueBook(event) {
    event.preventDefault();
    await api.post("/borrow-records/issue", {
      memberId: Number(issueForm.memberId),
      bookId: Number(issueForm.bookId)
    });
    loadDependencies();
    loadHistory(issueForm.memberId);
  }

  async function returnBook(borrowRecordId, memberId) {
    const damaged = Boolean(returnForm.damaged);
    const damageFeeAmount = Number(returnForm.damageFeeAmount || 0);
    const collectingDamageCash = damaged && Boolean(returnForm.collectDamageOffline);
    const payingDamageOnline = damaged && !collectingDamageCash;

    if (damaged && damageFeeAmount > 0 && payingDamageOnline && !String(returnForm.onlineReference || "").trim()) {
      setReturnError("Enter an online payment reference (demo) or switch to Collect cash.");
      return;
    }

    setReturnProcessing(true);
    setReturnError("");
    try {
      const payload = {
        borrowRecordId,
        damaged,
        damageFeeAmount: damaged ? damageFeeAmount : undefined,
        damageNotes: damaged ? (returnForm.damageNotes || "") : "",
        collectDamageOffline: collectingDamageCash,
        collectFineOffline: Boolean(returnForm.collectFineOffline),
        finePaymentProvider: returnForm.collectFineOffline ? "Offline Cash" : undefined,
        finePaymentReference: returnForm.collectFineOffline ? (returnForm.cashReference || undefined) : undefined,
        damagePaymentProvider: payingDamageOnline ? "Razorpay Demo" : (collectingDamageCash ? "Offline Cash" : undefined),
        damagePaymentReference: payingDamageOnline
          ? (returnForm.onlineReference || undefined)
          : (collectingDamageCash ? (returnForm.cashReference || undefined) : undefined)
      };

      await api.post("/borrow-records/return", payload);
      await loadDependencies();
      await loadHistory(memberId);
      setReturnModal(null);
    } catch (err) {
      setReturnError(err.response?.data?.message || "Return failed. Please try again.");
    } finally {
      setReturnProcessing(false);
    }
  }

  async function renewBook(borrowRecordId, memberId) {
    await api.post("/borrow-records/renew", { borrowRecordId });
    loadDependencies();
    loadHistory(memberId);
  }

  async function markFinePaid(borrowRecordId, memberId, paid) {
    await api.post(`/borrow-records/${borrowRecordId}/fine-paid`, null, { params: { paid } });
    loadDependencies();
    loadHistory(memberId);
  }

  async function collectOfflineFine(borrowRecordId, memberId) {
    await api.post(`/borrow-records/${borrowRecordId}/collect-offline-fine`, null, {
      params: { provider: "Offline Cash" }
    });
    loadDependencies();
    loadHistory(memberId);
  }

  async function collectOfflineDamage(borrowRecordId, memberId) {
    await api.post(`/borrow-records/${borrowRecordId}/collect-offline-damage`, null, {
      params: { provider: "Offline Cash" }
    });
    loadDependencies();
    loadHistory(memberId);
  }

  async function loadHistory(memberId) {
    if (!memberId) {
      setHistory([]);
      return;
    }
    const { data } = await api.get(`/borrow-records/member/${memberId}`);
    setHistory(data);
  }

  async function approveRequest(requestId) {
    setApprovingRequestId(requestId);
    setPendingDecisionMessage("");
    setPendingDecisionError("");
    try {
      await api.post(`/borrow-records/requests/${requestId}/approve`);
      await loadDependencies();
      setPendingDecisionMessage("Request approved. The book has been issued to the member.");
    } catch (err) {
      setPendingDecisionError(err.response?.data?.message || "Approve failed. Please try again.");
    } finally {
      setApprovingRequestId(null);
    }
  }

  async function rejectRequest(requestId) {
    setRejectingRequestId(requestId);
    setPendingDecisionMessage("");
    setPendingDecisionError("");
    try {
      await api.post(`/borrow-records/requests/${requestId}/reject`);
      await loadDependencies();
      setPendingDecisionMessage("Request rejected.");
    } catch (err) {
      setPendingDecisionError(err.response?.data?.message || "Reject failed. Please try again.");
    } finally {
      setRejectingRequestId(null);
    }
  }

  function openReturnModal(record) {
    setReturnForm({
      damaged: false,
      damageFeeAmount: 200,
      damageNotes: "",
      collectDamageOffline: false,
      collectFineOffline: Boolean(record.overdue),
      cashReference: "",
      onlineReference: ""
    });
    setReturnError("");
    setReturnProcessing(false);
    setReturnModal(record);
  }

  const finePerDay = 20;
  const todayIso = new Date().toISOString().slice(0, 10);
  const overdueDays = returnModal?.dueDate
    ? Math.max(0, Math.ceil((new Date(todayIso) - new Date(returnModal.dueDate)) / (1000 * 60 * 60 * 24)))
    : 0;
  const estimatedFine = overdueDays * finePerDay;

  return (
    <div className="workspace-grid">
      <section className="panel">
        <h2>Issue Book</h2>
        <form className="grid-form" onSubmit={issueBook}>
          <select value={issueForm.memberId} onChange={(e) => {
            setIssueForm({ ...issueForm, memberId: e.target.value });
            loadHistory(e.target.value);
          }}>
            {members.map((member) => (
              <option key={member.id} value={member.id}>{member.fullName}</option>
            ))}
          </select>
          <select value={issueForm.bookId} onChange={(e) => setIssueForm({ ...issueForm, bookId: e.target.value })}>
            {books.filter((book) => book.available).map((book) => (
              <option key={book.id} value={book.id}>{book.title}</option>
            ))}
          </select>
          <button type="submit">Issue</button>
        </form>

        <h2>Active Borrowings</h2>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Member</th>
                <th>Book</th>
                <th>Due Date</th>
                <th>Status</th>
                <th>Renew</th>
                <th>Return</th>
              </tr>
            </thead>
            <tbody>
              {activeRecords.map((record) => (
                <tr key={record.id} className={record.overdue ? "row-overdue" : ""}>
                  <td>{record.memberName}</td>
                  <td>{record.bookTitle}</td>
                  <td>{record.dueDate}</td>
                  <td>{record.overdue ? "Overdue" : "On time"}</td>
                  <td>
                    <button className="secondary-button" onClick={() => renewBook(record.id, record.memberId)}>Renew</button>
                  </td>
                  <td>
                    <button onClick={() => openReturnModal(record)}>Return</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      <section className="panel">
        <h2>Pending Requests</h2>
        {pendingDecisionMessage && <p className="success">{pendingDecisionMessage}</p>}
        {pendingDecisionError && <p className="error">{pendingDecisionError}</p>}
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
              {pendingRequests.map((request) => (
                <tr key={request.id}>
                  <td>{request.memberName}</td>
                  <td>{request.bookTitle}</td>
                  <td>{request.requestDate}</td>
                  <td className="actions">
                    <button
                      disabled={approvingRequestId === request.id}
                      onClick={() => approveRequest(request.id)}
                    >
                      {approvingRequestId === request.id ? "Approving..." : "Approve"}
                    </button>
                    <button
                      className="secondary-button"
                      disabled={rejectingRequestId === request.id}
                      onClick={() => rejectRequest(request.id)}
                    >
                      {rejectingRequestId === request.id ? "Rejecting..." : "Reject"}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        <h2>Borrowing History</h2>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Book</th>
                <th>Issued</th>
                <th>Due</th>
                <th>Returned</th>
                <th>Renewals</th>
                <th>Penalty</th>
                <th>Fine Paid</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {history.map((record) => (
                <tr key={record.id}>
                  <td>{record.bookTitle}</td>
                  <td>{record.issueDate}</td>
                  <td>{record.dueDate}</td>
                  <td>{record.returnDate || "-"}</td>
                  <td>{record.renewalCount}</td>
                  <td>{record.penalty}</td>
                  <td>{record.penalty > 0 ? (record.finePaid ? "Yes" : "No") : "-"}</td>
                  <td className="actions">
                    {record.damageReported && record.damageFee > 0 && !record.damageFeePaid && (
                      <button onClick={() => collectOfflineDamage(record.id, record.memberId)}>Collect Damage Fee (Cash)</button>
                    )}
                    {record.penalty > 0 && !record.finePaid && (
                      <button onClick={() => collectOfflineFine(record.id, record.memberId)}>Collect Fine (Cash)</button>
                    )}
                    {record.penalty > 0 && (
                      <>
                        <button onClick={() => markFinePaid(record.id, record.memberId, true)}>Mark Paid</button>
                        <button className="secondary-button" onClick={() => markFinePaid(record.id, record.memberId, false)}>Mark Unpaid</button>
                      </>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      {returnModal && (
        <div className="modal-overlay" role="dialog" aria-modal="true">
          <div className="modal">
            <div className="modal-header">
              <div>
                <p className="eyebrow">Return workflow</p>
                <h3>Return "{returnModal.bookTitle}"</h3>
              </div>
              <button className="secondary-button" onClick={() => setReturnModal(null)}>Close</button>
            </div>
            <div className="modal-body">
              <div className="modal-grid">
                <div>
                  <strong>Member</strong>
                  <p className="small-help">{returnModal.memberName}</p>
                </div>
                <div>
                  <strong>Due date</strong>
                  <p className="small-help">{returnModal.dueDate}</p>
                </div>
              </div>

              {returnError && <p className="error">{returnError}</p>}

              {returnModal.overdue && (
                <div className="warning-box">
                  <strong>Overdue fine pending</strong>
                  <p className="small-help">
                    Estimated fine: Rs. {estimatedFine} ({overdueDays} days × Rs. {finePerDay}/day). You can collect cash now and complete the return.
                  </p>
                  <div className="modal-row">
                    <input
                      type="checkbox"
                      checked={returnForm.collectFineOffline}
                      onChange={(e) => setReturnForm((current) => ({ ...current, collectFineOffline: e.target.checked }))}
                    />
                    <span>Collect overdue fine in cash now</span>
                  </div>
                </div>
              )}

              <div className="panel" style={{ boxShadow: "none" }}>
                <div className="modal-row">
                  <input
                    type="checkbox"
                    checked={returnForm.damaged}
                    onChange={(e) => setReturnForm((current) => ({
                      ...current,
                      damaged: e.target.checked,
                      // Default to cash collection when marking a book damaged to avoid missing references.
                      collectDamageOffline: e.target.checked ? true : current.collectDamageOffline
                    }))}
                  />
                  <span>Mark book as damaged</span>
                </div>
                {returnForm.damaged && (
                  <>
                    <div className="modal-grid">
                      <div>
                        <strong>Damage fee amount (Rs.)</strong>
                        <input
                          type="number"
                          min="0"
                          step="1"
                          value={returnForm.damageFeeAmount}
                          onChange={(e) => setReturnForm((current) => ({ ...current, damageFeeAmount: e.target.value }))}
                        />
                        <p className="small-help">Librarian decides the amount. Keep 0 if no fee is required.</p>
                      </div>
                      <div>
                        <strong>Payment mode</strong>
                        <div className="modal-row">
                          <input
                            type="radio"
                            name="damagePayMode"
                            checked={returnForm.collectDamageOffline}
                            onChange={() => setReturnForm((current) => ({ ...current, collectDamageOffline: true }))}
                          />
                          <span>Collect cash</span>
                        </div>
                        <div className="modal-row">
                          <input
                            type="radio"
                            name="damagePayMode"
                            checked={!returnForm.collectDamageOffline}
                            onChange={() => setReturnForm((current) => ({ ...current, collectDamageOffline: false }))}
                          />
                          <span>Online demo</span>
                        </div>
                      </div>
                    </div>
                    <textarea
                      placeholder="Damage notes (optional)"
                      value={returnForm.damageNotes}
                      onChange={(e) => setReturnForm((current) => ({ ...current, damageNotes: e.target.value }))}
                    />
                    {!returnForm.collectDamageOffline && (
                      <div>
                        <strong>Online payment reference</strong>
                        <p className="small-help">Required to complete a damaged return in online mode (demo).</p>
                        <input
                          placeholder="e.g. RZP-DEMO-1234"
                          value={returnForm.onlineReference}
                          onChange={(e) => setReturnForm((current) => ({ ...current, onlineReference: e.target.value }))}
                        />
                      </div>
                    )}
                  </>
                )}
              </div>

              {(returnForm.collectFineOffline || returnForm.collectDamageOffline) && (
                <div>
                  <strong>Cash reference (optional)</strong>
                  <p className="small-help">Leave blank to auto-generate a cash receipt reference.</p>
                  <input
                    placeholder="e.g. CASH-REC-001"
                    value={returnForm.cashReference}
                    onChange={(e) => setReturnForm((current) => ({ ...current, cashReference: e.target.value }))}
                  />
                </div>
              )}
            </div>
            <div className="modal-footer">
              <button className="secondary-button" onClick={() => setReturnModal(null)}>Cancel</button>
              <button
                disabled={returnProcessing}
                onClick={async () => {
                  const current = returnModal;
                  await returnBook(current.id, current.memberId);
                }}
              >
                {returnProcessing ? "Processing..." : "Confirm Return"}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
