# Database Verification Record

## Required Schemas

- `smartassess_auth`
- `smartassess_questions`
- `smartassess_exams`
- `smartassess_assessment`
- `smartassess_results`
- `smartassess_notifications`

## Verification Queries

```sql
SHOW DATABASES LIKE 'smartassess_%';

USE smartassess_auth;
SHOW TABLES;
SELECT email, account_status, enabled FROM users;

USE smartassess_questions;
SHOW TABLES;

USE smartassess_exams;
SHOW TABLES;

USE smartassess_assessment;
SHOW TABLES;

USE smartassess_results;
SHOW TABLES;

USE smartassess_notifications;
SHOW TABLES;
```

## Migration Verification

```sql
USE smartassess_auth;
SELECT installed_rank, version, description, success
FROM flyway_schema_history
ORDER BY installed_rank;
```
