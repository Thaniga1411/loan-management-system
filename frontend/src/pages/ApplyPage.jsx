import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { api, label, money } from "../api.js";

export default function ApplyPage() {
  const navigate = useNavigate();
  const [products, setProducts] = useState([]);
  const [form, setForm] = useState({ type: "PERSONAL", amount: "100000", termMonths: "12", purpose: "" });
  const [quote, setQuote] = useState(null);
  const [quoteError, setQuoteError] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const product = products.find((p) => p.type === form.type);
  const change = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  useEffect(() => {
    api("/loans/products").then(setProducts).catch((e) => setError(e.message));
  }, []);

  // Wait for a pause in typing, and cancel the old request so a slow reply can't replace a newer one.
  useEffect(() => {
    const request = new AbortController();
    setQuote(null);
    setQuoteError("");
    if (!form.amount || !form.termMonths) return undefined;
    const timer = setTimeout(() => {
      const query = new URLSearchParams({ type: form.type, amount: form.amount, termMonths: form.termMonths });
      api(`/loans/quote?${query}`, { signal: request.signal })
        .then(setQuote)
        .catch((e) => e.name !== "AbortError" && setQuoteError(e.message));
    }, 300);
    return () => { clearTimeout(timer); request.abort(); };
  }, [form.type, form.amount, form.termMonths]);

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      const loan = await api("/loans", { method: "POST", body: form });
      navigate(`/loans/${loan.id}`);
    } catch (e) {
      setError(e.message);
      setBusy(false);
    }
  }

  return (
    <>
      <h1>Apply for a loan</h1>
      <div className="columns">
        <form className="card" onSubmit={submit}>
          <label>
            Loan type
            <select name="type" value={form.type} onChange={change}>
              {products.map((p) => <option key={p.type} value={p.type}>{label(p.type)} ({p.annualRate}% a year)</option>)}
            </select>
          </label>
          <label>Amount (₹)<input name="amount" type="number" step="0.01" required min={product?.minAmount} max={product?.maxAmount} value={form.amount} onChange={change} /></label>
          <label>Term (months)<input name="termMonths" type="number" required min={product?.minMonths} max={product?.maxMonths} value={form.termMonths} onChange={change} /></label>
          <label>Purpose<input name="purpose" required maxLength={300} value={form.purpose} onChange={change} /></label>
          {error && <p className="error" role="alert">{error}</p>}
          <button disabled={busy}>Submit application</button>
        </form>
        <section className="card" aria-live="polite">
          <h2>Your EMI</h2>
          {quote ? (
            <>
              <p className="big">{money(quote.emi)}</p>
              <dl>
                <dt>Total interest</dt><dd>{money(quote.totalInterest)}</dd>
                <dt>Total to repay</dt><dd>{money(quote.totalPayable)}</dd>
              </dl>
            </>
          ) : <p className="muted">{quoteError || "Enter an amount and term."}</p>}
        </section>
      </div>
    </>
  );
}
