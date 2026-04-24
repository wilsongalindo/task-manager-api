# Task Manager API

Spring Boot REST API for **tasks** with a **checklist** (task items), a **workflow status** state machine, **search** and **pending-by-execution-date** queries, and **read-only alerts** (overdue / due soon). Persistence is **PostgreSQL** via **JPA**; schema is managed with **Flyway**.

---

## Overview

| Aspect | Choice |
|--------|--------|
| Runtime | **Java 21** |
| Framework | **Spring Boot 3.5** (Web, Data JPA, Validation, Actuator) |
| Build | **Gradle** (Groovy DSL) |
| Database | **PostgreSQL** (H2 in tests) |
| API docs | **springdoc-openapi** → Swagger UI |
| Migrations | **Flyway** under `src/main/resources/db/migration` |

Core capabilities:

- CRUD for tasks under **`/tasks`**
- CRUD + **PATCH toggle** for checklist items under **`/tasks/{taskId}/items`**
- **Status transitions** enforced in the application layer (Strategy pattern)
- **Composite** create/update for task + items (`/with-items`)
- **Search** (`GET /tasks/search`) and **pending execution** slice (`GET /tasks/pending`)
- **Alerts** at **`GET /api/alerts`** (computed, not stored)

---

## Architecture

Packages follow a **layered** layout under `com.taskmanager`:

```mermaid
flowchart TB
  subgraph api["api"]
    C[REST controllers]
    E[GlobalExceptionHandler + ApiError]
  end
  subgraph application["application"]
    DTO[dto: requests + responses]
    EXC[exception: not-found / validation failures]
    S[TaskService / TaskItemService / AlertService]
    TASK[task: listing specs + checklist sync]
    SM[taskstate: strategies + factory]
  end
  subgraph domain["domain"]
    T[Task / TaskItem entities]
    TS[TaskStatus / TaskPendingExecution]
  end
  subgraph infrastructure["infrastructure"]
    R[JPA repositories + Specifications]
    CFG[Config: JPA auditing, Clock, OpenAPI]
    SCH[Scheduling: alert poll job]
  end
  C --> DTO
  C --> S
  E --> EXC
  S --> DTO
  S --> R
  S --> SM
  S --> TASK
  SM --> T
  R --> T
```

| Layer | Responsibility |
|--------|----------------|
| **`api`** | HTTP adapters: controllers (`TaskController`, `TaskItemController`, `AlertController`), **`GlobalExceptionHandler`** maps **`application.exception`** types to HTTP. |
| **`application`** | **`dto`**: Jakarta-validated request/response records used by controllers and services. **`exception`**: use-case failures (not found, invalid transition, duplicate checklist keys). Services orchestrate persistence and **`taskstate`**. **`task`**: composes list **Specifications** and incremental checklist sync (SRP helpers). |
| **`domain`** | JPA entities (`Task`, `TaskItem`), enums (`TaskStatus`, `AlertType`), pure helpers such as **`TaskPendingExecution`** (computed rule, not stored). |
| **`infrastructure`** | Spring Data repositories, **JPA `Specification`** helpers (`TaskSpecifications`), Flyway-backed schema, optional scheduling. |

**Dependency rule:** `api` → `application` → `domain` / `infrastructure`; **`application` does not depend on `api`** (controllers import `application.dto` and services, not the reverse).

The Spring Boot entrypoint remains **`com.taskmanager.TaskManagerApiApplication`** so component scanning covers the whole `com.taskmanager` tree.

---

## State machine

Task workflow uses Spanish enum values persisted as strings:

| Status | Meaning |
|--------|---------|
| `PROGRAMADO` | Scheduled, not started |
| `EN_EJECUCION` | In progress |
| `FINALIZADA` | Successfully completed (terminal) |
| `CANCELADA` | Cancelled (terminal) |

**Allowed transitions** (each implemented as a `TaskTransitionStrategy` bean registered in `TaskTransitionStrategyFactory`):

```
PROGRAMADO → EN_EJECUCION
PROGRAMADO → CANCELADA
EN_EJECUCION → FINALIZADA
EN_EJECUCION → CANCELADA
```

Rules enforced in **`TaskService`** (and mirrored for `PATCH /tasks/{id}/status`):

- No transition **out of** `FINALIZADA` or `CANCELADA`.
- Unknown edges → **`400`** with `InvalidTransitionException`.
- New tasks must start in **`PROGRAMADO`**.

More detail: [`docs/domain-policy.md`](docs/domain-policy.md).

---

## Installation

### Prerequisites

- **JDK 21** (Temurin or equivalent)
- **PostgreSQL 14+** (local) *or* **Docker** + Docker Compose

### Run with Gradle (local PostgreSQL)

Default datasource in `src/main/resources/application.yaml` targets:

`jdbc:postgresql://localhost:5432/taskmanager` with user/password `postgres` / `postgres`.

1. Create database **`taskmanager`** (or override URL via env).
2. From the repository root:

```bash
./gradlew bootRun
```

The API listens on **port 8080** unless overridden (`server.port`).

### Run with Docker Compose

From the repository root:

```bash
docker-compose up --build
```

| Service | Host port | Notes |
|---------|-----------|--------|
| **backend** | **8080** | Image built from [`Dockerfile`](Dockerfile) (multi-stage: JDK 21 build → JRE 21 run `app.jar`). |
| **postgres** | **5432** | Database **`tasks_db`**, user/password **`postgres`** / **`postgres`**. |

Compose sets:

- `SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/tasks_db`
- `SPRING_DATASOURCE_USERNAME=postgres`
- `SPRING_DATASOURCE_PASSWORD=postgres`

Backend waits until Postgres passes **`pg_isready`**. Actuator **liveness** is used for container healthchecks.

