# Testing, Debugging and GenAI Exercises

## JUnit and Mockito

Run service tests:

```powershell
cd ../Capstone_Project/backend
mvn test
```

Test modules include:

- Auth registration/login
- Question creation and MCQ validation
- Exam scheduling and attempts
- Answer autosave and objective evaluation
- Result calculation and rankings
- Notification scheduling and delivery

## MockMvc

Controller tests exercise HTTP status codes, JSON responses and validation behavior.

## REST API Testing

Use the Postman collection and verify:

- `201` registration
- `200` login/list/get operations
- `401` unauthenticated access
- `403` forbidden role access
- `400` validation errors
- `204` delete/logout operations where applicable

## GenAI Lab Prompts

- Generate REST API test cases for `POST /api/v1/auth/register`.
- Explain a Flyway checksum mismatch and safe repair steps.
- Generate SQL to find inactive student accounts.
- Review `AuthService.java` for security improvements.
- Generate React test cases for registration validation.

## Debugging Checklist

- Verify MySQL is running.
- Verify database names and credentials.
- Verify Flyway migration history.
- Verify service ports.
- Verify JWT secret matches across services.
- Verify API Gateway routes.
- Verify frontend `VITE_API_BASE_URL`.
