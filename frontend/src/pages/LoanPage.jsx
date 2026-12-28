import { useEffect, useState } from "react";
import { useParams } from "react-router-dom";
import { api, date, label, money } from "../api.js";

export default function LoanPage({ officer }) {
  const { id } = useParams();
  const [detail, setDetail] = useState(null);
  const [remarks, setRemarks] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    api(`/loans/${id}`).then(setDetail).catch((e) => setError(e.message));
  }, [id]);

  async function send(path, body) {
    setBusy(true);
    setError("");
    try {
      setDetail(await api(`/loans/${id}/${path}`, { method: "POST", body }));
    } catch (e) {
      setError(e.message);
    }
    setBusy(false);
  }

  if (!detail) return error ? <p className="error" role="alert">{error}</p> : <p className="muted">Loading…</p>;

  const { loan, installments } = detail;
  const next = installments.find((i) => !i.paidAt);
  return (
    <>
      <div className="row">
        <h1>{label(loan.type)} loan #{loan.id}</h1>
        <span className={`badge ${loan.status}`}>{label(loan.status)}</span>
      </div>
      <section className="card">
        <dl>
          {officer && <><dt>Customer</dt><dd>{loan.customerName}</dd></>}
          <dt>Amount</dt><dd>{money(loan.amount)}</dd>
          <dt>Rate and term</dt><dd>{loan.annualRate}% for {loan.termMonths} months</dd>
          <dt>EMI</dt><dd>{money(loan.emi)}</dd>
          <dt>Purpose</dt><dd>{detail.purpose}</dd>
          {officer && <><dt>Monthly income</dt><dd>{money(detail.monthlyIncome)}</dd></>}
          {loan.status === "PENDING" && <><dt>All EMIs / income</dt><dd>{detail.emiToIncomePercent}% (limit 50%)</dd></>}
          {detail.remarks && <><dt>Officer remarks</dt><dd>{detail.remarks}</dd></>}
        </dl>
        {error && <p className="error" role="alert">{error}</p>}
        {officer && loan.status === "PENDING" && (
          <form onSubmit={(e) => { e.preventDefault(); send("decision", { approve: e.nativeEvent.submitter.value === "yes", remarks }); }}>
            <label>Remarks<input required maxLength={300} value={remarks} onChange={(e) => setRemarks(e.target.value)} /></label>
            <div className="actions">
              <button value="yes" disabled={busy}>Approve</button>
              <button value="no" className="danger" disabled={busy}>Reject</button>
            </div>
          </form>
        )}
        {!officer && next && (
          <button disabled={busy} onClick={() => send("payments")}>Pay instalment {next.number} ({money(next.amount)}) – demo</button>
        )}
      </section>
      {installments.length > 0 && (
        <section className="card scroll">
          <h2>Repayment schedule</h2>
          <table>
            <thead><tr><th>#</th><th>Due</th><th className="num">EMI</th><th className="num">Principal</th><th className="num">Interest</th><th className="num">Balance</th><th>Paid</th></tr></thead>
            <tbody>
              {installments.map((i) => (
                <tr key={i.number}>
                  <td>{i.number}</td><td>{date(i.dueDate)}</td>
                  <td className="num">{money(i.amount)}</td><td className="num">{money(i.principal)}</td>
                  <td className="num">{money(i.interest)}</td><td className="num">{money(i.balance)}</td>
                  <td>{i.paidAt ? date(i.paidAt) : "–"}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </section>
      )}
    </>
  );
}
