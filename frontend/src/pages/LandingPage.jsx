import { Link } from "react-router-dom";
import { useMemo, useState } from "react";
import ChatBotWidget from "../components/ChatBotWidget";

export default function LandingPage() {
  const [role, setRole] = useState("member");
  const roleCopy = useMemo(() => {
    if (role === "admin") {
      return {
        title: "Admin control without spreadsheet chaos.",
        items: [
          "Approve memberships and borrow requests from one queue.",
          "Create librarians, manage plans, and review reports.",
          "Track unpaid fines, low stock alerts, and damaged books."
        ]
      };
    }
    if (role === "librarian") {
      return {
        title: "Librarian operations built for daily flow.",
        items: [
          "Manage catalog quality, stock, and categories.",
          "Issue, renew, return, and process damaged reports.",
          "Handle reservations, approvals, and notifications."
        ]
      };
    }
    return {
      title: "Members browse freely. Borrow only when ready.",
      items: [
        "Search catalog with covers, filters, and availability.",
        "Buy membership only when you want to borrow.",
        "Track requests, due dates, overdues, and payments."
      ]
    };
  }, [role]);

  return (
    <div className="landing-shell">
      <header className="landing-nav landing-nav-sticky">
        <div className="landing-container landing-nav-inner">
          <div className="landing-brand-block">
            <div className="landing-brand">Librario</div>
            <span className="landing-brand-tag">Library OS</span>
          </div>
          <nav className="landing-nav-links">
            <a href="#product">Product</a>
            <a href="#workflows">Workflows</a>
            <a href="#faq">FAQ</a>
            <a href="#contact">Contact</a>
          </nav>
          <div className="landing-actions">
            <Link to="/login" className="landing-link">Login</Link>
            <Link to="/register" className="landing-cta">Get started</Link>
          </div>
        </div>
      </header>

      <main className="landing-container">
      <section className="landing-hero-v2" id="product">
        <div className="landing-hero-inner reveal-up">
          <div className="landing-hero-copy">
            <div className="landing-pill">
              <span className="landing-pill-dot" />
              Approval-driven library workflows
            </div>
            <h1>
              A modern library platform for browsing, memberships, and circulation.
            </h1>
            <p className="landing-lede">
              Librario keeps discovery open and operations controlled: members browse first,
              pay only when borrowing, and staff approvals keep access secure and organized.
            </p>
            <div className="landing-hero-actions">
              <Link to="/register" className="landing-cta">Create account</Link>
              <Link to="/login" className="landing-cta landing-cta-ghost">Staff login</Link>
            </div>
            <div className="landing-trust">
              <div className="landing-trust-item">
                <span className="landing-mini-badge">OTP</span>
                <span>Email verification for members</span>
              </div>
              <div className="landing-trust-item">
                <span className="landing-mini-badge">Fines</span>
                <span>Overdue tracking at Rs. 20/day</span>
              </div>
              <div className="landing-trust-item">
                <span className="landing-mini-badge">Roles</span>
                <span>Admin, librarian, member experiences</span>
              </div>
            </div>
          </div>

          <div className="landing-hero-visual">
            <div className="landing-visual-card landing-visual-card-primary">
              <div className="landing-visual-header">
                <span className="landing-mini-badge dark">Dashboard</span>
                <span className="landing-visual-title">Command Center</span>
              </div>
              <div className="landing-stat-grid">
                <div className="landing-stat">
                  <span>Active loans</span>
                  <strong>12</strong>
                </div>
                <div className="landing-stat">
                  <span>Overdues</span>
                  <strong>3</strong>
                </div>
                <div className="landing-stat">
                  <span>Approvals</span>
                  <strong>5</strong>
                </div>
              </div>
              <div className="landing-spark">
                <div className="landing-spark-line" />
                <div className="landing-spark-line" />
                <div className="landing-spark-line" />
              </div>
              <div className="landing-visual-footer">
                <span className="landing-dot ok" />
                Daily reminders + in-app notifications
              </div>
            </div>

            <div className="landing-visual-card landing-visual-card-secondary">
              <div className="landing-visual-header">
                <span className="landing-mini-badge">Checkout</span>
                <span className="landing-visual-title">Razorpay Demo</span>
              </div>
              <p className="landing-visual-copy">
                Demo payments for membership purchases, damage fees, and overdue fines with receipt tracking.
              </p>
              <div className="landing-visual-footer">
                <span className="landing-dot warn" />
                Approval required to activate access
              </div>
            </div>
          </div>
        </div>

        <div className="landing-metrics reveal-up delay-1">
          <div className="landing-metric">
            <strong>Catalog</strong>
            <span>Covers, filters, categories</span>
          </div>
          <div className="landing-metric">
            <strong>Approvals</strong>
            <span>Borrow + membership queues</span>
          </div>
          <div className="landing-metric">
            <strong>Reservations</strong>
            <span>Pickup window + expiry</span>
          </div>
          <div className="landing-metric">
            <strong>Reports</strong>
            <span>Monthly trends + CSV export</span>
          </div>
        </div>
      </section>

      <section className="landing-section-v2" id="workflows">
        <div className="landing-section-head reveal-up">
          <p className="eyebrow">Workflows</p>
          <h2>Designed around real library operations</h2>
          <p className="landing-subcopy">
            Instead of many unrelated pages, Librario groups the product around the actions that happen every day.
          </p>
        </div>

        <div className="landing-flow-grid reveal-up delay-1">
          <article className="landing-flow-card">
            <div className="landing-flow-icon">01</div>
            <h3>Browse and discover</h3>
            <p>Search books with covers, categories, filters, and availability.</p>
          </article>
          <article className="landing-flow-card">
            <div className="landing-flow-icon">02</div>
            <h3>Pay when borrowing starts</h3>
            <p>Members buy a plan only when they want to borrow, then wait for approval.</p>
          </article>
          <article className="landing-flow-card">
            <div className="landing-flow-icon">03</div>
            <h3>Approve and issue</h3>
            <p>Staff review requests, issue books, and track due dates automatically.</p>
          </article>
          <article className="landing-flow-card">
            <div className="landing-flow-icon">04</div>
            <h3>Return, damage, fines</h3>
            <p>Report damage, handle demo payments, and track overdue fines cleanly.</p>
          </article>
        </div>

        <div className="landing-role-panel reveal-up delay-2">
          <div className="landing-role-tabs">
            <button className={`landing-tab ${role === "member" ? "active" : ""}`} onClick={() => setRole("member")}>
              Member
            </button>
            <button className={`landing-tab ${role === "librarian" ? "active" : ""}`} onClick={() => setRole("librarian")}>
              Librarian
            </button>
            <button className={`landing-tab ${role === "admin" ? "active" : ""}`} onClick={() => setRole("admin")}>
              Admin
            </button>
          </div>
          <div className="landing-role-body">
            <h3>{roleCopy.title}</h3>
            <ul className="landing-checklist">
              {roleCopy.items.map((item) => (
                <li key={item}>
                  <span className="landing-check" />
                  {item}
                </li>
              ))}
            </ul>
            <div className="landing-role-actions">
              <Link to="/register" className="landing-cta">Try member flow</Link>
              <Link to="/login" className="landing-link">Open staff login</Link>
            </div>
          </div>
        </div>
      </section>

      <section className="landing-section-v2 landing-testimonials" id="faq">
        <div className="landing-section-head reveal-up">
          <p className="eyebrow">FAQ</p>
          <h2>Quick answers for your demo</h2>
        </div>
        <div className="landing-faq-grid reveal-up delay-1">
          <details className="landing-faq" open>
            <summary>Do members need to buy membership to browse books?</summary>
            <p>No. Members can browse the catalog freely and buy a plan only when they want to borrow.</p>
          </details>
          <details className="landing-faq">
            <summary>How does approval work?</summary>
            <p>Borrow requests and membership purchases are approval-based. Admin/librarian approves, then access is activated.</p>
          </details>
          <details className="landing-faq">
            <summary>How are fines calculated?</summary>
            <p>Overdue fines are computed per day (Rs. 20/day). The overdue page includes a demo payment flow and receipts.</p>
          </details>
          <details className="landing-faq">
            <summary>Is payment real?</summary>
            <p>Payments are demo-style (Razorpay Demo) for presentation, but they are tracked in the database with references.</p>
          </details>
        </div>
      </section>

      <section className="landing-final-cta reveal-up delay-2">
        <div className="landing-final-inner">
          <div>
            <p className="eyebrow">Launch your demo</p>
            <h2>Everything you need to present a complete library system.</h2>
            <p className="landing-subcopy">
              Login as admin to show approvals and reports, or create a member account to show OTP, membership, and borrowing.
            </p>
          </div>
          <div className="landing-hero-actions">
            <Link to="/register" className="landing-cta">Create account</Link>
            <Link to="/login" className="landing-cta landing-cta-ghost">Login</Link>
          </div>
        </div>
      </section>

      <footer className="landing-footer-v2" id="contact">
        <div className="landing-footer-grid">
          <div className="landing-footer-brand">
            <strong>Librario</strong>
            <p>Memberships, approvals, circulation, reservations, and analytics in one library OS.</p>
            <div className="landing-footer-badges">
              <span className="landing-mini-badge">Spring Boot</span>
              <span className="landing-mini-badge">MySQL</span>
              <span className="landing-mini-badge">React</span>
            </div>
          </div>
          <div className="landing-footer-links">
            <p className="eyebrow">Explore</p>
            <a href="#product">Product</a>
            <a href="#workflows">Workflows</a>
            <a href="#faq">FAQ</a>
          </div>
          <div className="landing-footer-links">
            <p className="eyebrow">Legal</p>
            <a href="#faq">Terms</a>
            <a href="#faq">Privacy</a>
          </div>
          <div className="landing-contact">
            <p className="eyebrow">Contact</p>
            <strong>Library Support</strong>
            <a href="mailto:librario.dev@gmail.com">librario.dev@gmail.com</a>
            <span>Mon-Sat · 9:00 AM to 6:00 PM</span>
          </div>
        </div>
        <div className="landing-footer-bottom">
          <span>© {new Date().getFullYear()} Librario</span>
          <span className="landing-footer-sep" />
          <span>Built for internship milestones and demos</span>
        </div>
      </footer>
      </main>
      <ChatBotWidget />
    </div>
  );
}
