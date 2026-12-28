import { useState } from "react";
import { api } from "../api.js";

export default function AuthPage({ onSignIn }) {
  const [creating, setCreating] = useState(false);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      const body = Object.fromEntries(new FormData(event.target));
      onSignIn(await api(creating ? "/auth/register" : "/auth/login", { method: "POST", body }));
    } catch (e) {
      setError(e.message);
      setBusy(false);
    }
  }

  return (
    <main className="narrow">
      <h1>Loan Management</h1>
      <form className="card" onSubmit={submit}>
        <h2>{creating ? "Create an account" : "Sign in"}</h2>
        {creating && <label>Full name<input name="fullName" required maxLength={100} autoComplete="name" /></label>}
        <label>Email<input name="email" type="email" required autoComplete="email" /></label>
        <label>
          Password
          <input name="password" type="password" required minLength={creating ? 8 : undefined}
            autoComplete={creating ? "new-password" : "current-password"} />
        </label>
        {creating && <label>Monthly income (₹)<input name="monthlyIncome" type="number" min="1" step="0.01" required /></label>}
        {error && <p className="error" role="alert">{error}</p>}
        <button disabled={busy}>{creating ? "Create account" : "Sign in"}</button>
        <button type="button" className="plain" onClick={() => { setCreating(!creating); setError(""); }}>
          {creating ? "I already have an account" : "Create an account"}
        </button>
      </form>
    </main>
  );
}
