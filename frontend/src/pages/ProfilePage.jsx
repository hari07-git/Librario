import { useEffect, useState } from "react";
import api from "../services/api";
import { useAuth } from "../context/AuthContext";
import { formatRoles } from "../utils/roles";

const avatarOptions = [
  "https://api.dicebear.com/9.x/adventurer/svg?seed=reader-one",
  "https://api.dicebear.com/9.x/adventurer/svg?seed=librarian-one",
  "https://api.dicebear.com/9.x/adventurer/svg?seed=admin-one",
  "https://api.dicebear.com/9.x/adventurer/svg?seed=reader-four"
];

export default function ProfilePage() {
  const { auth, login, logout } = useAuth();
  const [form, setForm] = useState({ fullName: "", phone: "", bio: "", avatarUrl: avatarOptions[0] });
  const [message, setMessage] = useState("");
  const [deleteConfirm, setDeleteConfirm] = useState("");
  const [deletePassword, setDeletePassword] = useState("");
  const [deleteError, setDeleteError] = useState("");

  useEffect(() => {
    api.get("/users/me").then(({ data }) => {
      setForm({
        fullName: data.fullName || "",
        phone: data.phone || "",
        bio: data.bio || "",
        avatarUrl: data.avatarUrl || avatarOptions[0]
      });
    });
  }, []);

  async function handleSubmit(event) {
    event.preventDefault();
    const { data } = await api.put("/users/me", form);
    login({ ...auth, fullName: data.fullName, phone: data.phone, bio: data.bio, avatarUrl: data.avatarUrl, roles: [...data.roles] });
    setMessage("Profile updated.");
  }

  async function handleDeleteAccount() {
    if (deleteConfirm !== "DELETE") {
      setDeleteError("Type DELETE to confirm account removal.");
      return;
    }

    try {
      await api.post("/users/me/delete", { currentPassword: deletePassword, confirm: deleteConfirm });
      logout();
      window.location.href = "/";
    } catch (err) {
      setDeleteError(err.response?.data?.message || "Unable to delete account right now.");
    }
  }

  const roleLabel = auth.roles.includes("ROLE_ADMIN")
    ? "Administrator"
    : auth.roles.includes("ROLE_LIBRARIAN")
      ? "Librarian"
      : "Member";
  const roleLabels = formatRoles(auth.roles);

  return (
    <div className="profile-stack">
      <div className="workspace-grid profile-layout">
      <section className="panel reveal-up profile-summary-card">
        <p className="eyebrow">Profile</p>
        <h2>{roleLabel} Identity</h2>
        <div className="profile-hero">
          <img src={form.avatarUrl} alt={form.fullName} className="profile-avatar-large" />
          <div>
            <strong>{form.fullName || auth.fullName}</strong>
            <p>{auth.email}</p>
            <div className="role-badge-row">
              <span className="role-pill">{roleLabel}</span>
              {roleLabels.filter((item) => item !== roleLabel).map((item) => (
                <span key={item} className="role-chip">{item}</span>
              ))}
            </div>
          </div>
        </div>
        <p className="profile-role-copy">
          {roleLabel === "Administrator" && "You can manage plans, create librarians, and oversee the full system."}
          {roleLabel === "Librarian" && "You can handle catalog, member records, and circulation operations."}
          {roleLabel === "Member" && "You can maintain your profile and access reader-facing account features."}
        </p>
      </section>

      <section className="panel reveal-up delay-1">
        <h2>Edit Profile</h2>
        <form className="grid-form" onSubmit={handleSubmit}>
          <input placeholder="Full name" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} />
          <input placeholder="Phone" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
          <textarea className="full-span" placeholder="Bio" value={form.bio} onChange={(e) => setForm({ ...form, bio: e.target.value })} />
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
          <button type="submit">Save Profile</button>
        </form>
        {message && <p className="success">{message}</p>}
      </section>
      </div>

      <section className="panel reveal-up delay-2 danger-zone">
        <p className="eyebrow">Danger Zone</p>
        <h2>Delete account</h2>
        <p className="auth-copy">
          This permanently removes your profile, membership records, payment requests, borrow history, and account access.
        </p>
        <input
          type="password"
          placeholder="Current password"
          value={deletePassword}
          onChange={(e) => {
            setDeletePassword(e.target.value);
            setDeleteError("");
          }}
        />
        <input
          placeholder='Type DELETE to confirm'
          value={deleteConfirm}
          onChange={(e) => {
            setDeleteConfirm(e.target.value);
            setDeleteError("");
          }}
        />
        {deleteError && <p className="error">{deleteError}</p>}
        <button className="danger" type="button" onClick={handleDeleteAccount}>Delete Account</button>
      </section>
    </div>
  );
}
