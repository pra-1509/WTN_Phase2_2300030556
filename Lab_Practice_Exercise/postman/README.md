# Postman Testing Guide

Import `SmartAssess.postman_collection.json` into Postman.

Set these environment variables:

- `baseUrl`: `http://localhost:8080`
- `accessToken`: returned by login
- `studentId`: an active student UUID
- `examId`: a created exam UUID

## Required Functional Sequence

1. Register student.
2. Admin activates student.
3. Login and store `accessToken`.
4. Create subject and question.
5. Create and assign examination.
6. Start attempt.
7. Save and recover answers.
8. Submit attempt.
9. Generate and publish result.
10. Download PDF report.
11. Verify notification and WebSocket event.

## Authorization

Set the `Authorization` header as:

```text
Bearer {{accessToken}}
```

## Required Status Checks

- Registration: `201 Created`
- Login: `200 OK`
- Inactive account: `400 Bad Request` or application-specific conflict
- Unauthorized API: `401 Unauthorized`
- Forbidden role: `403 Forbidden`
- Missing record: `400 Bad Request` or `404 Not Found`
