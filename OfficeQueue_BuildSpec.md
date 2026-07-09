# OfficeQueue — Build Spec

A multi-course office hours queue and FAQ system. Students ask questions and join a
live queue instead of a physical line; TAs claim and resolve questions; resolved
questions become a searchable, topic-tagged FAQ so repeat questions get answered
before a student even joins the queue. Instructors get a dashboard of what's actually
confusing students.

Reuses the auth/security pattern from the earlier TicketFlow project (JWT, Spring
Security, BCrypt) — no need to redesign that part, just adapt it to per-course roles
instead of a single global role.

## Tech stack

- Java 21, Spring Boot 3 (Web, Data MongoDB, Security, Validation)
- MongoDB 7
- JWT auth (jjwt)
- React (Vite) frontend, plain `fetch`, React Router, minimal CSS — see frontend
  scope below
- Polling for queue updates (no WebSocket) — refresh every 3–5s
- JUnit 5 + Mockito for unit tests, Testcontainers for integration tests
- Docker Compose for local run (backend + MongoDB; run the frontend with `npm run
  dev` separately during development)

## Roles

A user's role is **per course**, not global. A user can be a TA in one course and a
student in another.

| Role | Can do |
|---|---|
| STUDENT | ask a question, join queue, see own position, search FAQ |
| TA | everything a student can, plus: see full queue, claim, resolve |
| INSTRUCTOR | everything a TA can, plus: dashboard, manage course staff, create course |

## Data model

```
User {
  id, email, passwordHash, displayName,
  enrollments: [ { courseId, role: STUDENT | TA | INSTRUCTOR } ]
}

Course {
  id, code, name, term,
  topics: [String],              // fixed tag vocabulary for this course
  customFields: [                 // course-defined extra fields on a question
    { name: String, label: String, type: TEXT | NUMBER | SELECT,
      options: [String],          // only used when type = SELECT
      required: Boolean }
  ]
}

Question {
  id, courseId, studentId,
  title, body,
  topic: String,                 // must be one of course.topics
  customFieldValues: { <fieldName>: <value> },  // shape driven by course.customFields
  status: QUEUED | CLAIMED | RESOLVED,
  claimedBy: String | null,
  answer: String | null,
  createdAt, claimedAt, resolvedAt
}
```

### Why this earns the MongoDB choice (read this before defending it in an interview)

Different courses genuinely need different structured metadata on a question — a
systems course might want "VM image version," a theory course might want "problem
set part," a data course might want "dataset version." That set of fields isn't known
at compile time and varies per course. In a relational model, this forces either a
very wide, mostly-null `questions` table (one column per possible field across every
course that will ever exist) or an EAV side table (`question_id, field_name,
field_value` rows) — both are known relational anti-patterns for exactly this shape
of problem. A document store lets each `Question` simply carry the fields relevant to
its own course, validated against `course.customFields` at write time in the service
layer (not enforced by the database schema, which is the tradeoff you're accepting
by choosing this model — validation is your job now, not Postgres's `NOT NULL`
constraint's job).

This is different from the original justification in TicketFlow (embedded comments to
avoid a join). Here the NoSQL case is schema variability across tenants (courses),
not access-pattern optimization. Know the difference; an interviewer may ask "what if
your data were this shape instead" as a follow-up, and conflating the two arguments
will show.

**Companion note on Strata (your other project):** its schema — impression logs,
multi-table joins to build training features, controlled migrations via Alembic — is
genuinely relational and stays on PostgreSQL. Don't rework it to force in Mongo; the
existing design is already correctly justified. Between the two projects you now have
one real relational-fit story and one real document-store-fit story, which is a much
stronger portfolio than two projects on the same database for different reasons.

Design notes to carry into implementation:
- Roles are embedded on `User.enrollments` rather than a separate membership
  collection, because the dominant read pattern is "what can this user do right now,"
  which should be a single document read, not a join.
- There is no separate FAQ collection. The FAQ *is* `Question` documents where
  `status = RESOLVED`, filtered by `courseId` and searched via a MongoDB text index
  on `title` + `body`, with `topic` as an exact-match filter. One schema serves both
  the live queue and the FAQ.
- Queue position is never stored. It's computed as `count(status = QUEUED AND
  courseId = X AND createdAt < this.createdAt)` at read time.

### Indexes to create
```
db.questions.createIndex({ title: "text", body: "text" })
db.questions.createIndex({ courseId: 1, status: 1, createdAt: 1 })
db.users.createIndex({ email: 1 }, { unique: true })
```

## The one piece of real business logic: claiming a question

Two TAs can click "claim" on the same question at nearly the same moment. This must
be handled with an atomic conditional update, not a read-check-write, or you get a
double-claim race:

```java
Query query = Query.query(
    Criteria.where("id").is(questionId).and("status").is(QueuedStatus.QUEUED)
);
Update update = Update.update("status", QuestionStatus.CLAIMED)
    .set("claimedBy", taId)
    .set("claimedAt", Instant.now());

Question result = mongoTemplate.findAndModify(
    query, update, FindAndModifyOptions.options().returnNew(true), Question.class
);

