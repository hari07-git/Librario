import { useState } from "react";
import api from "../services/api";

const avatarOptions = [
  "https://api.dicebear.com/9.x/adventurer/svg?seed=librarian-one",
  "https://api.dicebear.com/9.x/adventurer/svg?seed=librarian-two",
  "https://api.dicebear.com/9.x/adventurer/svg?seed=librarian-three"
];

export default function CreateLibrarianPage() {
  const [form, setForm] = useState({
    fullName: "",
    email: "",
    password: "",
    phone: "",
    bio: "",
    avatarUrl: avatarOptions[0]
  });
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");

  async function handleSubmit(event) {
    event.preventDefault();
    try {
      const { data } = await api.post("/users/librarians", form);
      setMessage(`Librarian created for ${data.fullName}. Welcome email sent with login credentials.`);
      setError("");
      setForm({
        fullName: "",
        email: "",
        password: "",
        phone: "",
        bio: "",
        avatarUrl: avatarOptions[0]
      });
    } catch (err) {
      setMessage("");
      setError(err.response?.data?.message || "Unable to create librarian.");
    }
  }

  return (
    <section className="panel reveal-up">
        <p className="eyebrow">Admin Access</p>
        <h2>Create Librarian</h2>
        <p className="auth-copy">Librarians created here are active immediately. They receive an email with their role and temporary login credentials.</p>
        <form className="grid-form" onSubmit={handleSubmit}>
          <input placeholder="Full name" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} />
          <input placeholder="Email" type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
          <input placeholder="Temporary password" type="password" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} />
          <input placeholder="Phone" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
          <textarea className="full-span" placeholder="Short bio" value={form.bio} onChange={(e) => setForm({ ...form, bio: e.target.value })} />
          <div className="full-span avatar-grid">
            {avatarOptions.map((avatar) => (
              <button
                type="button"
                key={avatar}
                className={`avatar-choice ${form.avatarUrl === avatar ? "active" : ""}`}
                onClick={() => setForm({ ...form, avatarUrl: avatar })}
              >
                <img src={avatar} alt="avatar option" />
              </button>
            ))}
          </div>
          <button type="submit">Create Librarian</button>
        </form>
        {message && <p className="success">{message}</p>}
        {error && <p className="error">{error}</p>}
    </section>
  );
}
