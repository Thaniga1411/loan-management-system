const KEY = "loan-session";

export const loadSession = () => JSON.parse(sessionStorage.getItem(KEY) ?? "null");
export const saveSession = (session) =>
  session ? sessionStorage.setItem(KEY, JSON.stringify(session)) : sessionStorage.removeItem(KEY);

export async function api(path, { method = "GET", body, signal } = {}) {
  const token = loadSession()?.token;
  const response = await fetch(`/api${path}`, {
    method,
    signal,
    headers: {
      ...(body && { "Content-Type": "application/json" }),
      ...(token && { Authorization: `Bearer ${token}` }),
    },
    body: body && JSON.stringify(body),
  });
  const data = await response.json().catch(() => null);
  if (response.status === 401 && token) {
    window.dispatchEvent(new Event("session-expired"));
  }
  if (!response.ok) {
    throw new Error(data?.detail ?? "Something went wrong. Please try again.");
  }
  return data;
}

export const money = (value) =>
  new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR" }).format(value);
export const date = (value) => new Date(value).toLocaleDateString("en-IN", { dateStyle: "medium" });
export const label = (value) => value[0] + value.slice(1).toLowerCase();
