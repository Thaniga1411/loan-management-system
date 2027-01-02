# Loan Management System

**A loan application and repayment system built with Spring Boot microservices and React.**

![CI](https://github.com/Thaniga1411/loan-management-system/actions/workflows/ci.yml/badge.svg)
![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-brightgreen)
![React](https://img.shields.io/badge/React-19-61DAFB)

Customers calculate an EMI, apply for a loan and follow its repayment schedule. Loan officers review applications and approve or reject them. Each decision travels through Kafka to a service that notifies the customer.

This is a learning project. The rates are samples and no real money moves.

## Screenshots

| Customer: approved loan and repayment schedule | Officer: all applications |
|---|---|
| ![Approved loan with its repayment schedule](docs/schedule.png) | ![Loan applications with their status](docs/officer.png) |

The customer's notification, delivered through Kafka:

![Notification that a loan was approved](docs/notification.png)

## Architecture

```mermaid
flowchart LR
  React["React (Vite)"] --> Gateway["api-gateway :8080"]
  Gateway --> Users["user-service :8081"] --> UsersDb[(users)]
  Gateway --> Loans["loan-service :8082"] --> LoansDb[(loans)]
  Gateway --> Notes["notification-service :8083"] --> NotesDb[(notifications)]
  Loans -- "Feign: name and income" --> Users
  Loans -- "decision event" --> Kafka{{"Kafka: loan-decisions"}} --> Notes
```

The services find each other through `discovery-server` (Eureka, :8761).

| Module | Responsibility |
|---|---|
| `discovery-server` | Eureka service registry |
| `api-gateway` | Single entry point; routes requests to the right service |
| `user-service` | Sign-up, login, profiles; issues JWTs |
| `loan-service` | Quotes, applications, decisions, repayment schedules, payments |
| `notification-service` | Listens to loan decisions on Kafka and stores customer notifications |
| `local-kafka` | A Kafka broker for running on a laptop; Docker uses the official image |
| `frontend` | React app for customers and loan officers |

## Run it

**You need:** Java 21, Maven and Node.js 22. No database or Kafka install is needed, because local runs use in-memory H2 and start their own broker. Data is cleared when you stop the services.

```powershell
git clone https://github.com/Thaniga1411/loan-management-system.git
cd loan-management-system
powershell -ExecutionPolicy Bypass -File run-local.ps1
```

Open http://localhost:5173. Sign up to use it as a customer, or sign in as the local demo officer: `officer@example.com` / `Officer@123`.

**With Docker and MySQL:** copy `.env.example` to `.env`, replace the values, run `docker compose up --build`, then open http://localhost:3000.

## API

| Method | Path | Who | Purpose |
|---|---|---|---|
| POST | `/api/auth/register`, `/api/auth/login` | Anyone | Get a token |
| GET | `/api/users/me` | Signed in | Own profile |
| GET | `/api/loans/products`, `/api/loans/quote` | Anyone | Products, EMI quote |
| POST | `/api/loans` | Customer | Apply |
| GET | `/api/loans/mine` | Customer | Own loans |
| GET | `/api/loans/{id}` | Owner or officer | Details and schedule |
| POST | `/api/loans/{id}/payments` | Owner | Pay the next instalment (demo) |
| GET | `/api/notifications` | Signed in | Own notifications |
| GET | `/api/loans?status=PENDING` | Officer | Review queue |
| POST | `/api/loans/{id}/decision` | Officer | Approve or reject |

Swagger UI: http://localhost:8081/swagger-ui.html (users) http://localhost:8082/swagger-ui.html (loans) and http://localhost:8083/swagger-ui.html (notifications). To try a protected endpoint, log in through the users page, click **Authorize** and paste the token.

## Design decisions

- **`BigDecimal` for money.** The last instalment absorbs rounding, so each schedule repays exactly the amount borrowed.
- **Affordability rule.** A loan can't be approved if the customer's total EMIs would pass 50% of monthly income.
- **The rule holds under pressure.** Approving locks all of that customer's loans first, so two officers approving two loans at the same moment can't pass the limit together. A test runs this race ten times.
- **Optimistic locking.** If two requests change the same loan together, one succeeds and the other gets a `409`. An instalment can't be paid twice.
- **Transactional outbox.** A decision and its event are saved in one transaction, then sent to Kafka. If Kafka is down the event waits and is sent later, so a decision is never lost.
- **Duplicate-safe listener.** Kafka can deliver a message twice, so each event has an ID and is stored only once.
- **Bad messages are kept, not lost.** A message that can't be processed moves to the `loan-decisions-dlt` topic, and the listener carries on with the next one.
- **One database per service.** `loan-service` asks `user-service` for applicant details through Feign instead of reading its tables. If that service is down, applying returns a `503`.
- **Each service checks the JWT itself**, so skipping the gateway doesn't skip security.
- **Sign-up always creates a customer.** The first officer comes from configuration.
- **Another customer's loan returns `404`**, so loan IDs can't be probed.

## Tests

```bash
mvn verify                    # 26 unit, API and Kafka tests
node scripts/smoke-test.mjs   # full flow against running services
```

CI also starts the full Docker Compose stack with MySQL and runs the same flow.

## Possible next steps

- Refresh tokens and logout on the server
- Late-payment fees and prepayment
- Send the notifications by email
- Pages for the officer's loan list, which now loads every match at once
- A limit on repeated failed logins
- Tests for the React pages

## License

MIT
