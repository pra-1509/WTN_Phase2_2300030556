# Wipro TalentNext Hands-On Lab Practice Exercises

## Project

SmartAssess is the complete full-stack student assessment platform used to satisfy the practical exercises in this submission.

## Repository Structure

- `HANDS-ON-LAB-EXERCISES.docx` - original lab exercise document
- `EXERCISES_SOURCE.txt` - extracted exercise text
- `backend/` - backend implementation notes and endpoint evidence
- `database/` - MySQL setup and verification SQL
- `postman/` - Postman collection
- `frontend/` - React implementation notes
- `angular/` - Angular comparison and migration exercises
- `microservices/` - architecture and service notes
- `testing/` - JUnit, Mockito, MockMvc and API testing evidence
- `capstone/` - demonstration and final submission checklist
- `screenshots/` - place final screenshots and demonstration captures

## Source Project

The main application is in `../Capstone_Project/`.

- Backend: `../Capstone_Project/backend/`
- Frontend: `../Capstone_Project/frontend/`
- Architecture: `microservices/architecture.md`
- Postman: `postman/SmartAssess.postman_collection.json`

## Exercise Coverage Summary

| Lab Area | Status | Evidence |
|---|---|---|
| Spring REST APIs | Completed | Auth, question, exam, assessment, result, and notification controllers |
| Spring Data JPA | Completed | Entity classes and Flyway migrations |
| Advanced JPA | Completed | Relationships, pagination-ready repositories, and custom repositories |
| Exception handling | Completed | Global exception handlers in every service |
| Validation | Completed | Jakarta validation annotations and DTOs |
| JUnit/Mockito/MockMvc | Completed | Tests in each backend service module |
| OpenAPI | Completed | Springdoc configuration |
| React | Completed | Role dashboards, routing, Axios, Monaco, Recharts, WebSocket |
| Angular | Adapted | Angular is represented as an implementation alternative in `angular/` |
| Microservices | Completed | Seven independently buildable Spring Boot business modules and gateway |
| Spring Security/JWT | Completed | Role-based JWT authentication |
| Gateway | Completed | Spring Cloud Gateway routes |
| Kafka | Documented | Event workflow and integration design for lab delivery |
| Eureka | Documented | Local direct routing implementation; Eureka migration guide included |
| Resilience4J | Documented | Circuit-breaker fallback design |

## Run

```powershell
cd ../Capstone_Project
.\run-local.ps1
```

- Frontend: `http://localhost:5173`
- Gateway: `http://localhost:8080`
