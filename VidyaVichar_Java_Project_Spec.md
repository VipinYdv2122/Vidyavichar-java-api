# VidyaVichar (Java) — Project Specification

> **How to use this file:** Give this whole document to an AI coding assistant (Claude Code, Cursor, Copilot, etc.) and use the prompt below. Build the project in the phases listed in Section 15, committing after each phase.

## 0. Prompt to give the AI

```
You are a senior Java engineer. Build the project described in the attached
specification (VidyaVichar_Java_Project_Spec.md) exactly as written.

Rules:
- Work phase by phase (Section 15). After each phase, make sure the project
  compiles and tests pass, then stop and show me the git commit message to use.
- Write complete, working code. No TODOs, no placeholders, no pseudo-code.
- Add short comments explaining WHY a design choice was made (I am a student
  learning Java and Spring Boot and must be able to explain every class).
- Use Java 21 and Spring Boot 3.x. Use constructor injection (no field @Autowired).
- Do not add features that are not in the spec unless they are marked "stretch".
- When something in the spec is ambiguous, pick the simplest option and tell me.
```

---

## 1. Overview

**VidyaVichar** is a classroom Q&A platform. Students post questions, teachers answer them, and each question moves through a controlled lifecycle (`OPEN` → `ANSWERED` → `RESOLVED`). It is a rewrite of an earlier MERN-stack version as a **Java 21 / Spring Boot REST API**.

**Purpose of this project (resume goal):** demonstrate Java 21, object-oriented design, REST APIs, SQL/JPA, authentication, unit/integration testing, Docker, Git and CI — the skills expected of an entry-level Java platform/backend engineer. The question lifecycle is deliberately a small **case/workflow** model.

**Repository name:** `vidyavichar-java-api`

---

## 2. Tech Stack

| Area | Choice |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.3.x (or latest 3.x) |
| Build tool | Maven (with Maven Wrapper `mvnw`) |
| Web | Spring Web (REST) |
| Persistence | Spring Data JPA (Hibernate), MySQL 8 |
| Test database | H2 in-memory (profile `test`) |
| Security | Spring Security 6, stateless JWT, BCrypt password hashing |
| JWT library | `io.jsonwebtoken:jjwt-api / jjwt-impl / jjwt-jackson` 0.12.x |
| Validation | Spring Boot Starter Validation (Jakarta Bean Validation) |
| API docs | `springdoc-openapi-starter-webmvc-ui` 2.x (Swagger UI at `/swagger-ui.html`) |
| Boilerplate | Lombok is **not** used. Use plain Java and Java `record`s for DTOs so the code is easy to explain. |
| Testing | JUnit 5, Mockito, Spring `MockMvc`, `@DataJpaTest` |
| Containers | Docker (multi-stage build), Docker Compose (app + MySQL) |
| CI | GitHub Actions |
| Stretch | Spring for Apache Kafka (publish an event when a question is answered) |

---

## 3. Project Structure

Base package: `com.vipin.vidyavichar`

