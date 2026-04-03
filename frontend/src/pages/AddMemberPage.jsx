import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import api from "../services/api";

const initialForm = {
  fullName: "",
  email: "",
  phone: "",
  joinDate: "",
  membershipPlanId: "",
  active: true
};

export default function AddMemberPage() {
  const [plans, setPlans] = useState([]);
  const [form, setForm] = useState(initialForm);
  const [issueNow, setIssueNow] = useState(false);
  const [availableBooks, setAvailableBooks] = useState([]);
  const [bookQuery, setBookQuery] = useState("");
  const [selectedBookIds, setSelectedBookIds] = useState(new Set());
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [processing, setProcessing] = useState(false);
  const navigate = useNavigate();

  useEffect(() => {
    api.get("/plans").then(({ data }) => {
      setPlans(data);
      if (data[0]) {
        setForm((current) => ({ ...current, membershipPlanId: current.membershipPlanId || data[0].id }));
      }
    });
  }, []);

  useEffect(() => {
    if (!issueNow) return;
    api.get("/books", { params: { available: true } })
      .then(({ data }) => setAvailableBooks(data))
      .catch(() => setAvailableBooks([]));
  }, [issueNow]);

  const selectedPlan = plans.find((plan) => String(plan.id) === String(form.membershipPlanId));
  const borrowLimit = Math.max(1, Number(selectedPlan?.maxActiveBorrows || 2));

  function toggleBookSelection(bookId) {
    setError("");
    setMessage("");
    setSelectedBookIds((current) => {
      const next = new Set(current);
      if (next.has(bookId)) {
        next.delete(bookId);
        return next;
      }
      if (next.size >= borrowLimit) {
        setError(`This plan allows only ${borrowLimit} active books to be issued at once.`);
        return next;
      }
      next.add(bookId);
      return next;
    });
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setProcessing(true);
    try {
      setMessage("");
      setError("");
      const { data: created } = await api.post("/members", { ...form, membershipPlanId: Number(form.membershipPlanId) });

      let issued = 0;
      const failures = [];

      if (issueNow && selectedBookIds.size > 0) {
        if (!form.active) {
          failures.push("Member is inactive, so books cannot be issued.");
        } else {
          for (const bookId of Array.from(selectedBookIds)) {
            const book = availableBooks.find((b) => b.id === bookId);
            try {
              await api.post("/borrow-records/issue", { memberId: created.id, bookId });
              issued += 1;
            } catch (err) {
              failures.push(book?.title || `Book #${bookId}`);
            }
          }
        }
      }

      if (issueNow && selectedBookIds.size > 0) {
        const base = `Member created. Issued ${issued} book${issued === 1 ? "" : "s"}.`;
        setMessage(failures.length ? `${base} Failed: ${failures.join(", ")}.` : base);
      } else {
        setMessage("Member created successfully.");
      }

      setForm((current) => ({ ...initialForm, membershipPlanId: current.membershipPlanId }));
      setSelectedBookIds(new Set());
      setBookQuery("");
    } catch (err) {
      setMessage("");
      setError(err.response?.data?.message || "Unable to create member.");
    } finally {
      setProcessing(false);
    }
  }

  const filteredBooks = availableBooks.filter((book) => {
    if (!bookQuery.trim()) return true;
    const q = bookQuery.trim().toLowerCase();
    return String(book.title || "").toLowerCase().includes(q) || String(book.author || "").toLowerCase().includes(q);
  });

  return (
    <div className="workspace-grid">
      <section className="panel reveal-up">
        <div className="toolbar">
          <div>
            <p className="eyebrow">Member Entry</p>
            <h2>Add Member</h2>
          </div>
          <button type="button" className="secondary-button" onClick={() => navigate("/app/members")}>Back to Members</button>
        </div>

        <form className="grid-form" onSubmit={handleSubmit}>
          <input placeholder="Full name" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} required />
          <input placeholder="Email" type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} required />
          <input placeholder="Phone" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} required />
          <input type="date" value={form.joinDate} onChange={(e) => setForm({ ...form, joinDate: e.target.value })} />
          <select value={form.membershipPlanId} onChange={(e) => {
            setForm({ ...form, membershipPlanId: e.target.value });
            setSelectedBookIds(new Set());
          }}>
            {plans.map((plan) => (
              <option key={plan.id} value={plan.id}>{plan.name}</option>
            ))}
          </select>
          <select value={String(form.active)} onChange={(e) => setForm({ ...form, active: e.target.value === "true" })}>
            <option value="true">Active</option>
            <option value="false">Inactive</option>
          </select>

          <button type="submit" disabled={processing}>
            {processing ? "Creating..." : "Create Member"}
          </button>
        </form>

        {message && <p className="success">{message}</p>}
        {error && <p className="error">{error}</p>}
      </section>

      <section className="panel reveal-up delay-1">
        <div className="toolbar">
          <div>
            <p className="eyebrow">Optional</p>
            <h2>Issue books now</h2>
            <p className="auth-copy">
              If enabled, selected books will be issued immediately after the member is created (limit: {borrowLimit}).
            </p>
          </div>
          <label className="toggle-line">
            <input
              type="checkbox"
              checked={issueNow}
              onChange={(e) => {
                setIssueNow(e.target.checked);
                setSelectedBookIds(new Set());
                setBookQuery("");
              }}
            />
            Enable
          </label>
        </div>

        {issueNow ? (
          <>
            <input
              placeholder="Search available books by title or author"
              value={bookQuery}
              onChange={(e) => setBookQuery(e.target.value)}
            />
            <div className="table-wrap" style={{ marginTop: "1rem" }}>
              <table>
                <thead>
                  <tr>
                    <th />
                    <th>Book</th>
                    <th>Author</th>
                    <th>Available</th>
                  </tr>
                </thead>
                <tbody>
                  {filteredBooks.length ? filteredBooks.slice(0, 18).map((book) => (
                    <tr key={book.id}>
                      <td>
                        <input
                          type="checkbox"
                          checked={selectedBookIds.has(book.id)}
                          onChange={() => toggleBookSelection(book.id)}
                        />
                      </td>
                      <td>{book.title}</td>
                      <td>{book.author}</td>
                      <td>{book.availableCopies}</td>
                    </tr>
                  )) : (
                    <tr>
                      <td colSpan="4">No available books match your search.</td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
            <p className="auth-copy" style={{ marginTop: "0.8rem" }}>
              Selected: {selectedBookIds.size} / {borrowLimit}. Create the member to issue them.
            </p>
          </>
        ) : (
          <p className="auth-copy">Enable this option to pick books that will be issued immediately after creation.</p>
        )}
      </section>
    </div>
  );
}