if (result == null) {
    throw new AlreadyClaimedException("This question was just claimed by someone else");
}
```

`findAndModify` (or `findOneAndUpdate`) performs the check-and-set atomically on the
database side, so whichever request arrives first wins and the second gets a clean
`null` back — no double-booking, no lock table needed.

This is the one method that needs a concurrency-focused unit test: simulate two
claims on the same question and assert exactly one succeeds (can be tested with two
threads calling the service against a shared Testcontainers MongoDB instance, or by
asserting on the `findAndModify` conditional logic directly with Mockito for the unit
test, plus a real Testcontainers integration test for the actual race).

## API surface

| Endpoint | Roles | Notes |
|---|---|---|
| `POST /auth/register`, `/auth/login` | none | reused from TicketFlow |
| `POST /courses` | any authenticated user | creator becomes INSTRUCTOR |
| `PATCH /courses/{id}/staff` | INSTRUCTOR | add/remove TAs by email |
| `PATCH /courses/{id}/custom-fields` | INSTRUCTOR | define/edit the custom field list for the course |
| `POST /courses/{id}/questions` | STUDENT+ | topic must be in course.topics; customFieldValues validated against course.customFields (required fields present, SELECT values in options, correct type) |
| `GET /courses/{id}/queue` | any enrolled role | paginated, ordered by createdAt |
| `PATCH /questions/{id}/claim` | TA+ | atomic conditional update, see above |
| `PATCH /questions/{id}/resolve` | TA+ (must be the claimant, or INSTRUCTOR) | sets answer + resolvedAt |
| `GET /courses/{id}/faq?topic=&q=` | any enrolled role | text search + topic filter |
| `GET /courses/{id}/dashboard` | INSTRUCTOR | aggregation pipelines, see below |

Every endpoint under `/courses/{id}/...` first checks the caller's `enrollments` for
an entry matching `courseId`; missing entry → 403. Write one shared helper for this
check and reuse it — do not duplicate the lookup per controller.

## Dashboard aggregations (Instructor only)

Three MongoDB aggregation pipelines, computed on demand — no background job, no
snapshot table:

1. **Topic frequency**: `$match` resolved questions this term → `$group by topic,
   count`.
2. **Average resolution time per topic**: `$group by topic`, average of
   `resolvedAt - createdAt`.
3. **Queue depth over time**: for each time bucket, count questions where
   `createdAt <= bucketTime AND (resolvedAt > bucketTime OR resolvedAt is null)`.
   Bucket hourly or daily depending on the term length; compute this in the service
   layer by iterating buckets and running the count query per bucket (fine at this
   scale — do not over-engineer this into a streaming pipeline).

## Build order for Cursor

**Backend**
1. Scaffold project (reuse TicketFlow's `pom.xml`, security config, JWT util —
   copy and adapt rather than rewrite).
2. `User`, `Course`, `Question` models + repositories.
3. Auth (register/login) — near-identical to TicketFlow.
4. Course creation + staff management (instructor-only).
5. Custom field config endpoint (`PATCH /courses/{id}/custom-fields`) and the
   validation service that checks a submitted `customFieldValues` map against a
   course's field definitions (required fields present, SELECT values in the
   allowed options, correct type per field).
6. Ask-a-question endpoint, validated against both `topics` and `customFields`.
7. Queue read endpoint (computed position, paginated).
8. Claim endpoint — implement the atomic `findAndModify` logic first, then write the
   concurrency test before moving on. This is the part worth getting right.
9. Resolve endpoint.
10. FAQ search endpoint (text index + topic filter).
11. Dashboard aggregations.
12. Unit tests per service (Mockito), one integration test per major flow
    (Testcontainers): register → create course → configure custom fields → ask
    question with custom fields → claim → resolve → appears in FAQ.

**Frontend — minimum viable scope only, do not over-build this pass**

Plain React (Vite), React Router, `fetch` calls straight to the backend, no state
management library, minimal CSS (functional, not polished). JWT stored in
`localStorage` (this is a real deployed app you control, not a Claude artifact, so
that restriction doesn't apply here). Five pages, nothing more for this pass:

1. **Login / Register** — one page, toggle between the two modes.
2. **Course list** — list courses the user is enrolled in; a button to create a
   course (becomes instructor) or join one by code.
3. **Queue page** (per course) — this is the core page:
   - a form to ask a question: title, body, topic dropdown (from `course.topics`),
     and the custom fields rendered dynamically from `course.customFields`
     (a TEXT field renders as an input, SELECT renders as a dropdown, NUMBER
     renders as a number input)
   - the live queue list below it, polling every 4 seconds
   - students see their own position highlighted; TAs/instructors see a "Claim"
     button on each row and a "Resolve" button + answer textarea on their own
     claimed questions
4. **FAQ page** — a search box (hits `/faq?q=`) plus a topic filter dropdown,
   showing resolved questions and their answers.
5. **Dashboard page** (instructor only) — plain tables for topic frequency and
   average resolution time. No charts yet.

Explicitly deferred to a later pass, once the above works end to end:
- Charts/visualizations on the dashboard (recharts or similar)
- Styling/design pass (this version should look like a functional prototype, not a
  polished product)
- Real-time updates via WebSocket instead of polling
- Any mobile responsiveness work
- Toast notifications, loading skeletons, optimistic UI updates

Build the frontend against the real backend once the backend endpoints from steps
1–9 above are working, not against mocks — the whole point of a minimum frontend
pass is proving the two sides actually talk to each other correctly, including the
race-condition behavior on claim (two browser tabs claiming the same question should
show one success and one "already claimed" error).

**Finishing**
13. README with the same honesty pattern as TicketFlow: state clearly what's in
    scope (this list) and what's deliberately left out.

## What's intentionally out of scope (this pass)

Email/SMS notifications, calendar integration across terms, TA scheduling/shift
management, file attachments on questions, dashboard charts/visualizations,
WebSocket-based live updates, any visual design/polish pass, mobile responsiveness.
If asked in an interview: these were scoped out deliberately to keep the
concurrency logic, the custom-fields validation, and a working end-to-end flow as
the focus of this pass — not because they were forgotten. The README should list
these explicitly as "not yet built" rather than staying silent on them.