```
vidyavichar-java-api/
├── .github/workflows/ci.yml
├── .gitignore
├── Dockerfile
├── docker-compose.yml
├── .env.example
├── pom.xml
├── mvnw, mvnw.cmd, .mvn/
├── README.md
└── src/
    ├── main/
    │   ├── java/com/vipin/vidyavichar/
    │   │   ├── VidyaVicharApplication.java
    │   │   ├── config/
    │   │   │   ├── SecurityConfig.java
    │   │   │   └── OpenApiConfig.java
    │   │   ├── controller/
    │   │   │   ├── AuthController.java
    │   │   │   ├── UserController.java
    │   │   │   └── QuestionController.java
    │   │   ├── dto/
    │   │   │   ├── RegisterRequest.java
    │   │   │   ├── LoginRequest.java
    │   │   │   ├── AuthResponse.java
    │   │   │   ├── UserResponse.java
    │   │   │   ├── QuestionRequest.java
    │   │   │   ├── QuestionResponse.java
    │   │   │   ├── AnswerRequest.java
    │   │   │   ├── AnswerResponse.java
    │   │   │   ├── StatusChangeRequest.java
    │   │   │   └── PageResponse.java
    │   │   ├── entity/
    │   │   │   ├── User.java
    │   │   │   ├── Question.java
    │   │   │   ├── Answer.java
    │   │   │   ├── Role.java              (enum)
    │   │   │   └── QuestionStatus.java    (enum with transition rules)
    │   │   ├── exception/
    │   │   │   ├── ResourceNotFoundException.java
    │   │   │   ├── ForbiddenOperationException.java
    │   │   │   ├── InvalidStatusTransitionException.java
    │   │   │   ├── DuplicateEmailException.java
    │   │   │   ├── ApiError.java          (record)
    │   │   │   └── GlobalExceptionHandler.java
    │   │   ├── repository/
    │   │   │   ├── UserRepository.java
    │   │   │   ├── QuestionRepository.java
    │   │   │   └── AnswerRepository.java
    │   │   ├── security/
    │   │   │   ├── JwtService.java
    │   │   │   ├── JwtAuthenticationFilter.java
    │   │   │   ├── CustomUserDetails.java
    │   │   │   └── CustomUserDetailsService.java
    │   │   └── service/
    │   │       ├── AuthService.java            (interface)
    │   │       ├── AuthServiceImpl.java
    │   │       ├── QuestionService.java        (interface)
    │   │       ├── QuestionServiceImpl.java
    │   │       └── UserService.java / UserServiceImpl.java
    │   └── resources/
    │       ├── application.yml
    │       └── application-test.yml
    └── test/java/com/vipin/vidyavichar/
        ├── entity/QuestionStatusTest.java
        ├── repository/QuestionRepositoryTest.java
        ├── service/AuthServiceTest.java
        ├── service/QuestionServiceTest.java
        ├── security/JwtServiceTest.java
        └── controller/
            ├── AuthControllerTest.java
            └── QuestionControllerTest.java
```

Layering rule: `controller → service (interface) → repository`. Controllers never touch repositories. Entities are never returned from controllers; always return DTOs.

---

## 4. Domain Model

### 4.1 Enums

**`Role`**: `STUDENT`, `TEACHER`

**`QuestionStatus`**: `OPEN`, `ANSWERED`, `RESOLVED`

`QuestionStatus` must contain the transition rules (this is the "workflow" feature):

| From | Allowed next states |
|---|---|
| `OPEN` | `ANSWERED` |
| `ANSWERED` | `RESOLVED`, `OPEN` (student says "still need help") |
| `RESOLVED` | none (terminal) |

Implement as a method on the enum, for example:

```java
public boolean canTransitionTo(QuestionStatus next) { ... }
```

### 4.2 Entities

**`User`** (table `users`)

| Field | Type | Constraints |
|---|---|---|
| id | Long | PK, auto-generated |
| name | String | not null, max 100 |
| email | String | not null, unique, max 150 |
| passwordHash | String | not null |
| role | Role | not null, stored as STRING |
| createdAt | Instant | not null, set on create |

**`Question`** (table `questions`)

| Field | Type | Constraints |
|---|---|---|
| id | Long | PK |
| title | String | not null, max 200 |
| body | String | not null, `TEXT` column |
| status | QuestionStatus | not null, default `OPEN`, stored as STRING |
| author | User | `@ManyToOne(fetch = LAZY)`, not null |
| createdAt | Instant | not null |
| updatedAt | Instant | not null, updated on every change |

**`Answer`** (table `answers`)

| Field | Type | Constraints |
|---|---|---|
| id | Long | PK |
| question | Question | `@ManyToOne(fetch = LAZY)`, not null |
| teacher | User | `@ManyToOne(fetch = LAZY)`, not null |
| body | String | not null, `TEXT` |
| createdAt | Instant | not null |

Relationships: one `User` has many `Question`s; one `Question` has many `Answer`s (a teacher may post more than one answer or follow-up).

Use `@PrePersist` / `@PreUpdate` (or `@CreatedDate` auditing) to fill `createdAt` / `updatedAt`.

---

## 5. REST API

Base path: `/api`. All request/response bodies are JSON. All endpoints except register, login, Swagger and health require header `Authorization: Bearer <jwt>`.

### 5.1 Auth

| Method | Path | Access | Description |
|---|---|---|---|
| POST | `/api/auth/register` | public | Create a user (role chosen in request) |
| POST | `/api/auth/login` | public | Validate credentials, return JWT |

**RegisterRequest**
```json
{ "name": "Asha Rao", "email": "asha@example.com", "password": "Passw0rd!", "role": "STUDENT" }
```
Validation: `name` not blank (≤100); `email` valid format; `password` min 8 chars; `role` not null.
Response `201 Created`: `UserResponse` (`id, name, email, role`). Duplicate email → `409 Conflict`.

