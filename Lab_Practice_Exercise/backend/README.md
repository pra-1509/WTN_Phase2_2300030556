# Backend Hands-On Exercises

## REST API Fundamentals

Student/auth, question, exam, assessment, result, and notification endpoints are implemented in independent Spring Boot controllers.

## JPA and MySQL

Flyway migration files are under each service:

- `backend/auth-service/src/main/resources/db/migration/`
- `backend/question-service/src/main/resources/db/migration/`
- `backend/exam-service/src/main/resources/db/migration/`
- `backend/assessment-service/src/main/resources/db/migration/`
- `backend/result-service/src/main/resources/db/migration/`
- `backend/notification-service/src/main/resources/db/migration/`

## Validation and Exception Handling

Use DTO validation annotations and global `@RestControllerAdvice` handlers for consistent ProblemDetail responses.

## Testing

Each service contains `src/test/java` tests. Run:

```powershell
cd ../Capstone_Project/backend
mvn test
```

## OpenAPI

Gateway Swagger:

`http://localhost:8080/swagger-ui.html`
