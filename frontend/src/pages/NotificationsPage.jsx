import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { api, date } from "../api.js";

export default function NotificationsPage() {
  const [items, setItems] = useState(null);
  const [error, setError] = useState("");

  useEffect(() => {
    api("/notifications").then(setItems).catch((e) => setError(e.message));
  }, []);

  return (
    <>
      <h1>Notifications</h1>
      {error && <p className="error" role="alert">{error}</p>}
      {items?.length === 0 && <p className="card muted">Nothing yet. You will hear here when an officer decides on a loan.</p>}
      {items?.map((n) => (
        <article className="card" key={n.id}>
          <p>{n.message}</p>
          <Link to={`/loans/${n.loanId}`}>View loan #{n.loanId}</Link> <span className="muted">{date(n.createdAt)}</span>
        </article>
      ))}
    </>
  );
}
