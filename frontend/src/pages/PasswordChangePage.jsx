import { useState } from "react";
import api from "../services/api";

export default function PasswordChangePage() {
  const [form, setForm] = useState({ currentPassword: "", newPassword: "" });
  const [message, setMessage] = useState("");

  async function handleSubmit(event) {
    event.preventDefault();
    const { data } = await api.post("/auth/password-change", form);
    setMessage(data.message);
    setForm({ currentPassword: "", newPassword: "" });
  }

  return (
    <section className="panel">
      <h2>Change Password</h2>
      <form className="grid-form" onSubmit={handleSubmit}>
        <input
          placeholder="Current password"
          type="password"
          value={form.currentPassword}
          onChange={(e) => setForm({ ...form, currentPassword: e.target.value })}
        />
        <input
          placeholder="New password"
          type="password"
          value={form.newPassword}
          onChange={(e) => setForm({ ...form, newPassword: e.target.value })}
        />
        <button type="submit">Update password</button>
      </form>
      {message && <p className="success">{message}</p>}
    </section>
  );
}
