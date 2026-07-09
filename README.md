# OfficeQueue

Multi-course office hours queue and FAQ. Students ask questions and join a live
queue; TAs claim and resolve them; resolved questions become a searchable,
topic-tagged FAQ. Instructors get a simple dashboard of what students are stuck on.

Roles are **per course** (STUDENT / TA / INSTRUCTOR). A user can be a TA in one
course and a student in another.

## Stack

- **Backend:** Java 21, Spring Boot 3, MongoDB 7, JWT + BCrypt
- **Frontend:** React (Vite), React Router, plain `fetch`, minimal CSS
- **Updates:** HTTP polling every 4s (no WebSocket)
- **Tests:** JUnit 5 + Mockito; Testcontainers for integration / claim race

## What's in scope (this pass)

- Register / login (JWT in `localStorage`)
- Create course (creator becomes INSTRUCTOR) and join by course code as STUDENT
- Instructor staff management (add TA by email) and custom-field config
- Ask a question with topic + dynamic custom fields
- Live queue with **computed** position (never stored)
- Atomic claim via MongoDB `findAndModify` (no double-claim)
- Resolve → FAQ text search + topic filter
- Instructor dashboard: topic frequency, avg resolution time, queue depth over time
- Five-page minimum frontend against the real API

## Deliberately not built yet

Email/SMS notifications, calendar / multi-term scheduling, TA shift management,
file attachments, dashboard charts, WebSocket live updates, design polish, mobile
responsiveness, toasts / skeletons / optimistic UI.

These were scoped out so this pass could focus on concurrency (claim),
custom-field validation, and a working end-to-end flow.

## Why MongoDB

Different courses need different structured metadata on a question (e.g. VM image
version vs problem-set part). That shape isn't known at compile time. A document
store lets each `Question` carry course-specific `customFieldValues`, validated in
the service layer against `course.customFields`. FAQ is not a separate collection —
it is `Question` documents with `status = RESOLVED`.

## Project layout

```
OfficeQueue/
  backend/           Spring Boot API
  frontend/          Vite React app
  docker-compose.yml MongoDB (+ optional backend image)
  OfficeQueue_BuildSpec.md
```

## Run locally

### 1. MongoDB

```bash
docker compose up -d mongodb
```

### 2. Backend

```bash
cd backend
./mvnw spring-boot:run
```

API: `http://localhost:8080`

### 3. Frontend

```bash
cd frontend
npm install
npm run dev
```

UI: `http://localhost:5173` (Vite proxies `/auth`, `/courses`, `/questions` to the API)

### Full stack via Docker

```bash
docker compose up --build
```

Then run the frontend with `npm run dev` as above (compose runs Mongo + backend).

## API overview

| Endpoint | Access |
|---|---|
| `POST /auth/register`, `POST /auth/login` | public |
| `GET /auth/me` | authenticated |
| `POST /courses`, `GET /courses`, `POST /courses/join` | authenticated |
| `PATCH /courses/{id}/staff` | INSTRUCTOR |
| `PATCH /courses/{id}/custom-fields` | INSTRUCTOR |
| `POST /courses/{id}/questions` | enrolled |
| `GET /courses/{id}/queue` | enrolled |
| `GET /courses/{id}/faq?topic=&q=` | enrolled |
| `GET /courses/{id}/dashboard` | INSTRUCTOR |
| `PATCH /questions/{id}/claim` | TA+ |
| `PATCH /questions/{id}/resolve` | claimant or INSTRUCTOR |

## Tests

```bash
cd backend
./mvnw test
```

Includes:

- Custom-field validation unit tests
- Claim unit tests (Mockito on `findAndModify`)
- Testcontainers flow: register → course → custom fields → ask → claim → resolve → FAQ
- Concurrent claim race: exactly one of two TAs succeeds

## Manual claim-race check

1. Open two browser tabs as two different TAs on the same queue.
2. Ask a question as a student.
3. Click **Claim** in both tabs nearly at once.
4. One succeeds; the other shows “This question was just claimed by someone else”.
