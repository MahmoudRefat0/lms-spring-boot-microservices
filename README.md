# Route LMS

[![CI](https://github.com/MahmoudRefat0/lms-spring-boot-microservices/actions/workflows/ci.yml/badge.svg)](https://github.com/MahmoudRefat0/lms-spring-boot-microservices/actions/workflows/ci.yml)

Backend of a learning management system. Students enroll in cohorts, complete lessons and submit homework. Instructors grade, and the system issues certificates that anyone can verify. An AI assistant answers questions about a lesson and drafts feedback for the instructor.

Built with Java 21, Spring Boot 3.5, Oracle 23ai Free, Redis, Spring Security with JWT, Spring AI and Docker.

**Live Swagger UI:** not deployed yet

## Contents

- [Run the system](#run-the-system)
- [Environment variables](#environment-variables)
- [Architecture](#architecture)
- [Database](#database)
- [Endpoints](#endpoints)
- [Postman](#postman)
- [Tests](#tests)
- [Questions and answers](#questions-and-answers)
- [Bonus tasks](#bonus-tasks)

## Run the system

You need Docker with at least 4 GB of memory, and a Gemini API key from [Google AI Studio](https://aistudio.google.com).

1. Copy `.env.example` to `.env` and fill in the empty values.
2. Start everything:

   ```bash
   docker compose up
   ```

3. Open http://localhost:8080/swagger-ui/index.html

The first start takes a few minutes, because it builds both services and creates the database.

With `SPRING_PROFILES_ACTIVE=dev` the empty database gets sample data. Every sample user has the password `Password123`:

| Role | Email |
|---|---|
| ADMIN | `admin@route.dev` |
| INSTRUCTOR | `mona@route.dev`, `karim@route.dev` |
| STUDENT | `ahmed@route.dev`, `sara@route.dev`, `omar@route.dev`, `nour@route.dev`, `youssef@route.dev` |

With `prod` there is no sample data. The first admin is created from `ADMIN_EMAIL` and `ADMIN_PASSWORD`.

## Environment variables

| Variable | Required | Meaning |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | no | `dev` loads sample data. The default in Docker is `prod` |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | with `prod` | The first admin. Used only when the database has no admin |
| `DB_URL` | outside Docker | JDBC URL. Docker Compose sets its own |
| `DB_USERNAME`, `DB_PASSWORD` | yes | Oracle user of the application |
| `ORACLE_PASSWORD` | yes | Password of the Oracle SYS and SYSTEM users |
| `REDIS_HOST` | outside Docker | Redis host. Docker Compose sets its own |
| `JWT_SECRET` | yes | Signs the access tokens. At least 32 characters |
| `CORS_ALLOWED_ORIGIN` | no | The only frontend allowed to call the API from a browser |
| `INTERNAL_API_KEY` | yes | Secret shared by the two services |
| `AI_API_KEY` | yes | Gemini API key |
| `AI_PROVIDER` | no | `google-genai` (default) or `ollama` |
| `AI_MODEL` | no | Model name. Default: `gemini-3.5-flash-lite` |

Generate `JWT_SECRET` and `INTERNAL_API_KEY` with `openssl rand -hex 32`.

## Architecture

```mermaid
flowchart LR
    client[Client] -->|JWT| lms[lms-service :8080]
    lms --> oracle[(Oracle 23ai)]
    lms --> redis[(Redis cache)]
    lms -->|X-Internal-Key| assistant[assistant-service :8081]
    assistant --> ai[AI provider]
```

- **lms-service** holds all business features. It is the only service that clients call.
- **assistant-service** has no database. It is the only part that talks to the AI provider.

Each feature of `lms-service` has its own package with a controller, a service and a repository. Controllers return DTOs, never entities.

| Pattern | Where |
|---|---|
| Strategy and Factory | Late submission policies, in `assignment/policy` |
| Observer | `EnrollmentConfirmed` and `CertificateIssued` events with their listeners |
| Builder | `Certificate` |
| AOP | `SlowServiceAspect` logs service methods that take longer than 500 ms |

## Database

The tables are written by hand in [`schema.sql`](lms-service/src/main/resources/schema.sql). Hibernate only validates them.

![ERD](docs/erd.png)

### SQL injection

The cohort report uses `JdbcTemplate` with `?` placeholders. If the SQL were built by joining strings, a value such as `0 OR 1=1` would become part of the command and change what the query does. An attacker could read or delete data this way. With a placeholder, the database receives the SQL and the value separately, so the value is always treated as data.

## Endpoints

All paths start with `/api/v1`. "Any" means any logged-in user.

| Method | Path | Role | Description |
|---|---|---|---|
| POST | `/auth/register` | Public | Register as a student |
| POST | `/auth/login` | Public | Get an access token and a refresh token |
| POST | `/auth/refresh` | Public | Get a new access token |
| POST | `/auth/logout` | Any | Revoke the refresh tokens |
| GET | `/users/me` | Any | My profile |
| POST | `/admin/users` | ADMIN | Create an instructor |
| GET | `/courses` | Any | Published courses. Filters: `q`, `level`, `tag`. Paging: `page`, `size`, `sort` |
| GET | `/courses/{id}` | Any | Course with its lessons and tags. Cached for 10 minutes |
| POST | `/courses` | INSTRUCTOR, ADMIN | Create a draft course |
| PUT | `/courses/{id}` | Course instructor, ADMIN | Update a course |
| POST | `/courses/{id}/lessons` | Course instructor, ADMIN | Add a lesson |
| PATCH | `/courses/{id}/publish` | Course instructor, ADMIN | Publish a draft that has lessons |
| PATCH | `/courses/{id}/archive` | Course instructor, ADMIN | Archive a course |
| POST | `/admin/cohorts` | ADMIN | Open a cohort of a published course |
| PATCH | `/admin/cohorts/{id}/status` | ADMIN | Start or cancel a cohort |
| POST | `/admin/cohorts/{id}/close` | ADMIN | Calculate the final grades and issue certificates |
| GET | `/admin/cohorts/{id}/enrollments` | Course instructor, ADMIN | Students of a cohort |
| GET | `/admin/reports/cohorts` | ADMIN | Cohort report. Filter: `minEnrollments` |
| POST | `/cohorts/{id}/enrollments` | STUDENT | Enroll in a cohort |
| GET | `/enrollments/me` | STUDENT | My enrollments with progress |
| DELETE | `/enrollments/{id}` | STUDENT | Withdraw |
| POST | `/enrollments/{id}/lessons/{lessonId}/complete` | STUDENT | Complete a lesson |
| POST | `/cohorts/{id}/assignments` | Course instructor | Create an assignment |
| POST | `/assignments/{id}/submissions` | STUDENT | Submit once per assignment |
| GET | `/submissions/{id}` | Author, course instructor, ADMIN | View a submission. Everyone else gets 404 |
| PUT | `/submissions/{id}/grade` | Course instructor | Grade a submission |
| POST | `/assignments/{id}/ai-feedback` | Course instructor | AI feedback drafts for all ungraded submissions |
| POST | `/lessons/{id}/ask` | STUDENT | Ask the AI about a lesson. 10 questions per hour |
| GET | `/cohorts/{id}/leaderboard` | Students and instructor of the cohort | Top 10 students by final grade |
| GET | `/certificates/verify/{code}` | Public | Verify a certificate |

Every error has the same JSON shape: `timestamp`, `status`, `code`, `message` and `path`, plus `fieldErrors` for validation errors.

## Postman

Import both files from [`docs/postman`](docs/postman) and select the `Route LMS local` environment. Each login request saves its token, and the other requests use it automatically. Run folders 1 to 6 in order.

The verification code of a certificate is in the log of `lms-service`:

```bash
docker compose logs lms-service | grep Certificate
```

## Tests

The `lms-service` tests use a real Oracle database and Redis, so start both first:

```bash
docker compose up -d oracle redis
cd lms-service
mvn test
```

The `assistant-service` tests need nothing, and no test calls a real AI provider. GitHub Actions runs all tests and builds both images on every push to `main`.

The grade calculator was built test-first: the failing tests are in commit `26fcb70` and the implementation is in `9fe94a4`.

## Questions and answers

### 1. Why is it safe to disable CSRF in this API?

A CSRF attack works because the browser adds cookies to every request by itself. This API has no session and no cookies: the client puts the JWT in the `Authorization` header, and another website cannot make the browser add it.

### 2. What was the N+1 problem in course details, and how did you fix it?

The course was loaded first, and its instructor, tags and lessons were loaded by separate queries when the response was built. One request ran 4 queries, and a list of courses would repeat them for every course. An `@EntityGraph` on the repository method now loads everything with joins in 1 query. Lessons are a `List` and tags are a `Set`, so Hibernate can fetch both together.

Before, 4 queries:

```text
2026-12-29T09:07:38.820+03:00  INFO com.route.lms.course.CourseDetailsTest : GET /api/v1/courses/2 started
2026-12-29T09:07:38.824+03:00 DEBUG org.hibernate.SQL : select c1_0.id,c1_0.created_at,c1_0.description,c1_0.instructor_id,c1_0.course_level,c1_0.prerequisite_id,c1_0.status,c1_0.title,c1_0.updated_at from courses c1_0 where c1_0.id=?
2026-12-29T09:07:38.831+03:00 DEBUG org.hibernate.SQL : select u1_0.id,u1_0.created_at,u1_0.email,u1_0.full_name,u1_0.password,u1_0.phone,u1_0.role from users u1_0 where u1_0.id=?
2026-12-29T09:07:38.838+03:00 DEBUG org.hibernate.SQL : select t1_0.course_id,t1_1.id,t1_1.name from course_tags t1_0 join tags t1_1 on t1_1.id=t1_0.tag_id where t1_0.course_id=?
2026-12-29T09:07:38.842+03:00 DEBUG org.hibernate.SQL : select l1_0.course_id,l1_0.id,l1_0.content,l1_0.duration_minutes,l1_0.order_index,l1_0.title from lessons l1_0 where l1_0.course_id=? order by l1_0.order_index
2026-12-29T09:07:38.847+03:00  INFO com.route.lms.course.CourseDetailsTest : GET /api/v1/courses/2 finished
```

After, 1 query:

```text
2026-12-29T09:08:40.098+03:00  INFO com.route.lms.course.CourseDetailsTest : GET /api/v1/courses/2 started
2026-12-29T09:08:40.100+03:00 DEBUG org.hibernate.SQL : select c1_0.id,c1_0.created_at,c1_0.description,c1_0.instructor_id,i1_0.id,i1_0.created_at,i1_0.email,i1_0.full_name,i1_0.password,i1_0.phone,i1_0.role,l1_0.course_id,l1_0.id,l1_0.content,l1_0.duration_minutes,l1_0.order_index,l1_0.title,c1_0.course_level,c1_0.prerequisite_id,c1_0.status,t1_0.course_id,t1_1.id,t1_1.name,c1_0.title,c1_0.updated_at from courses c1_0 join users i1_0 on i1_0.id=c1_0.instructor_id left join lessons l1_0 on c1_0.id=l1_0.course_id left join course_tags t1_0 on c1_0.id=t1_0.course_id left join tags t1_1 on t1_1.id=t1_0.tag_id where c1_0.id=? order by l1_0.order_index
2026-12-29T09:08:40.109+03:00  INFO com.route.lms.course.CourseDetailsTest : GET /api/v1/courses/2 finished
```

### 3. Why did you cache course details and not the course list?

Course details are read often, change rarely and have one simple key: the course id. When a course changes, only its own entry is removed. The list has a different result for every mix of search text, level, tag, page and sort. Most of those entries would be used once, and every course change would have to clear all of them.

The proof: the second call for the same course runs no SQL.

```text
2026-12-29T09:22:39.974+03:00  INFO com.route.lms.course.CourseCacheTest : Course details, first call started
2026-12-29T09:22:40.569+03:00 DEBUG org.hibernate.SQL : select c1_0.id,c1_0.created_at,c1_0.description,c1_0.instructor_id,i1_0.id,i1_0.created_at,i1_0.email,i1_0.full_name,i1_0.password,i1_0.phone,i1_0.role,l1_0.course_id,l1_0.id,l1_0.content,l1_0.duration_minutes,l1_0.order_index,l1_0.title,c1_0.course_level,c1_0.prerequisite_id,c1_0.status,t1_0.course_id,t1_1.id,t1_1.name,c1_0.title,c1_0.updated_at from courses c1_0 join users i1_0 on i1_0.id=c1_0.instructor_id left join lessons l1_0 on c1_0.id=l1_0.course_id left join course_tags t1_0 on c1_0.id=t1_0.course_id left join tags t1_1 on t1_1.id=t1_0.tag_id where c1_0.id=? order by l1_0.order_index
2026-12-29T09:22:40.615+03:00  INFO com.route.lms.course.CourseCacheTest : Course details, first call finished
2026-12-29T09:22:40.618+03:00  INFO com.route.lms.course.CourseCacheTest : Course details, second call started
2026-12-29T09:22:40.627+03:00  INFO com.route.lms.course.CourseCacheTest : Course details, second call finished
```

### 4. What happens to the LMS when assistant-service is down?

Only the AI features stop. Asking about a lesson returns `503 ASSISTANT_UNAVAILABLE`, and feedback drafts are counted as failed in the summary. Login, courses, enrollment, grading and certificates keep working, because they never call `assistant-service`. If it is slow instead of down, a 20-second timeout ends the call, so waiting requests cannot block the server.

## Bonus tasks

None yet.
