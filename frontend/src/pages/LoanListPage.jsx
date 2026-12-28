import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { api, date, label, money } from "../api.js";

export default function LoanListPage({ officer }) {
  const [status, setStatus] = useState(officer ? "PENDING" : "");
  const [loans, setLoans] = useState(null);
  const [error, setError] = useState("");

  useEffect(() => {
    const request = new AbortController();
    setError("");
    api(officer ? `/loans${status && `?status=${status}`}` : "/loans/mine", { signal: request.signal })
      .then(setLoans)
      .catch((e) => e.name !== "AbortError" && setError(e.message));
    return () => request.abort();
  }, [officer, status]);

  return (
    <>
      <div className="row">
        <h1>{officer ? "Loan applications" : "My loans"}</h1>
        {officer ? (
          <select aria-label="Status" value={status} onChange={(e) => setStatus(e.target.value)}>
            <option value="">All</option>
            {["PENDING", "APPROVED", "REJECTED", "CLOSED"].map((s) => <option key={s} value={s}>{label(s)}</option>)}
          </select>
        ) : <Link className="button" to="/apply">Apply for a loan</Link>}
      </div>
      {error && <p className="error" role="alert">{error}</p>}
      {loans?.length === 0 && <p className="card muted">No loans to show.</p>}
      {loans?.length > 0 && (
        <div className="card scroll">
          <table>
            <thead>
              <tr><th>Loan</th>{officer && <th>Customer</th>}<th>Applied</th><th className="num">Amount</th><th className="num">EMI</th><th>Status</th></tr>
            </thead>
            <tbody>
              {loans.map((loan) => (
                <tr key={loan.id}>
                  <td><Link to={`/loans/${loan.id}`}>{label(loan.type)} #{loan.id}</Link></td>
                  {officer && <td>{loan.customerName}</td>}
                  <td>{date(loan.appliedAt)}</td>
                  <td className="num">{money(loan.amount)}</td>
                  <td className="num">{money(loan.emi)}</td>
                  <td><span className={`badge ${loan.status}`}>{label(loan.status)}</span></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </>
  );
}
