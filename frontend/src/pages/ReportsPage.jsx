import { useEffect, useState } from "react";
import api from "../services/api";

export default function ReportsPage() {
  const [summary, setSummary] = useState(null);
  const [topBooks, setTopBooks] = useState(null);
  const [monthly, setMonthly] = useState(null);
  const [range, setRange] = useState({ from: "", to: "" });
  const [error, setError] = useState("");

  async function loadPage() {
    setError("");
    try {
      const params = {};
      if (range.from) params.from = range.from;
      if (range.to) params.to = range.to;
      const [summaryResponse, topResponse] = await Promise.all([
        api.get("/reports/summary", { params }),
        api.get("/reports/top-books", { params: { ...params, limit: 10 } })
      ]);
      setSummary(summaryResponse.data);
      setTopBooks(topResponse.data);
      const monthlyResp = await api.get("/reports/monthly", { params });
      setMonthly(monthlyResp.data);
    } catch (err) {
      setError(err.response?.data?.message || "Unable to load reports.");
    }
  }

  useEffect(() => {
    loadPage();
  }, []);

  function exportTopBooksCsv() {
    if (!topBooks) return;
    const rows = [
      ["Title", "Author", "Borrows"],
      ...topBooks.items.map((r) => [r.title, r.author, String(r.borrows)])
    ];
    const csv = rows.map((r) => r.map((v) => `"${String(v).replaceAll("\"", "\"\"")}"`).join(",")).join("\n");
    const blob = new Blob([csv], { type: "text/csv;charset=utf-8" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = "librario-top-books.csv";
    a.click();
    URL.revokeObjectURL(url);
  }

  const maxMonthlyIssued = monthly?.items?.reduce((max, p) => Math.max(max, p.issued), 1) || 1;

  return (
    <div className="members-stack">
      <section className="panel reveal-up">
        <div className="toolbar">
          <div>
            <p className="eyebrow">Analytics</p>
            <h2>Reports & Summary</h2>
          </div>
          <div className="toolbar-inline">
            <input type="date" value={range.from} onChange={(e) => setRange({ ...range, from: e.target.value })} />
            <input type="date" value={range.to} onChange={(e) => setRange({ ...range, to: e.target.value })} />
            <button onClick={loadPage}>Apply</button>
          </div>
        </div>
        {error && <p className="error">{error}</p>}
        {summary && (
          <div className="cards">
            <article className="panel stat-card accent-teal">
              <span>Issued</span>
              <strong>{summary.issuedInRange}</strong>
            </article>
            <article className="panel stat-card accent-navy">
              <span>Returned</span>
              <strong>{summary.returnedInRange}</strong>
            </article>
            <article className="panel stat-card accent-amber">
              <span>Fines Collected</span>
              <strong>Rs. {summary.finesCollectedInRange}</strong>
            </article>
            <article className="panel stat-card accent-red">
              <span>Unpaid Fines</span>
              <strong>Rs. {summary.unpaidFinesTotal}</strong>
            </article>
            <article className="panel stat-card accent-navy">
              <span>Total income (all time)</span>
              <strong>Rs. {summary.totalIncomeAllTime}</strong>
            </article>
          </div>
        )}
      </section>

      <section className="panel reveal-up delay-1">
        <p className="eyebrow">Trends</p>
        <h2>Monthly activity</h2>
        {monthly ? (
          <div className="chart">
            {monthly.items.map((p) => (
              <div key={p.month} className="chart-row">
                <span className="chart-label">{p.month}</span>
                <div className="chart-bar-wrap" title={`${p.issued} issued, ${p.returned} returned`}>
                  <div className="chart-bar" style={{ width: `${Math.max(6, (p.issued / maxMonthlyIssued) * 100)}%` }} />
                </div>
                <span className="chart-value">{p.issued}</span>
              </div>
            ))}
          </div>
        ) : (
          <p className="auth-copy">Loading monthly series…</p>
        )}
      </section>

      <section className="panel reveal-up delay-1">
        <p className="eyebrow">Library Health</p>
        <h2>Current totals</h2>
        {summary ? (
          <div className="table-wrap">
            <table>
              <tbody>
                <tr>
                  <th>Total books</th>
                  <td>{summary.totalBooks}</td>
                </tr>
                <tr>
                  <th>Total members</th>
                  <td>{summary.totalMembers}</td>
                </tr>
                <tr>
                  <th>Active loans</th>
                  <td>{summary.activeLoans}</td>
                </tr>
                <tr>
                  <th>Overdue loans</th>
                  <td>{summary.overdueLoans}</td>
                </tr>
                <tr>
                  <th>Total income (all time)</th>
                  <td>Rs. {summary.totalIncomeAllTime}</td>
                </tr>
                <tr>
                  <th>Date range</th>
                  <td>{summary.from} to {summary.to}</td>
                </tr>
              </tbody>
            </table>
          </div>
        ) : (
          <p className="auth-copy">Loading summary…</p>
        )}
      </section>

      <section className="panel reveal-up delay-2">
        <p className="eyebrow">Top borrowed</p>
        <div className="toolbar">
          <div>
            <h2>Most borrowed books</h2>
          </div>
          <button className="secondary-button" onClick={exportTopBooksCsv} disabled={!topBooks}>Export CSV</button>
        </div>
        {topBooks ? (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Book</th>
                  <th>Author</th>
                  <th>Borrows</th>
                </tr>
              </thead>
              <tbody>
                {topBooks.items.length ? topBooks.items.map((row) => (
                  <tr key={row.bookId}>
                    <td>{row.title}</td>
                    <td>{row.author}</td>
                    <td>{row.borrows}</td>
                  </tr>
                )) : (
                  <tr>
                    <td colSpan="3">No borrowing activity in this date range.</td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        ) : (
          <p className="auth-copy">Loading top books…</p>
        )}
      </section>
    </div>
  );
}
