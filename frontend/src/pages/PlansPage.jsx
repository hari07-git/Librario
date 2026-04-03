import { useEffect, useState } from "react";
import api from "../services/api";

const initialForm = { name: "", durationInDays: 365, maxBorrowDays: 14, maxActiveBorrows: 2, fee: 0 };

export default function PlansPage() {
  const [plans, setPlans] = useState([]);
  const [form, setForm] = useState(initialForm);
  const [selectedId, setSelectedId] = useState(null);

  async function loadPlans() {
    const { data } = await api.get("/plans");
    setPlans(data);
  }

  useEffect(() => {
    loadPlans();
  }, []);

  async function handleSubmit(event) {
    event.preventDefault();
    const payload = {
      ...form,
      durationInDays: Number(form.durationInDays),
      maxBorrowDays: Number(form.maxBorrowDays),
      maxActiveBorrows: Number(form.maxActiveBorrows),
      fee: Number(form.fee)
    };
    if (selectedId) {
      await api.put(`/plans/${selectedId}`, payload);
    } else {
      await api.post("/plans", payload);
    }
    setForm(initialForm);
    setSelectedId(null);
    loadPlans();
  }

  async function deletePlan(id) {
    await api.delete(`/plans/${id}`);
    loadPlans();
  }

  return (
    <div className="workspace-grid">
      <section className="panel">
        <h2>Membership Plans</h2>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Name</th>
                <th>Duration</th>
                <th>Borrow Limit</th>
                <th>Active Books</th>
                <th>Fee</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {plans.map((plan) => (
                <tr key={plan.id}>
                  <td>{plan.name}</td>
                  <td>{plan.durationInDays} days</td>
                  <td>{plan.maxBorrowDays} days</td>
                  <td>{plan.maxActiveBorrows}</td>
                  <td>{plan.fee}</td>
                  <td className="actions">
                    <button onClick={() => {
                      setSelectedId(plan.id);
                      setForm(plan);
                    }}>Edit</button>
                    <button className="danger" onClick={() => deletePlan(plan.id)}>Delete</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      <section className="panel">
        <h2>{selectedId ? "Edit Plan" : "Create Plan"}</h2>
        <form className="grid-form" onSubmit={handleSubmit}>
          <input placeholder="Plan name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
          <input type="number" min="1" placeholder="Duration in days" value={form.durationInDays} onChange={(e) => setForm({ ...form, durationInDays: e.target.value })} />
          <input type="number" min="1" placeholder="Max borrow days" value={form.maxBorrowDays} onChange={(e) => setForm({ ...form, maxBorrowDays: e.target.value })} />
          <input type="number" min="1" placeholder="Max active borrows" value={form.maxActiveBorrows} onChange={(e) => setForm({ ...form, maxActiveBorrows: e.target.value })} />
          <input type="number" min="0" placeholder="Fee" value={form.fee} onChange={(e) => setForm({ ...form, fee: e.target.value })} />
          <button type="submit">{selectedId ? "Update Plan" : "Create Plan"}</button>
        </form>
      </section>
    </div>
  );
}
