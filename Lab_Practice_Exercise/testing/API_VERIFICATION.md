# API Verification Record

## Registration

- Endpoint: `POST /api/v1/auth/register`
- Gateway URL: `http://localhost:8080/api/v1/auth/register`
- Expected: `201 Created`
- Verified result: registration created a PENDING student account

## Login

- Endpoint: `POST /api/v1/auth/login`
- Verified account: active student account
- Expected: `200 OK` with access and refresh tokens

## Authorization

- Missing token: `401 Unauthorized`
- Wrong role: `403 Forbidden`
- Public auth POST endpoints: permitAll

## Gateway

- Health: `http://localhost:8080/actuator/health`
- OpenAPI UI: `http://localhost:8080/swagger-ui.html`

## Core API Groups

- `/api/v1/auth/**`
- `/api/v1/users/**`
- `/api/v1/questions/**`
- `/api/v1/exams/**`
- `/api/v1/assessment/**`
- `/api/v1/results/**`
- `/api/v1/notifications/**`
