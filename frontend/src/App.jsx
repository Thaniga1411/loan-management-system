import { useEffect, useState } from "react";
import { Link, Navigate, Route, Routes, useNavigate } from "react-router-dom";
import { loadSession, saveSession } from "./api.js";
import AuthPage from "./pages/AuthPage.jsx";
import ApplyPage from "./pages/ApplyPage.jsx";
import LoanListPage from "./pages/LoanListPage.jsx";
import LoanPage from "./pages/LoanPage.jsx";
import NotificationsPage from "./pages/NotificationsPage.jsx";

export default function App() {
  const [session, setSession] = useState(loadSession);
  const navigate = useNavigate();

  function update(next) {
    saveSession(next);
    setSession(next);
  }

  // Go home, so the next person to sign in does not land on this user's loan.
  function signOut() {
    update(null);
    navigate("/");
  }

  useEffect(() => {
    const expire = () => update(null);
    window.addEventListener("session-expired", expire);
    return () => window.removeEventListener("session-expired", expire);
  }, []);

  if (!session) return <AuthPage onSignIn={update} />;

  const officer = session.user.role === "OFFICER";
  return (
    <>
      <header>
        <Link className="brand" to="/">Loan Management</Link>
        <nav>
          <Link to="/">{officer ? "Applications" : "My loans"}</Link>
          {!officer && <Link to="/apply">Apply</Link>}
          {!officer && <Link to="/notifications">Notifications</Link>}
          <span className="muted">{session.user.fullName}</span>
          <button className="plain" onClick={signOut}>Sign out</button>
        </nav>
      </header>
      <main>
        <Routes>
          <Route path="/" element={<LoanListPage officer={officer} />} />
          {!officer && <Route path="/apply" element={<ApplyPage />} />}
          {!officer && <Route path="/notifications" element={<NotificationsPage />} />}
          <Route path="/loans/:id" element={<LoanPage officer={officer} />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
    </>
  );
}
