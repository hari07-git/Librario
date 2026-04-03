import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import api from "../services/api";

const avatarOptions = [
  "https://api.dicebear.com/9.x/adventurer/svg?seed=reader-one",
  "https://api.dicebear.com/9.x/adventurer/svg?seed=reader-two",
  "https://api.dicebear.com/9.x/adventurer/svg?seed=reader-three",
  "https://api.dicebear.com/9.x/adventurer/svg?seed=reader-four"
];

const passwordRule = /^(?=.*[A-Za-z])(?=.*\d).{8,}$/;

export default function RegisterPage() {
  const navigate = useNavigate();
  const [form, setForm] = useState({
    fullName: "",
    email: "",
    password: "",
    confirmPassword: "",
    phone: "",
    bio: "",
    avatarUrl: avatarOptions[0],
    roles: ["MEMBER"]
  });
  const [otp, setOtp] = useState("");
  const [step, setStep] = useState("register");
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const [showPassword, setShowPassword] = useState(false);

  async function handleRegister(event) {
    event.preventDefault();
    if (form.password !== form.confirmPassword) {
      setError("Password and confirm password must match.");
      return;
    }
    if (!passwordRule.test(form.password)) {
      setError("Password must be at least 8 characters and include letters and numbers.");
      return;
    }

    try {
      const { data } = await api.post("/auth/register", {
        fullName: form.fullName,
        email: form.email,
        password: form.password,
        phone: form.phone,
        bio: form.bio,
        avatarUrl: form.avatarUrl,
        roles: form.roles
      });
      setMessage(data.message);
      setError("");
      setStep("otp");
    } catch (err) {
      setError(err.response?.data?.message || "Registration failed");
    }
  }

  async function handleVerifyOtp(event) {
    event.preventDefault();
    try {
      const { data } = await api.post("/auth/register/verify-otp", { email: form.email, otp });
      setMessage(data.message);
      setError("");
    } catch (err) {
      setError(err.response?.data?.message || "OTP verification failed");
      return;
    }
  }

  async function resendOtp() {
    const { data } = await api.post("/auth/register/resend-otp", { email: form.email });
    setMessage(data.message);
  }

  return (
    <div className="auth-shell">
      <div className="panel auth-panel auth-panel-wide">
        {step === "register" ? (
          <form className="register-grid" onSubmit={handleRegister}>
            <div>
              <p className="eyebrow">Member Registration</p>
              <h1>Create your library account</h1>
              <p className="auth-copy">Verify your email with OTP. After login, you can buy a membership plan and wait for admin approval.</p>
            </div>
            <input placeholder="Full name" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} />
            <input placeholder="Email" type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
            <div className="password-stack">
              <input
                placeholder="Password"
                type={showPassword ? "text" : "password"}
                value={form.password}
                onChange={(e) => setForm({ ...form, password: e.target.value })}
              />
              <label className="toggle-line">
                <input type="checkbox" checked={showPassword} onChange={(e) => setShowPassword(e.target.checked)} />
                Show password
              </label>
            </div>
            <input
              placeholder="Confirm password"
              type={showPassword ? "text" : "password"}
              value={form.confirmPassword}
              onChange={(e) => setForm({ ...form, confirmPassword: e.target.value })}
            />
            <input placeholder="Phone" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
            <textarea className="full-span" placeholder="Short bio" value={form.bio} onChange={(e) => setForm({ ...form, bio: e.target.value })} />
            <p className="helper-copy full-span">Password rule: minimum 8 characters with letters and numbers.</p>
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
            {error && <p className="error full-span">{error}</p>}
            <button type="submit">Send OTP</button>
            <Link to="/login">Back to login</Link>
          </form>
        ) : (
          <form onSubmit={handleVerifyOtp}>
            <p className="eyebrow">Email Verification</p>
            <h1>Enter the OTP</h1>
            <p className="auth-copy">{message || "Check your email for the verification code."}</p>
            <input placeholder="6-digit OTP" value={otp} onChange={(e) => setOtp(e.target.value)} />
            {error && <p className="error">{error}</p>}
            <button type="submit">Verify Email</button>
            <button type="button" className="secondary-button" onClick={resendOtp}>Resend OTP</button>
            <button type="button" className="secondary-button" onClick={() => navigate("/login")}>Go to Login</button>
          </form>
        )}
      </div>
    </div>
  );
}