**LoginRequest**
```json
{ "email": "asha@example.com", "password": "Passw0rd!" }
```
Response `200 OK`: 
```json
{ "token": "<jwt>", "tokenType": "Bearer", "expiresInMs": 3600000, "user": { "id": 1, "name": "Asha Rao", "email": "asha@example.com", "role": "STUDENT" } }
```
Bad credentials → `401 Unauthorized` with the standard error body (do not reveal whether the email exists).

### 5.2 Users

| Method | Path | Access | Description |
|---|---|---|---|
| GET | `/api/users/me` | authenticated | Return the current user's profile |

### 5.3 Questions

| Method | Path | Access | Description |
|---|---|---|---|
| POST | `/api/questions` | `STUDENT` | Create a question (status starts `OPEN`) |
| GET | `/api/questions` | authenticated | List questions (see visibility rules) |
| GET | `/api/questions/{id}` | owner student or any teacher | Get one question with its answers |
| PUT | `/api/questions/{id}` | owner student | Edit title/body, only while status is `OPEN` |
| DELETE | `/api/questions/{id}` | owner student | Delete, only while status is `OPEN` |
| POST | `/api/questions/{id}/answers` | `TEACHER` | Add an answer; moves `OPEN → ANSWERED` |
| GET | `/api/questions/{id}/answers` | owner student or any teacher | List answers for a question |
| PATCH | `/api/questions/{id}/status` | owner student | Move `ANSWERED → RESOLVED` or `ANSWERED → OPEN` |

**QuestionRequest**: `{ "title": "...", "body": "..." }` — title not blank ≤200, body not blank ≤5000.

**QuestionResponse**:
```json
{
  "id": 12, "title": "What is a deadlock?", "body": "...", "status": "ANSWERED",
  "authorId": 1, "authorName": "Asha Rao",
  "answerCount": 1, "createdAt": "2026-01-10T09:30:00Z", "updatedAt": "2026-01-10T10:02:00Z"
}
```
`GET /api/questions/{id}` additionally includes an `answers` array of `AnswerResponse` (`id, teacherId, teacherName, body, createdAt`).

**AnswerRequest**: `{ "body": "..." }` — not blank, ≤5000.

**StatusChangeRequest**: `{ "status": "RESOLVED" }` — only `RESOLVED` or `OPEN` are accepted here. (`ANSWERED` can only be set by posting an answer.)

**Visibility rules for `GET /api/questions`:**
- `STUDENT` sees only their own questions.
- `TEACHER` sees all questions.
- Optional query params: `status` (enum filter), `page` (default 0), `size` (default 10, max 50), `sort` (default `createdAt,desc`).
- Response is `PageResponse<QuestionResponse>`: `content, page, size, totalElements, totalPages`.

**Business rules (enforce in the service layer, not the controller):**
1. Only a `STUDENT` can create questions; only a `TEACHER` can answer.
2. A student can read/edit/delete/change status only of **their own** question → otherwise `403`.
3. Posting an answer to an `OPEN` question sets status to `ANSWERED`. Posting to an `ANSWERED` question keeps it `ANSWERED`. Posting to a `RESOLVED` question → `409`.
4. Status transitions must follow Section 4.1; an illegal transition → `409 Conflict` via `InvalidStatusTransitionException`.
5. Edit/delete is allowed only while `OPEN`; otherwise `409`.
6. Unknown question id → `404`.

---

## 6. Security Design

