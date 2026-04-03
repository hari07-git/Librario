import { useEffect, useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import api from "../services/api";

const initialForm = {
  title: "",
  author: "",
  publisher: "",
  isbn: "",
  coverImageUrl: "",
  publishedDate: "",
  description: "",
  totalCopies: 1,
  lowStockThreshold: 2,
  damaged: false,
  categories: ""
};

export default function AddBookPage() {
  const [form, setForm] = useState(initialForm);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const editId = searchParams.get("edit");

  useEffect(() => {
    if (!editId) {
      return;
    }
    api.get(`/books/${editId}`).then(({ data }) => {
      setForm({
        ...data,
        publishedDate: data.publishedDate || "",
        categories: data.categories.join(", ")
      });
    });
  }, [editId]);

  async function handleSubmit(event) {
    event.preventDefault();
    try {
      const payload = {
        ...form,
        totalCopies: Number(form.totalCopies),
        lowStockThreshold: Number(form.lowStockThreshold),
        categories: form.categories.split(",").map((item) => item.trim()).filter(Boolean)
      };
      if (editId) {
        await api.put(`/books/${editId}`, payload);
      } else {
        await api.post("/books", payload);
      }
      setMessage(editId ? "Book updated successfully." : "Book created successfully.");
      setError("");
      if (!editId) {
        setForm(initialForm);
      }
    } catch (err) {
      setMessage("");
      setError(err.response?.data?.message || `Unable to ${editId ? "update" : "create"} book.`);
    }
  }

  return (
    <section className="panel reveal-up">
      <div className="toolbar">
        <div>
          <p className="eyebrow">Catalog Entry</p>
          <h2>{editId ? "Edit Book" : "Add Book"}</h2>
        </div>
        <button type="button" className="secondary-button" onClick={() => navigate("/app/books")}>Back to Books</button>
      </div>
      <form className="grid-form" onSubmit={handleSubmit}>
        <input placeholder="Title" value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} />
        <input placeholder="Author" value={form.author} onChange={(e) => setForm({ ...form, author: e.target.value })} />
        <input placeholder="Publisher" value={form.publisher} onChange={(e) => setForm({ ...form, publisher: e.target.value })} />
        <input placeholder="ISBN" value={form.isbn} onChange={(e) => setForm({ ...form, isbn: e.target.value })} />
        <input placeholder="Cover image URL" value={form.coverImageUrl} onChange={(e) => setForm({ ...form, coverImageUrl: e.target.value })} />
        <input type="date" value={form.publishedDate} onChange={(e) => setForm({ ...form, publishedDate: e.target.value })} />
        <input type="number" min="1" placeholder="Total copies" value={form.totalCopies} onChange={(e) => setForm({ ...form, totalCopies: e.target.value })} />
        <input type="number" min="0" placeholder="Low stock threshold" value={form.lowStockThreshold} onChange={(e) => setForm({ ...form, lowStockThreshold: e.target.value })} />
        <select value={String(form.damaged)} onChange={(e) => setForm({ ...form, damaged: e.target.value === "true" })}>
          <option value="false">Available for circulation</option>
          <option value="true">Damaged / restricted</option>
        </select>
        <input className="full-span" placeholder="Categories (comma separated)" value={form.categories} onChange={(e) => setForm({ ...form, categories: e.target.value })} />
        <textarea className="full-span" placeholder="Description" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
        <button type="submit">{editId ? "Update Book" : "Create Book"}</button>
      </form>
      {message && <p className="success">{message}</p>}
      {error && <p className="error">{error}</p>}
    </section>
  );
}
