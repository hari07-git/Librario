import { useEffect, useMemo, useState } from "react";
import { Link } from "react-router-dom";
import api from "../services/api";
import { useAuth } from "../context/AuthContext";
import { getBookCoverUrl, getCoverPlaceholderUrl } from "../utils/covers";

export default function BooksPage() {
  const { auth } = useAuth();
  const [books, setBooks] = useState([]);
  const [myRequests, setMyRequests] = useState([]);
  const [myReservations, setMyReservations] = useState([]);
  const [membershipOverview, setMembershipOverview] = useState({ activeMembership: null, latestPurchaseRequest: null });
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [toast, setToast] = useState(null);
  const [submittingRequestId, setSubmittingRequestId] = useState(null);
  const [submittingReservationId, setSubmittingReservationId] = useState(null);
  const [filters, setFilters] = useState({ title: "", author: "", category: "", available: "", sort: "title-asc" });

  const canManage = auth.roles.some((role) => ["ROLE_ADMIN", "ROLE_LIBRARIAN"].includes(role));
  const isMember = auth.roles.includes("ROLE_MEMBER");

  async function loadBooks() {
    const params = Object.fromEntries(
      Object.entries(filters)
        .filter(([key, value]) => key !== "sort" && value !== "")
    );
    const { data } = await api.get("/books", { params });
    setBooks(data);
  }

  async function loadMyRequests() {
    if (!isMember) {
      return;
    }
    try {
      const { data } = await api.get("/borrow-records/requests/my");
      setMyRequests(data);
    } catch (err) {
      if (err.response?.data?.message === "No approved membership found for this user.") {
        setMyRequests([]);
        return;
      }
      throw err;
    }
  }

  async function loadMembershipOverview() {
    if (!isMember) {
      return;
    }
    const { data } = await api.get("/membership-purchases/me");
    setMembershipOverview(data);
  }

  async function loadMyReservations() {
    if (!isMember) {
      return;
    }
    const { data } = await api.get("/reservations/me").catch(() => ({ data: [] }));
    setMyReservations(data);
  }

  useEffect(() => {
    loadBooks();
    loadMyRequests();
    loadMembershipOverview();
    loadMyReservations();
  }, []);

  useEffect(() => {
    if (!toast) return;
    const timer = setTimeout(() => setToast(null), 4200);
    return () => clearTimeout(timer);
  }, [toast]);

  const sortedBooks = useMemo(() => {
    const cloned = [...books];
    switch (filters.sort) {
      case "title-desc":
        return cloned.sort((a, b) => b.title.localeCompare(a.title));
      case "author-asc":
        return cloned.sort((a, b) => a.author.localeCompare(b.author));
      case "newest":
        return cloned.sort((a, b) => (b.publishedDate || "").localeCompare(a.publishedDate || ""));
      case "available":
        return cloned.sort((a, b) => b.availableCopies - a.availableCopies);
      default:
        return cloned.sort((a, b) => a.title.localeCompare(b.title));
    }
  }, [books, filters.sort]);

  const requestStatusByBookId = useMemo(() => (
    myRequests.reduce((accumulator, request) => {
      accumulator[request.bookId] = request.status;
      return accumulator;
    }, {})
  ), [myRequests]);

  const hasApprovedMembership = Boolean(membershipOverview.activeMembership);
  const hasPendingMembershipPurchase = membershipOverview.latestPurchaseRequest?.status === "PENDING";

  async function deleteBook(id) {
    await api.delete(`/books/${id}`);
    loadBooks();
  }

  async function toggleDamage(bookId, damaged) {
    await api.post(`/books/${bookId}/${damaged ? "restore" : "damage"}`);
    loadBooks();
  }

  async function requestBook(bookId) {
    if (!hasApprovedMembership) {
      setMessage("");
      setError("You need an approved membership before requesting books.");
      return;
    }
    setSubmittingRequestId(bookId);
    setMessage("");
    setError("");
    setToast(null);
    try {
      await api.post("/borrow-records/requests", { bookId });
      await loadMyRequests();
      const toastText = "Borrow request submitted. Wait for admin/librarian approval.";
      setToast(toastText);
      setMessage(`${toastText} Check Notifications for updates.`);
    } catch (err) {
      const backendMessage = err.response?.data?.message;
      setError(
        backendMessage === "No approved membership found for this user."
          ? "You need an approved membership before requesting books."
          : backendMessage || "Book request failed. Try again."
      );
    } finally {
      setSubmittingRequestId(null);
    }
  }

  async function reserveBook(bookId) {
    if (!hasApprovedMembership) {
      setMessage("");
      setError("You need an approved membership before reserving books.");
      return;
    }
    setSubmittingReservationId(bookId);
    setMessage("");
    setError("");
    try {
      await api.post("/reservations", { bookId });
      await loadMyReservations();
      setMessage("Reservation placed. Wait for staff approval. You will be notified when the book becomes available.");
    } catch (err) {
      setError(err.response?.data?.message || "Reservation failed. Try again.");
    } finally {
      setSubmittingReservationId(null);
    }
  }

  const reservationStatusByBookId = useMemo(() => (
    myReservations.reduce((accumulator, reservation) => {
      accumulator[reservation.bookId] = reservation.status;
      return accumulator;
    }, {})
  ), [myReservations]);

  return (
    <div className="books-layout books-layout-full">
      {toast && <div className="toast">{toast}</div>}
      <section className="panel reveal-up">
        <div className="toolbar">
          <div>
            <p className="eyebrow">Collection</p>
            <h2>Book Catalog</h2>
          </div>
          <div className="toolbar-inline">
            {canManage && <Link className="inline-cta" to="/app/books/new">Add Book</Link>}
            <button onClick={loadBooks}>Refresh</button>
          </div>
        </div>

        <div className="catalog-filters">
          <input placeholder="Search by title" value={filters.title} onChange={(e) => setFilters({ ...filters, title: e.target.value })} />
          <input placeholder="Author" value={filters.author} onChange={(e) => setFilters({ ...filters, author: e.target.value })} />
          <input placeholder="Category" value={filters.category} onChange={(e) => setFilters({ ...filters, category: e.target.value })} />
          <select value={filters.available} onChange={(e) => setFilters({ ...filters, available: e.target.value })}>
            <option value="">All availability</option>
            <option value="true">Available</option>
            <option value="false">Issued out</option>
          </select>
          <select value={filters.sort} onChange={(e) => setFilters({ ...filters, sort: e.target.value })}>
            <option value="title-asc">Title A-Z</option>
            <option value="title-desc">Title Z-A</option>
            <option value="author-asc">Author A-Z</option>
            <option value="newest">Newest First</option>
            <option value="available">Most Available</option>
          </select>
          <button onClick={loadBooks}>Apply</button>
        </div>

        <div className="book-grid">
          {sortedBooks.map((book) => (
            <article className="book-card" key={book.id}>
              <div className="book-cover-wrap">
                <img
                  src={getBookCoverUrl(book)}
                  alt={book.title}
                  className="book-cover"
                  loading="lazy"
                  referrerPolicy="no-referrer"
                  onError={(e) => {
                    const placeholder = getCoverPlaceholderUrl();
                    if (e.currentTarget.src.endsWith(placeholder)) return;
                    e.currentTarget.src = placeholder;
                  }}
                />
                <span className={`availability-pill ${book.available ? "available" : "unavailable"}`}>
                  {book.availableCopies} available
                </span>
              </div>
              <div className="book-card-body">
                <p className="book-meta">{book.author}</p>
                <h3>{book.title}</h3>
                <p className="book-description">{book.description}</p>
                <div className="book-tags">
                  {book.categories.map((category) => (
                    <span key={category}>{category}</span>
                  ))}
                  {book.damaged && <span>Damaged</span>}
                </div>
                <div className="book-card-actions">
                  {canManage ? (
                    <>
                      <Link className="inline-cta" to={`/app/books/new?edit=${book.id}`}>Edit</Link>
                      <button className="secondary-button" onClick={() => toggleDamage(book.id, book.damaged)}>
                        {book.damaged ? "Restore" : "Mark Damaged"}
                      </button>
                      <button className="danger" onClick={() => deleteBook(book.id)}>Delete</button>
                    </>
                  ) : (
                    <>
                      <button
                        onClick={() => {
                          setMessage("");
                          setError("");
                          setToast(null);
                          requestBook(book.id);
                        }}
                        disabled={
                          book.damaged ||
                          submittingRequestId === book.id ||
                          requestStatusByBookId[book.id] === "PENDING" ||
                          hasPendingMembershipPurchase
                        }
                      >
                        {book.damaged
                          ? "Unavailable"
                          : !hasApprovedMembership
                          ? hasPendingMembershipPurchase
                            ? "Membership approval pending"
                            : "Buy membership to borrow"
                          : requestStatusByBookId[book.id] === "PENDING"
                            ? "Request pending"
                            : submittingRequestId === book.id
                              ? "Sending..."
                              : "Borrow Book"}
                      </button>
                      <button
                        className="secondary-button"
                        type="button"
                        onClick={() => {
                          setMessage("");
                          setError("");
                          reserveBook(book.id);
                        }}
                        disabled={
                          book.damaged ||
                          book.availableCopies > 0 ||
                          submittingReservationId === book.id ||
                          Boolean(reservationStatusByBookId[book.id]) ||
                          hasPendingMembershipPurchase
                        }
                      >
                        {book.availableCopies > 0
                          ? "Available"
                          : reservationStatusByBookId[book.id]
                            ? `Reserved: ${reservationStatusByBookId[book.id]}`
                            : submittingReservationId === book.id
                              ? "Reserving..."
                              : "Reserve"}
                      </button>
                    </>
                  )}
                </div>
              </div>
            </article>
          ))}
        </div>
        {!canManage && (
          <section className="member-books-footer">
            {message && <p className="success helper-copy">{message}</p>}
            {error && <p className="error helper-copy">{error}</p>}
            {error === "You need an approved membership before requesting books." && (
              <p className="helper-copy">
                <Link to="/app/membership">Buy a membership plan</Link> and wait for admin approval before borrowing.
              </p>
            )}
            {error === "You need an approved membership before reserving books." && (
              <p className="helper-copy">
                <Link to="/app/membership">Buy a membership plan</Link> and wait for admin approval before reserving.
              </p>
            )}
            <p className="helper-copy auth-copy">
              {hasApprovedMembership
                ? "After requesting a book, wait for librarian or admin approval. Track issued books and request status in My Books."
                : "You can browse the full catalog without membership. Buy membership only when you want to borrow."}
            </p>
          </section>
        )}
      </section>
    </div>
  );
}
