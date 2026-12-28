# Route LMS

Backend of a learning management system, built with Java 21, Spring Boot 3.5 and Maven.

| Service | Port | Responsibility |
|---|---|---|
| `lms-service` | 8080 | All business features |
| `assistant-service` | 8081 | AI answers and feedback drafts, called only by `lms-service` |
