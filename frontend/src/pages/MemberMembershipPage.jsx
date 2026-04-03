import { useEffect, useState } from "react";
import api from "../services/api";

const paymentFormDefaults = {
  accountHolder: "",
  upiId: "",
  mobile: ""
};

export default function MemberMembershipPage() {
  const [plans, setPlans] = useState([]);
  const [overview, setOverview] = useState({ activeMembership: null, latestPurchaseRequest: null });
  const [history, setHistory] = useState([]);
  const [selectedPlan, setSelectedPlan] = useState(null);
  const [paymentForm, setPaymentForm] = useState(paymentFormDefaults);
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [processing, setProcessing] = useState(false);

  async function loadPage() {
    const [plansResponse, overviewResponse, historyResponse] = await Promise.all([
      api.get("/plans"),
      api.get("/membership-purchases/me"),
      api.get("/membership-purchases/me/history")
    ]);
    setPlans(plansResponse.data);
    setOverview(overviewResponse.data);
    setHistory(historyResponse.data);
  }

  useEffect(() => {
    loadPage();
  }, []);

  async function handleDemoPayment(event) {
    event.preventDefault();
    if (!selectedPlan) {
      return;
    }
    setProcessing(true);
    setMessage("");
    setError("");
    try {
      const { data } = await api.post("/membership-purchases", {
        membershipPlanId: selectedPlan.id
      });
      setMessage(
        `Demo payment recorded with ${data.paymentReference}. Your membership purchase is now waiting for admin approval.`
      );
      setSelectedPlan(null);
      setPaymentForm(paymentFormDefaults);
      await loadPage();
    } catch (err) {
      setError(err.response?.data?.message || "Unable to submit membership payment right now.");
    } finally {
      setProcessing(false);
    }
  }

  const pendingRequest = overview.latestPurchaseRequest?.status === "PENDING" ? overview.latestPurchaseRequest : null;

  return (
    <div className="members-stack">
      <section className="panel reveal-up">
        <div className="toolbar">
          <div>
            <p className="eyebrow">Membership Access</p>
            <h2>Buy a plan and wait for admin approval</h2>
          </div>
          <button onClick={loadPage}>Refresh</button>
        </div>

        <div className="cards">
          <article className="panel stat-card accent-teal">
            <span>Current Membership</span>
            <strong>{overview.activeMembership?.membershipPlan?.name || "Not active"}</strong>
          </article>
          <article className="panel stat-card accent-amber">
            <span>Approval Status</span>
            <strong>{pendingRequest ? "Waiting for admin" : overview.activeMembership ? "Approved" : "Not purchased"}</strong>
          </article>
          <article className="panel stat-card accent-navy">
            <span>Expiry Date</span>
            <strong>{overview.activeMembership?.expiryDate || "-"}</strong>
          </article>
        </div>

        {message && <p className="success">{message}</p>}
        {error && <p className="error">{error}</p>}
        {pendingRequest && (
          <p className="auth-copy">
            Your last payment for the {pendingRequest.membershipPlanName} plan is waiting for admin approval. Book access will unlock after approval.
          </p>
        )}
      </section>

      <div className="members-layout">
        <section className="panel reveal-up delay-1">
          <div className="toolbar">
            <div>
              <p className="eyebrow">Plans</p>
              <h2>Choose your membership</h2>
            </div>
          </div>
          <div className="plan-card-grid">
            {plans.map((plan) => (
              <article className="plan-card membership-plan-card" key={plan.id}>
                <span>{plan.name}</span>
                <strong>Rs. {plan.fee}</strong>
                <p>{plan.durationInDays} days validity</p>
                <p>{plan.maxBorrowDays} days borrow window</p>
                <p>{plan.maxActiveBorrows} active books</p>
                <button
                  onClick={() => {
                    setSelectedPlan(plan);
                    setMessage("");
                    setError("");
                  }}
                  disabled={Boolean(pendingRequest)}
                >
                  {pendingRequest ? "Approval pending" : "Buy with Razorpay Demo"}
                </button>
              </article>
            ))}
          </div>
        </section>

        <section className="panel reveal-up delay-2">
          <p className="eyebrow">Demo Checkout</p>
          <h2>{selectedPlan ? `${selectedPlan.name} plan payment` : "Select a plan to continue"}</h2>
          {selectedPlan ? (
            <form className="grid-form" onSubmit={handleDemoPayment}>
              <div className="full-span checkout-card">
                <div className="checkout-header">
                  <div>
                    <span className="eyebrow">Razorpay Demo</span>
                    <h3>{selectedPlan.name}</h3>
                  </div>
                  <strong>Rs. {selectedPlan.fee}</strong>
                </div>
                <p className="auth-copy">
                  This is a temporary demo payment page. After you complete this step, the payment will be marked as submitted and an admin must approve the membership.
                </p>
              </div>
              <input
                placeholder="Account holder name"
                value={paymentForm.accountHolder}
                onChange={(e) => setPaymentForm({ ...paymentForm, accountHolder: e.target.value })}
                required
              />
              <input
                placeholder="UPI ID"
                value={paymentForm.upiId}
                onChange={(e) => setPaymentForm({ ...paymentForm, upiId: e.target.value })}
                required
              />
              <input
                placeholder="Mobile number"
                value={paymentForm.mobile}
                onChange={(e) => setPaymentForm({ ...paymentForm, mobile: e.target.value })}
                required
              />
              <div className="full-span payment-rail">
                <div className="payment-chip active">UPI</div>
                <div className="payment-chip">Card</div>
                <div className="payment-chip">Netbanking</div>
              </div>
              <button type="submit" disabled={processing}>
                {processing ? "Processing..." : `Pay Rs. ${selectedPlan.fee}`}
              </button>
            </form>
          ) : (
            <p className="auth-copy">Pick a plan on the left to open the demo Razorpay-style payment form.</p>
          )}
        </section>
      </div>

      <section className="panel reveal-up delay-3">
        <p className="eyebrow">Purchase History</p>
        <h2>Membership payment requests</h2>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Plan</th>
                <th>Status</th>
                <th>Reference</th>
                <th>Requested</th>
              </tr>
            </thead>
            <tbody>
              {history.length ? history.map((entry) => (
                <tr key={entry.id}>
                  <td>{entry.membershipPlanName}</td>
                  <td>{entry.status}</td>
                  <td>{entry.paymentReference}</td>
                  <td>{entry.requestedAt?.slice(0, 10)}</td>
                </tr>
              )) : (
                <tr>
                  <td colSpan="4">No membership payments yet.</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  );
}
