# VidyaVichar (Java) — Classroom Q&A REST API

[![CI](https://github.com/VipinYdv2122/Vidyavichar-java-api./actions/workflows/ci.yml/badge.svg)](https://github.com/VipinYdv2122/Vidyavichar-java-api./actions/workflows/ci.yml)

**VidyaVichar** is a classroom Q&A platform rebuilt in **Java 21** and **Spring Boot 3**. Students post questions, teachers answer them, and every question moves through a controlled workflow lifecycle enforced in the domain model and service layer.

```text
  OPEN ──(teacher posts answer)──▶ ANSWERED ──(student resolves)──▶ RESOLVED (terminal)
    ▲                                 │
    └────(student reopens)────────────┘
```

## Tech Stack

- **Language & Framework:** Java 21, Spring Boot 3.3.5
- **Build:** Maven
- **Web & Docs:** Spring Web, Jakarta Bean Validation, Springdoc OpenAPI / Swagger UI
- **Persistence:** Spring Data JPA (Hibernate), MySQL 8 (H2 in-memory for tests)
- **Security:** Spring Security 6, stateless JWT (`jjwt` 0.12.6), BCrypt password hashing
- **Health:** Spring Boot Actuator (`/actuator/health`)
- **Testing:** JUnit 5, Mockito, Spring `MockMvc`, `@DataJpaTest`
- **Containers & CI:** Docker (multi-stage), Docker Compose, GitHub Actions

## Architecture

The codebase follows a strict layered architecture:

`controller` → `service` (interface + impl) → `repository`

- Controllers handle HTTP routing, `@Valid` DTO validation, and `@PreAuthorize` role guards. They never touch repositories or return JPA entities.
- Services enforce business rules, ownership checks, and status transitions inside `@Transactional` boundaries.
- **JWT Flow:** A user registers via `/api/auth/register` and logs in via `/api/auth/login` to receive a signed HS256 JWT containing `sub` (email), `userId`, and `role`. On subsequent requests, `JwtAuthenticationFilter` parses `Authorization: Bearer <token>`, validates signature and expiry, loads `CustomUserDetails`, and populates the stateless `SecurityContext`.

## REST API Endpoints

Base path: `/api`. All endpoints except register, login, Swagger UI, and `/actuator/health` require `Authorization: Bearer <jwt>`.

| Method | Path | Access | Description |
|---|---|---|---|
| `POST` | `/api/auth/register` | Public | Register a `STUDENT` or `TEACHER` account (`201`, duplicate `409`) |
| `POST` | `/api/auth/login` | Public | Authenticate credentials and return JWT (`200`, bad login `401`) |
| `GET` | `/api/users/me` | Authenticated | Return the current user's profile |
| `POST` | `/api/questions` | `STUDENT` | Create a question (starts in `OPEN`) |
| `GET` | `/api/questions` | Authenticated | List questions (students: own only; teachers: all). Supports `status`, `page`, `size` (max 50), `sort` |
| `GET` | `/api/questions/{id}` | Owner student / Teacher | Get a question with its `answers` array |
| `PUT` | `/api/questions/{id}` | Owner student | Edit title/body (only while `OPEN`; otherwise `409`) |
| `DELETE` | `/api/questions/{id}` | Owner student | Delete question (only while `OPEN`; otherwise `409`) |
| `POST` | `/api/questions/{id}/answers` | `TEACHER` | Add answer; moves `OPEN → ANSWERED` (`RESOLVED` returns `409`) |
| `GET` | `/api/questions/{id}/answers` | Owner student / Teacher | List answers for a question |
| `PATCH` | `/api/questions/{id}/status` | Owner student | Move `ANSWERED → RESOLVED` or `ANSWERED → OPEN` |

## Running the Project

### With Docker Compose (API + MySQL)

1. Copy `.env.example` to `.env` and update secrets if desired:
   ```bash
   cp .env.example .env
   ```
2. Build and start both services:
   ```bash
   docker compose up --build
   ```
3. Verify health:
   ```bash
   curl http://localhost:8080/actuator/health
   ```

### Running Tests Locally (no MySQL required)

```bash
mvn verify
```

Tests run against an in-memory H2 database configured in `src/main/resources/application-test.yml`.

### Swagger UI

Once running, open: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)

Click **Authorize** and paste your JWT token to call protected endpoints from the browser.

## Example `curl` Workflow

```bash
# 1. Register a student and a teacher
curl -s -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"Asha Rao","email":"asha@example.com","password":"Passw0rd!","role":"STUDENT"}'

curl -s -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"name":"Dr. Mehta","email":"mehta@example.com","password":"Passw0rd!","role":"TEACHER"}'

# 2. Log in and capture tokens
STUDENT_TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"asha@example.com","password":"Passw0rd!"}' | jq -r '.token')

TEACHER_TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"mehta@example.com","password":"Passw0rd!"}' | jq -r '.token')

# 3. Student creates a question (returns id, e.g. 1)
curl -s -X POST http://localhost:8080/api/questions \
  -H "Authorization: Bearer $STUDENT_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"title":"What is a deadlock?","body":"Can you explain the four Coffman conditions?"}'

# 4. Teacher answers question 1 (moves OPEN -> ANSWERED)
curl -s -X POST http://localhost:8080/api/questions/1/answers \
  -H "Authorization: Bearer $TEACHER_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"body":"Mutual exclusion, hold and wait, no preemption, and circular wait."}'

# 5. Student resolves question 1 (moves ANSWERED -> RESOLVED)
curl -s -X PATCH http://localhost:8080/api/questions/1/status \
  -H "Authorization: Bearer $STUDENT_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"status":"RESOLVED"}'
```

## Design Decisions & Known Limitations

- **Why Java `record` DTOs instead of Lombok or returning entities:** Records are built into Java 21, keep DTOs immutable and easy to read, and prevent accidentally leaking internal fields such as `passwordHash` or triggering lazy-loading errors during JSON serialization.
- **Why stateless JWT:** Keeps the API horizontally scalable without server-side session storage.
- **Why transition rules live in `QuestionStatus`:** Centralizes the state machine in one testable enum method (`canTransitionTo`) rather than duplicating `if` checks across services.
- **Avoiding N+1 queries:** `QuestionRepository` uses `@EntityGraph(attributePaths = "author")` on paged queries, and `QuestionServiceImpl` batches answer counts via `AnswerRepository.countByQuestionIds`.
- **Known limitations:** Uses `spring.jpa.hibernate.ddl-auto=update` (a learning-project trade-off; production services should use Flyway or Liquibase migrations) and does not implement refresh tokens or token revocation.
