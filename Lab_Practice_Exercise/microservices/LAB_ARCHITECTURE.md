# Microservices and Capstone Lab Architecture

## Implemented Services

- API Gateway - port 8080
- AuthService - port 8081
- QuestionService - port 8082
- ExamService - port 8083
- AssessmentService - port 8084
- ResultService - port 8085
- NotificationService - port 8086

## Communication

- Frontend -> Gateway -> business services
- ExamService -> NotificationService
- ResultService -> NotificationService
- MySQL separate logical schema per service
- JWT propagated through HTTP authorization headers

## Discovery and Resilience Lab

A local direct routing implementation is currently used. Eureka discovery and Resilience4J configuration can be introduced as deployment upgrades:

- Eureka Server default port 8761
- Register each service with `spring.application.name`
- Replace direct URLs with service names and Spring Cloud LoadBalancer
- Add fallback methods for notification/exam/result availability
- Demonstrate CLOSED, OPEN and HALF_OPEN circuit-breaker states

## Kafka Lab

Suggested event workflow:

```text
Student Registration -> student-events -> Notification/Marks/Analytics consumer
Exam Scheduled -> exam-events -> Reminder consumer
Result Published -> result-events -> Notification/Leaderboard consumer
```

Kafka infrastructure is part of the documented advanced exercise and not required for local MySQL/Maven startup.
