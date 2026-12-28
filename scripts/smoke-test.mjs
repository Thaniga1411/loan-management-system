// End-to-end check through the gateway: sign up, apply, approve, notify, pay.
// Usage: node scripts/smoke-test.mjs [base-url]
import assert from "node:assert/strict";

const base = process.argv[2] ?? "http://localhost:8080";
const officer = {
  email: process.env.OFFICER_EMAIL ?? "officer@example.com",
  password: process.env.OFFICER_PASSWORD ?? "Officer@123",
};

async function call(method, path, { token, body } = {}) {
  const res = await fetch(base + path, {
    method,
    headers: { "Content-Type": "application/json", ...(token && { Authorization: `Bearer ${token}` }) },
    body: body && JSON.stringify(body),
  });
  return { status: res.status, data: await res.json().catch(() => null) };
}

// Services need a little time to find each other through Eureka.
const deadline = Date.now() + 120_000;
for (;;) {
  const ready = await Promise.all([
    call("GET", "/api/loans/products"),
    call("POST", "/api/auth/login", { body: officer }),
  ]).then((r) => r.every((x) => x.status === 200), () => false);
  if (ready) break;
  assert(Date.now() < deadline, "services did not become ready within 2 minutes");
  await new Promise((r) => setTimeout(r, 1000));
}

const signUp = await call("POST", "/api/auth/register", {
  body: { fullName: "Smoke Test", email: `smoke-${Date.now()}@example.com`, password: "Password1", monthlyIncome: 60000 },
});
assert.equal(signUp.status, 201);
const customer = signUp.data.token;

// loan-service calls user-service here. Allow its own service list a moment to fill.
let applied;
for (let i = 0; i < 30; i++) {
  applied = await call("POST", "/api/loans", {
    token: customer,
    body: { type: "PERSONAL", amount: 60000, termMonths: 6, purpose: "Smoke test" },
  });
  if (applied.status !== 503) break;
  await new Promise((r) => setTimeout(r, 1000));
}
assert.equal(applied.status, 201, JSON.stringify(applied.data));
assert.equal(applied.data.customerName, "Smoke Test");
const loan = `/api/loans/${applied.data.id}`;

const decision = { approve: true, remarks: "ok" };
assert.equal((await call("POST", `${loan}/decision`, { token: customer, body: decision })).status, 403);
const { token } = (await call("POST", "/api/auth/login", { body: officer })).data;
const approved = await call("POST", `${loan}/decision`, { token, body: decision });
assert.equal(approved.status, 200, JSON.stringify(approved.data));
assert.equal(approved.data.installments.length, 6);

// The decision travels through Kafka to notification-service, so it arrives a moment later.
let notes;
for (let i = 0; i < 40; i++) {
  notes = await call("GET", "/api/notifications", { token: customer });
  if (notes.status === 200 && notes.data.length) break;
  await new Promise((r) => setTimeout(r, 1000));
}
assert.equal(notes.data?.length, 1, `one notification expected: ${JSON.stringify(notes)}`);
assert.match(notes.data[0].message, /approved/);

// Pay twice at the same moment: the version check must never let one instalment be paid by both.
const both = await Promise.all([1, 2].map(() => call("POST", `${loan}/payments`, { token: customer })));
const succeeded = both.filter((r) => r.status === 200).length;
assert(both.every((r) => [200, 409].includes(r.status)), JSON.stringify(both));
const after = await call("GET", loan, { token: customer });
assert.equal(after.data.installments.filter((i) => i.paidAt).length, succeeded);
assert.equal((await call("GET", loan)).status, 401);

console.log(`Smoke test passed (simultaneous payments: ${both.map((r) => r.status).join(", ")})`);
