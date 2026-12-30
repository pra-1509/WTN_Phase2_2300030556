# SmartAssess — Architecture & Microservices Overview

## System Architecture

```text
React 19 + Vite (Tailwind CSS, Monaco Editor, Recharts, STOMP WebSocket)
                         │
                         ▼
               API Gateway (:8080)
     (Global CORS · Route Predicates · WS Upgrade)
      │      │       │        │       │        │
      ▼      ▼       ▼        ▼       ▼        ▼
    Auth  Question  Exam  Assessment Result Notification
   :8081   :8082   :8083    :8084    :8085    :8086
```

## Database Ownership (MySQL 8.4)

| Service | Schema | Flyway Migration |
|---|---|---|
| `auth-service` | `smartassess_auth` | `V1__create_auth_schema.sql` |
| `question-service` | `smartassess_questions` | `V1__create_question_schema.sql` |
| `exam-service` | `smartassess_exams` | `V1__create_exam_schema.sql` |
| `assessment-service` | `smartassess_assessment` | `V1__create_assessment_schema.sql` |
| `result-service` | `smartassess_results` | `V1__create_result_schema.sql` |
| `notification-service` | `smartassess_notifications` | `V1__create_notification_schema.sql` |

## Inter-Service Communication

- **`exam-service` → `notification-service`**: Sends exam-scheduled notifications and registers 30-minute exam reminders using `X-Internal-Service-Key`.
- **`result-service` → `notification-service`**: Sends result-published notifications (score, percentage, pass/fail, rank) whenever single or bulk results are published.
- **Programming submissions**: AssessmentService stores source code and execution status for faculty/manual evaluation; this local deployment does not execute student code.
- **`frontend` → `notification-service`**: STOMP over SockJS (`/ws`) authenticated via JWT on STOMP `CONNECT` frame, delivering user-specific alerts to `/user/queue/notifications` and broadcasts to `/topic/announcements`.

## AI & Fallback Design

- **Smart Question Generator (`question-service`)**: Calls OpenAI when `OPENAI_API_KEY` is configured; falls back gracefully to structured draft MCQs. Always marked as draft for human review.
- **AI Student Performance Analyzer (`result-service`)**: Calls OpenAI when `OPENAI_API_KEY` is configured; falls back gracefully to deterministic rule-based summaries, weak-subject analysis, recommendations, streaks, and badges.
- **Email Delivery (`notification-service`)**: Uses Spring `JavaMailSender` when `MAIL_ENABLED=true` and `SMTP_HOST` is set; safely logs `SKIPPED` status in `email_delivery_logs` when disabled in development.

## Privacy-Conscious Proctoring

- Optional webcam monitoring requires explicit user consent before starting.
- Browser tab-switch and focus-blur events generate **review flags** (`PENDING_REVIEW`) only — never automatic cheating verdicts.
- Faculty review events via `/faculty/proctoring` and mark them `REVIEWED` or `DISMISSED`.