- Stateless: `SessionCreationPolicy.STATELESS`; CSRF disabled (token-based API).
- `SecurityFilterChain` bean (Spring Security 6 style, no `WebSecurityConfigurerAdapter`).
- Public paths: `/api/auth/**`, `/swagger-ui/**`, `/swagger-ui.html`, `/v3/api-docs/**`, `/actuator/health`.
- Everything else requires authentication.
- Role checks via `@PreAuthorize("hasRole('TEACHER')")` with `@EnableMethodSecurity`, **plus** ownership checks in the service layer (roles alone aren't enough for "owner only").
- Passwords hashed with `BCryptPasswordEncoder`.
- `JwtService`: generate token (subject = email, claims: `userId`, `role`), validate signature and expiry, extract claims. Secret and expiry come from configuration (not hard-coded).
- `JwtAuthenticationFilter extends OncePerRequestFilter`: read `Authorization: Bearer ...`, validate, load user, set `SecurityContext`.
- Return JSON error bodies (Section 7) for `401` (custom `AuthenticationEntryPoint`) and `403` (custom `AccessDeniedHandler`).
- Never log passwords or tokens.

---

## 7. Error Handling and Validation

Single `@RestControllerAdvice` (`GlobalExceptionHandler`) returning this record for every error:

```java
public record ApiError(Instant timestamp, int status, String error, String message,
                       String path, Map<String, String> fieldErrors) {}
```

| Exception | HTTP status |
|---|---|
| `MethodArgumentNotValidException` | 400 (fill `fieldErrors`) |
| `HttpMessageNotReadableException` (bad JSON/enum) | 400 |
| `AuthenticationException` / bad credentials | 401 |
| `AccessDeniedException` / `ForbiddenOperationException` | 403 |
| `ResourceNotFoundException` | 404 |
| `DuplicateEmailException`, `InvalidStatusTransitionException` | 409 |
| Any other `Exception` | 500 (generic message, log the stack trace, never leak internals) |

---

## 8. Configuration

**`application.yml`** — everything environment-specific comes from environment variables with local defaults:

```yaml
spring:
  datasource:
    url: ${DB_URL:jdbc:mysql://localhost:3306/vidyavichar}
    username: ${DB_USERNAME:vidya}
    password: ${DB_PASSWORD:vidya_pass}
  jpa:
    hibernate:
      ddl-auto: update        # fine for a learning project; mention in README
    open-in-view: false
app:
  jwt:
    secret: ${JWT_SECRET:change-me-to-a-long-random-string-at-least-32-bytes}
    expiration-ms: ${JWT_EXPIRATION_MS:3600000}
management:
  endpoints:
    web:
      exposure:
        include: health
```

**`application-test.yml`**: H2 in-memory datasource (`jdbc:h2:mem:testdb`), `ddl-auto: create-drop`, a fixed test JWT secret.

**`.env.example`** lists `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `JWT_EXPIRATION_MS`, `MYSQL_ROOT_PASSWORD`. Real `.env` is in `.gitignore`.

Add `spring-boot-starter-actuator` only for `/actuator/health`.

---

## 9. Testing Requirements

Target **at least 20 tests**, all passing with `mvn verify` and **no running MySQL needed** (use H2 / mocks).

| Test class | What to cover |
|---|---|
| `QuestionStatusTest` | Every allowed and disallowed transition in the table |
| `JwtServiceTest` | Token generation, claim extraction, expired token rejected, tampered token rejected |
| `AuthServiceTest` (Mockito) | Register success, duplicate email, password is hashed, login success/failure |
| `QuestionServiceTest` (Mockito) | Student creates question; teacher cannot create; non-owner gets forbidden; answering moves OPEN→ANSWERED; answering RESOLVED fails; illegal transition fails; edit/delete blocked when not OPEN |
| `QuestionRepositoryTest` (`@DataJpaTest`) | Find by author with paging; filter by status; ordering |
| `AuthControllerTest` (`@SpringBootTest` + `MockMvc`, profile `test`) | Register 201, duplicate 409, validation 400, login 200 + token, bad login 401 |
| `QuestionControllerTest` (`MockMvc`) | No token → 401; student creating → 201; teacher creating → 403; student cannot see another student's question; teacher answers; student resolves; pagination params |

Use clear test names, e.g. `answeringOpenQuestion_movesStatusToAnswered`.

---

## 10. Docker

**`Dockerfile`** — multi-stage:
1. Build stage: `eclipse-temurin:21-jdk` (or a Maven image), run `./mvnw -B -DskipTests package`.
2. Runtime stage: `eclipse-temurin:21-jre`, copy the jar, run as a non-root user, `EXPOSE 8080`, `ENTRYPOINT ["java","-jar","/app/app.jar"]`.

**`docker-compose.yml`**:
- Service `db`: `mysql:8`, env for database/user/password from `.env`, named volume for data, a **healthcheck** (`mysqladmin ping`).
- Service `app`: built from the Dockerfile, `depends_on: db: condition: service_healthy`, env vars `DB_URL=jdbc:mysql://db:3306/vidyavichar` etc., port `8080:8080`.

Running `docker compose up --build` must start everything with no manual DB setup.

---

## 11. CI (GitHub Actions)

`.github/workflows/ci.yml`, triggered on `push` and `pull_request`:

1. `actions/checkout`
2. `actions/setup-java` with `distribution: temurin`, `java-version: 21`, `cache: maven`
3. `./mvnw -B verify`

Add a build-status badge to the README.

---

## 12. README.md Requirements

The README is part of the deliverable. Include:

1. One-paragraph description and the lifecycle diagram (`OPEN → ANSWERED → RESOLVED`, with the `ANSWERED → OPEN` reopen path).
2. Tech stack list.
3. Architecture overview: controller → service → repository, JWT flow in 3–4 lines.
4. Endpoint table (copy from Section 5).
5. How to run: `docker compose up --build`, and how to run tests with `./mvnw verify`.
6. Example `curl` commands: register, login, create question, answer, resolve.
7. Where Swagger UI lives (`http://localhost:8080/swagger-ui.html`).
8. Design decisions (why DTOs, why stateless JWT, why status rules live in the enum) and known limitations (`ddl-auto: update` instead of migrations, no refresh tokens).
9. Optional: screenshot of Swagger UI.

---

## 13. Stretch Goal — Kafka Event (do only after everything above works)

- Add `spring-kafka` and a `kafka` service (e.g. `apache/kafka` image in KRaft mode) to Docker Compose.
- When a teacher answers a question, publish a `QuestionAnsweredEvent` (`questionId, studentId, teacherId, answeredAt`) to topic `question.answered` using `KafkaTemplate`.
- Add a small `@KafkaListener` consumer that logs the event (stands in for a notification service).
- Make Kafka **optional** via a property (`app.kafka.enabled=false` by default) so tests and the basic Compose setup don't require it.
- Add one unit test verifying the event is published when an answer is created (mock `KafkaTemplate`).

---

## 14. Coding Standards

- Java 21 features welcome where natural: `record` DTOs, `switch` expressions, `var` for obvious locals.
- Constructor injection only. Services depend on interfaces.
- `@Transactional` on service methods that write; `readOnly = true` on reads.
- Avoid N+1 queries: use `JOIN FETCH` or `@EntityGraph` where answers/authors are loaded.
- No business logic in controllers or entities (except the enum's transition rule).
- Meaningful names, small methods, JavaDoc on public service interfaces.
- `.gitignore` must exclude `target/`, `.env`, IDE folders.

---

## 15. Build Phases (commit after each)

| Phase | Work | Suggested commit message |
|---|---|---|
| 1 | Maven project, dependencies, `application.yml`, entities, enums, repositories, MySQL via Compose | `feat: project skeleton, entities and repositories` |
| 2 | JWT security, register/login, `/users/me`, role-based access | `feat: JWT authentication and role-based access` |
| 3 | Question + answer endpoints, status workflow, visibility and ownership rules, pagination | `feat: question lifecycle and answer endpoints` |
| 4 | Validation, `GlobalExceptionHandler`, consistent error bodies | `feat: validation and global error handling` |
| 5 | All tests from Section 9 | `test: unit and integration tests` |
| 6 | Dockerfile, Compose app service, GitHub Actions, OpenAPI config | `chore: docker, CI and API docs` |
| 7 | README with examples and diagram | `docs: add README` |
| 8 | (Stretch) Kafka event | `feat: publish question.answered event to Kafka` |

---

## 16. Acceptance Checklist

- [ ] `docker compose up --build` starts the API and MySQL; `/actuator/health` returns `UP`.
- [ ] `./mvnw verify` passes with 20+ tests and no external services.
- [ ] A student can register, log in, create a question, and see only their own questions.
- [ ] A teacher can see all questions, answer one, and the status becomes `ANSWERED`.
- [ ] The student can mark it `RESOLVED`; further answers or edits return `409`.
- [ ] Illegal actions return the correct `401/403/404/409` with the standard error JSON.
- [ ] Swagger UI lists all endpoints and supports the Bearer token.
- [ ] No secrets committed; `.env.example` present.
- [ ] GitHub Actions run is green; README has the badge, run steps and curl examples.

---

## 17. Resume Bullets (fill in real numbers after finishing)

- Built a Java 21 / Spring Boot REST API for classroom Q&A with JWT authentication, role-based access (student/teacher) and a validated question lifecycle (open, answered, resolved) backed by MySQL and JPA.
- Wrote **N** JUnit 5 / Mockito / MockMvc tests; containerized the API and database with Docker Compose and automated builds and tests with GitHub Actions.
- *(If stretch done)* Published domain events to Apache Kafka when questions were answered, decoupling notifications from the request path.
