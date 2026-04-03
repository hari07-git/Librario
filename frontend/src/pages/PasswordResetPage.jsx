import { useEffect, useState } from "react";
import { useSearchParams } from "react-router-dom";
import { Link } from "react-router-dom";
import api from "../services/api";

export default function PasswordResetPage() {
  const [searchParams] = useSearchParams();
  const [email, setEmail] = useState("");
  const [token, setToken] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [message, setMessage] = useState("");

  useEffect(() => {
    const tokenFromUrl = searchParams.get("token");
    if (tokenFromUrl) {
      setToken(tokenFromUrl);
    }
  }, [searchParams]);

  async function requestReset(event) {
    event.preventDefault();
    const { data } = await api.post("/auth/password-reset/request", { email });
    setMessage(data.message);
  }

  async function confirmReset(event) {
    event.preventDefault();
    const { data } = await api.post("/auth/password-reset/confirm", { token, newPassword });
    setMessage(data.message);
  }

  return (
    <div className="auth-shell">
      <div className="panel auth-panel two-column">
        <form onSubmit={requestReset}>
          <p className="eyebrow">Reset Password</p>
          <h1>Request token</h1>
          <input placeholder="Email" type="email" value={email} onChange={(e) => setEmail(e.target.value)} />
          <button type="submit">Generate token</button>
        </form>
        <form onSubmit={confirmReset}>
          <p className="eyebrow">Apply token</p>
          <h1>Set new password</h1>
          <input placeholder="Reset token" value={token} onChange={(e) => setToken(e.target.value)} />
          <input placeholder="New password" type="password" value={newPassword} onChange={(e) => setNewPassword(e.target.value)} />
          <button type="submit">Reset password</button>
        </form>
        {message && <p className="success">{message}</p>}
        <Link to="/login">Back to login</Link>
      </div>
    </div>
  );
}
