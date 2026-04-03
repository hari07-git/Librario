import { useEffect, useState } from "react";
import api from "../services/api";

const initialForm = {
  fullName: "",
  email: "",
  phone: "",
  joinDate: "",
  membershipPlanId: "",
  active: true
};

export default function MembersPage() {
  const [members, setMembers] = useState([]);
  const [plans, setPlans] = useState([]);
  const [pendingApprovals, setPendingApprovals] = useState([]);
  const [pendingMembershipPurchases, setPendingMembershipPurchases] = useState([]);
  const [approvalPlans, setApprovalPlans] = useState({});
  const [query, setQuery] = useState("");
  const [form, setForm] = useState(initialForm);
  const [selectedId, setSelectedId] = useState(null);

  async function loadMembers() {
    const { data } = await api.get("/members", { params: query ? { query } : {} });
    setMembers(data);
  }

  async function loadPlans() {
    const { data } = await api.get("/plans");
    setPlans(data);
    if (!form.membershipPlanId && data[0]) {
      setForm((current) => ({ ...current, membershipPlanId: data[0].id }));
    }
  }

  async function loadPendingApprovals() {
    const { data } = await api.get("/users/pending-approvals");
    setPendingApprovals(data);
    setApprovalPlans((current) => {
      const next = { ...current };
      data.forEach((user) => {
        if (!next[user.id] && plans[0]) {
          next[user.id] = plans[0].id;
        }
      });
      return next;
    });
  }

  async function loadPendingMembershipPurchases() {
    const { data } = await api.get("/membership-purchases/pending");
    setPendingMembershipPurchases(data);
  }

  useEffect(() => {
    loadMembers();
    loadPlans();
  }, []);

  useEffect(() => {
    if (plans.length) {
      loadPendingApprovals();
      loadPendingMembershipPurchases();
    }
  }, [plans.length]);

  async function handleSubmit(event) {
    event.preventDefault();
    const payload = { ...form, membershipPlanId: Number(form.membershipPlanId) };
    if (selectedId) {
      await api.put(`/members/${selectedId}`, payload);
    } else {
      await api.post("/members", payload);
    }
    setForm(initialForm);
    setSelectedId(null);
    loadMembers();
  }

  function editMember(member) {
    setSelectedId(member.id);
    setForm({
      fullName: member.fullName,
      email: member.email,
      phone: member.phone,
      joinDate: member.joinDate || "",
      membershipPlanId: member.membershipPlan.id,
      active: member.active
    });
  }

  async function deleteMember(id) {
    await api.delete(`/members/${id}`);
    loadMembers();
  }

  async function approveMember(userId) {
    await api.post(`/users/pending-approvals/${userId}/approve`, { membershipPlanId: Number(approvalPlans[userId]) });
    loadPendingApprovals();
    loadMembers();
  }

  async function approveMembershipPurchase(purchaseId) {
    await api.post(`/membership-purchases/${purchaseId}/approve`);
    loadPendingMembershipPurchases();
    loadMembers();
  }

  async function rejectMembershipPurchase(purchaseId) {
    await api.post(`/membership-purchases/${purchaseId}/reject`);
    loadPendingMembershipPurchases();
  }

  const activeMembers = members.filter((member) => member.active).length;
  const premiumMembers = members.filter((member) => member.membershipPlan.name === "Premium").length;
  const expiredMembers = members.filter((member) => new Date(member.expiryDate) < new Date()).length;

  return (
    <div className="members-stack">
      <section className="panel reveal-up">
        <div className="toolbar">
          <div>
            <p className="eyebrow">Membership Management</p>
            <h2>Manage members, plans, and approvals</h2>
          </div>
          <button onClick={loadMembers}>Refresh</button>
        </div>

        <div className="cards">
          <article className="panel stat-card accent-navy">
            <span>Total Members</span>
            <strong>{members.length}</strong>
          </article>
          <article className="panel stat-card accent-teal">
            <span>Active</span>
            <strong>{activeMembers}</strong>
          </article>
          <article className="panel stat-card accent-amber">
            <span>Premium</span>
            <strong>{premiumMembers}</strong>
          </article>
          <article className="panel stat-card accent-red">
            <span>Expired</span>
            <strong>{expiredMembers}</strong>
          </article>
        </div>
      </section>

      <div className="members-layout">
        <section className="panel reveal-up delay-1">
          <div className="toolbar">
            <div>
              <p className="eyebrow">Membership Plan Settings</p>
              <h2>Plans overview</h2>
            </div>
          </div>
          <div className="plan-card-grid">
            {plans.map((plan) => (
              <article className="plan-card" key={plan.id}>
                <span>{plan.name} Plan</span>
                <strong>{plan.maxBorrowDays} days borrow window</strong>
                <p>Fee: Rs. {plan.fee}</p>
                <p>Validity: {plan.durationInDays} days</p>
              </article>
            ))}
          </div>
        </section>

        <section className="panel reveal-up delay-2">
          <div className="toolbar">
            <div>
              <p className="eyebrow">Pending Approvals</p>
              <h2>Assign plan and approve</h2>
            </div>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Member</th>
                  <th>Email</th>
                  <th>Plan</th>
                  <th>Verify</th>
                  <th>Approve</th>
                </tr>
              </thead>
              <tbody>
                {pendingApprovals.map((user) => (
                  <tr key={user.id}>
                    <td>{user.fullName}</td>
                    <td>{user.email}</td>
                    <td>
                      <select
                        value={approvalPlans[user.id] || plans[0]?.id || ""}
                        onChange={(e) => setApprovalPlans({ ...approvalPlans, [user.id]: e.target.value })}
                      >
                        {plans.map((plan) => (
                          <option key={plan.id} value={plan.id}>{plan.name}</option>
                        ))}
                      </select>
                    </td>
                    <td>{user.emailVerified ? "OTP verified" : "Pending OTP"}</td>
                    <td><button onClick={() => approveMember(user.id)}>Approve</button></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>
      </div>

      <section className="panel reveal-up delay-2">
        <div className="toolbar">
          <div>
            <p className="eyebrow">Membership Purchase Requests</p>
            <h2>Approve paid plans</h2>
          </div>
        </div>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Member</th>
                <th>Plan</th>
                <th>Amount</th>
                <th>Payment Ref</th>
                <th>Requested</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {pendingMembershipPurchases.length ? pendingMembershipPurchases.map((purchase) => (
                <tr key={purchase.id}>
                  <td>{purchase.userName}</td>
                  <td>{purchase.membershipPlanName}</td>
                  <td>Rs. {purchase.amount}</td>
                  <td>{purchase.paymentReference}</td>
                  <td>{purchase.requestedAt?.slice(0, 10)}</td>
                  <td className="actions">
                    <button onClick={() => approveMembershipPurchase(purchase.id)}>Approve</button>
                    <button className="secondary-button" onClick={() => rejectMembershipPurchase(purchase.id)}>Reject</button>
                  </td>
                </tr>
              )) : (
                <tr>
                  <td colSpan="6">No paid membership requests waiting for approval.</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </section>

      <div className="members-layout">
        <section className="panel reveal-up delay-2">
          <div className="toolbar">
            <h2>Members</h2>
            <div className="toolbar-inline">
              <input placeholder="Search by name or email" value={query} onChange={(e) => setQuery(e.target.value)} />
              <button onClick={loadMembers}>Search</button>
            </div>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Member</th>
                  <th>Email</th>
                  <th>Phone</th>
                  <th>Plan</th>
                  <th>Status</th>
                  <th>Joined</th>
                  <th>Expires</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {members.map((member) => (
                  <tr key={member.id}>
                    <td>{member.fullName}</td>
                    <td>{member.email}</td>
                    <td>{member.phone}</td>
                    <td>{member.membershipPlan.name}</td>
                    <td>{member.active ? "Active" : "Inactive"}</td>
                    <td>{member.joinDate}</td>
                    <td>{member.expiryDate}</td>
                    <td className="actions">
                      <button onClick={() => editMember(member)}>Edit</button>
                      <button className="danger" onClick={() => deleteMember(member.id)}>Delete</button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>

        <section className="panel reveal-up delay-3">
          <p className="eyebrow">Add Member</p>
          <h2>{selectedId ? "Edit Member" : "Create Manual Member"}</h2>
          <form className="grid-form" onSubmit={handleSubmit}>
            <input placeholder="Full name" value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} />
            <input placeholder="Email" type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
            <input placeholder="Phone" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
            <input type="date" value={form.joinDate} onChange={(e) => setForm({ ...form, joinDate: e.target.value })} />
            <select value={form.membershipPlanId} onChange={(e) => setForm({ ...form, membershipPlanId: e.target.value })}>
              {plans.map((plan) => (
                <option key={plan.id} value={plan.id}>{plan.name}</option>
              ))}
            </select>
            <select value={String(form.active)} onChange={(e) => setForm({ ...form, active: e.target.value === "true" })}>
              <option value="true">Active</option>
              <option value="false">Inactive</option>
            </select>
            <button type="submit">{selectedId ? "Update Member" : "Create Member"}</button>
          </form>
        </section>
      </div>
    </div>
  );
}
