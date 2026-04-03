import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import api from "../services/api";
import { useAuth } from "../context/AuthContext";

export default function LoginPage() {
  const navigate = useNavigate();
  const { login } = useAuth();
  const [form, setForm] = useState({ email: "", password: "" });
  const [error, setError] = useState("");
  const [showPassword, setShowPassword] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    try {
      const payload = {
        email: String(form.email || "").trim().toLowerCase(),
        // Avoid accidental trailing spaces from copy/paste.
        password: String(form.password || "").trim()
      };
      const { data } = await api.post("/auth/login", payload);
      login(data);
      navigate("/app");
    } catch (err) {
      if (!err.response) {
        setError("Backend not reachable. Start the backend on http://localhost:8080 and try again.");
        return;
      }
      if (err.response?.status === 401 || err.response?.status === 403) {
        setError(err.response?.data?.message || "Invalid email or password.");
        return;
      }
      setError(err.response?.data?.message || "Login failed");
    }
  }

  return (
    <div className="auth-shell">
      <form className="panel auth-panel" onSubmit={handleSubmit}>
        <p className="eyebrow">Welcome Back</p>
        <h1>Librario Login</h1>
        <p className="auth-copy">Sign in to manage books, memberships, or your personal reading account.</p>
        <input placeholder="Email" type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
        <input placeholder="Password" type={showPassword ? "text" : "password"} value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} />
        <label className="toggle-line">
          <input type="checkbox" checked={showPassword} onChange={(e) => setShowPassword(e.target.checked)} />
          Show password
        </label>
        {error && <p className="error">{error}</p>}
        <button type="submit">Login</button>
        <div className="auth-links">
          <Link to="/">Back to landing</Link>
          <Link to="/register">Create account</Link>
          <Link to="/password-reset">Forgot password?</Link>
        </div>
      </form>
    </div>
  );
}