---

## API examples

Base URL examples use `http://localhost:8080`. JSON bodies use `Content-Type: application/json`.

### Tasks (`/tasks`)

**Create task**

```bash
curl -sS -X POST http://localhost:8080/tasks \
  -H "Content-Type: application/json" \
  -d '{"title":"Ship release","description":"v1.0","status":"PROGRAMADO","dueDate":null,"executionDate":null}'
```

**Get task**

```bash
curl -sS http://localhost:8080/tasks/1
```

**Update task (header + status)**

```bash
curl -sS -X PUT http://localhost:8080/tasks/1 \
  -H "Content-Type: application/json" \
  -d '{"title":"Ship release","description":null,"status":"EN_EJECUCION","dueDate":null,"executionDate":null}'
```

**Change status only** (must follow the state machine, e.g. `PROGRAMADO` → `EN_EJECUCION`)

```bash
curl -sS -X PATCH http://localhost:8080/tasks/1/status \
  -H "Content-Type: application/json" \
  -d '{"status":"EN_EJECUCION"}'
```

**List with filters & pagination**

```bash
curl -sS "http://localhost:8080/tasks?page=0&size=20&q=release&pending=false"
```

**Search (title OR description + optional status)**

```bash
curl -sS "http://localhost:8080/tasks/search?q=release&status=PROGRAMADO&page=0&size=10"
```

**Pending by execution date** (`PROGRAMADO` and `executionDate <= now`)

```bash
curl -sS "http://localhost:8080/tasks/pending?page=0&size=20"
```

**Create task with items**

```bash
curl -sS -X POST http://localhost:8080/tasks/with-items \
  -H "Content-Type: application/json" \
  -d '{"title":"Onboarding","description":null,"dueDate":null,"executionDate":null,"items":[{"title":"Desk","description":null,"sortOrder":0},{"title":"Badge","description":null,"sortOrder":1}]}'
```

**Update task + items (incremental sync)** — each kept line should include item `id`; lines without `id` insert; omitted ids are removed via **`orphanRemoval`**.

```bash
curl -sS -X PUT http://localhost:8080/tasks/1/with-items \
  -H "Content-Type: application/json" \
  -d '{"title":"Onboarding","description":null,"status":"EN_EJECUCION","dueDate":null,"executionDate":null,"items":[{"id":10,"title":"Desk","description":null,"completed":false,"sortOrder":0}]}'
```

**Delete task**

```bash
curl -sS -X DELETE http://localhost:8080/tasks/1
```

### Task items (`/tasks/{taskId}/items`)

```bash
curl -sS http://localhost:8080/tasks/1/items
curl -sS -X POST http://localhost:8080/tasks/1/items -H "Content-Type: application/json" -d '{"title":"Step 1","description":null}'
curl -sS -X PATCH http://localhost:8080/tasks/1/items/5/toggle
```

### Alerts (still under `/api`)

```bash
curl -sS http://localhost:8080/api/alerts
```

### OpenAPI / Swagger UI

With the app running (default profile):

- **Swagger UI:** `http://localhost:8080/swagger-ui/index.html`
- **OpenAPI JSON:** `http://localhost:8080/v3/api-docs`

---

## How to test

```bash
./gradlew test
```

What runs:

| Kind | Location (examples) |
|------|---------------------|
| **Unit** | `src/test/java/com/taskmanager/application/*Test.java` — Mockito + JUnit 5 for services (CRUD, transitions, toggle, search, pending). |
| **Integration** | `TaskApiIntegrationTest`, `TaskItemApiIntegrationTest`, `TaskUseCasesIntegrationTest` — `@SpringBootTest` + `MockMvc`, profile **`test`** (`src/test/resources/application-test.yaml`, H2 in-memory). |

To run a subset:

```bash
./gradlew test --tests com.taskmanager.application.TaskServiceTest
```

---

## Design decisions

1. **Layered packages** — Keep HTTP, use cases, domain model, and persistence concerns separate; controllers stay thin.
2. **Strategy-based state machine** — One Spring bean per allowed transition; a factory builds a map from `(from, to)` and validates before applying side effects; same rules for full `PUT` updates and `PATCH /tasks/{id}/status`.
3. **Aggregate checklist updates** — `PUT .../with-items` syncs items on the `Task` collection with **`orphanRemoval`** instead of bulk `DELETE` + reinsert, preserving ids where the client sends them.
4. **`dueDate` vs `executionDate`** — `dueDate` supports alert semantics (overdue / due soon); **`executionDate`** drives the **pending execution** query (`PROGRAMADO` + date on/before “now”).
5. **`pendingExecution` on responses** — Not a column: computed at read time from `TaskStatus`, `executionDate`, and **`Clock`**, so list/search payloads stay self-describing.
6. **`ddl-auto: validate`** — Schema truth comes from **Flyway**; Hibernate validates at startup.
7. **Docker vs local DB names** — Default `application.yaml` uses database **`taskmanager`** for local dev; Compose uses **`tasks_db`** via environment overrides (no code fork).

---

## AI usage (`.plan`)

Parts of this codebase were developed or refactored with **AI coding assistants** (e.g. Cursor). To keep intent and review notes discoverable:

- See **[`.plan/README.md`](.plan/README.md)** for how we suggest storing plans, session summaries, and disclosure snippets.
- Treat AI-generated changes like any other contribution: **run tests**, **review migrations**, and **avoid committing secrets**.

If your team uses Cursor **Plan** files elsewhere (e.g. under `.cursor/plans`), you can link or copy summaries into `.plan/` for a single place in-repo.

---

## License

This project is distributed as **0.0.1-SNAPSHOT** (`build.gradle`). Add a `LICENSE` file and update this section when you formalize distribution terms.
