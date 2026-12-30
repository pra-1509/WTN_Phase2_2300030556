# SmartAssess — AI-Powered Online Examination and Assessment Platform

SmartAssess is a production-style online examination and assessment platform built with **Java 21**, **Spring Boot 3.4 Microservices**, **MySQL 8.4**, and **React 19 + Vite + Tailwind CSS**.

## Implemented Services & Ports

| Component | Port | Key Features |
|---|---|---|
| `frontend` | `5173` | Role-based Admin/Faculty/Student SaaS UI, Dark/Light mode, Recharts, Monaco Editor, WebSocket live bell |
| `api-gateway` | `8080` | Spring Cloud Gateway, global CORS, centralized routing including `/api/v1/admin/**` and `/ws/**` |
| `auth-service` | `8081` | Registration, login, JWT access + rotating refresh tokens, BCrypt(12), RBAC, rate limiting, admin bootstrap & stats |
| `question-service` | `8082` | Subjects, categories, MCQ/programming bank, CSV import, sanitized/adaptive APIs, AI Draft Question Generator |
| `exam-service` | `8083` | Exam scheduling, negative marking, randomization, student assignment, server-authoritative timers, notification triggers |
| `assessment-service` | `8084` | Answer autosave & recovery, objective evaluation, programming submissions, sandbox runner client, proctoring review |
| `result-service` | `8085` | Result calculation, dense ranking, bulk publish + alerts, OpenPDF scorecards, AI analytics, leaderboard & badges |
| `notification-service` | `8086` | In-app notifications, preferences, SMTP email delivery + logs, scheduled exam reminders, STOMP/WebSocket real-time push |

## Local Quick Start

### 1. Configure MySQL

Create the service databases. The SQL script below creates the required logical schemas:

```sql
CREATE DATABASE IF NOT EXISTS smartassess_auth;
CREATE DATABASE IF NOT EXISTS smartassess_questions;
CREATE DATABASE IF NOT EXISTS smartassess_exams;
CREATE DATABASE IF NOT EXISTS smartassess_assessment;
CREATE DATABASE IF NOT EXISTS smartassess_results;
CREATE DATABASE IF NOT EXISTS smartassess_notifications;
```

Set MySQL credentials and JWT secrets in each service environment or in PowerShell before starting it.

### 2. Build and run locally

```powershell
mvn -f backend/pom.xml clean package
.\run-local.ps1
```

The launcher prompts for MySQL credentials and a JWT secret, then opens separate terminals for the gateway, six business microservices, and React frontend. No credentials are written to source files.

Access:

- API Gateway: `http://localhost:8080`
- Gateway health: `http://localhost:8080/actuator/health`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

### 3. Run the frontend

```powershell
cd frontend
npm install
npm run dev -- --host=127.0.0.1 --port=5173
```

Frontend: `http://127.0.0.1:5173`

## Frontend Local Development

```powershell
cd frontend
npm install
npm run dev
```

Vite proxies `/api` and `/ws` directly to `http://localhost:8080`.

## Running Backend Tests

```powershell
mvn -f backend/pom.xml test
```

Each service includes an H2-backed `test` profile so tests run cleanly without needing a live MySQL instance.

## Optional Configuration

- **SMTP Email Delivery**: Set `MAIL_ENABLED=true`, `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, and `MAIL_FROM`. When disabled, emails are safely recorded as `SKIPPED` in `email_delivery_logs`.
- **OpenAI Features**: Set `OPENAI_API_KEY` (and optional `OPENAI_MODEL`, default `gpt-4o-mini`). When absent, deterministic rule-based fallbacks power both the Smart Question Generator and Student Performance Analyzer.
- **Postman Collection**: Import [`documentation/SmartAssess.postman_collection.json`](documentation/SmartAssess.postman_collection.json) when available.
- **Architecture Details**: See [`documentation/architecture.md`](documentation/architecture.md).

## Security Notes

- Programming submissions are stored for faculty/manual evaluation. This local deployment does not execute student code.
- Self-registered student accounts begin as `PENDING` until activated by an administrator.
- Never commit a real `.env` file with secrets.
