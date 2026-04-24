# Task and checklist domain policy

This API models a **Task** (aggregate root) with optional **TaskItem** checklist lines. **TaskStatus** describes the lifecycle of the task as a whole.

## Task statuses (Spanish)

| Status | Meaning |
|--------|---------|
| `PROGRAMADO` | Planned / not started. |
| `EN_EJECUCION` | In progress. |
| `FINALIZADA` | Successfully completed (terminal). |
| `CANCELADA` | Abandoned or voided (terminal). |

**New tasks** are always created in `PROGRAMADO`. Requests that try to create a task in any other status are rejected.

### Allowed status transitions

Transitions are enforced in the application layer via [`TaskTransitionStrategyFactory`](c:\projects\task-manager-api\src\main\java\com\taskmanager\taskstate\TaskTransitionStrategyFactory.java) and small **Strategy** implementations per allowed edge.

**Strategy:** each allowed transition has its own class implementing [`TaskTransitionStrategy`](c:\projects\task-manager-api\src\main\java\com\taskmanager\taskstate\TaskTransitionStrategy.java) so side effects (audit, notifications) can grow per edge without a large `switch` in the service.

**Factory:** the factory holds a single `(from, to) → strategy` registry, resolves the strategy for a requested change, and throws a consistent error when the pair is not allowed—so `TaskService` stays thin and the transition matrix stays visible in one place.

| From | To |
|------|-----|
| `PROGRAMADO` | `EN_EJECUCION`, `CANCELADA` |
| `EN_EJECUCION` | `FINALIZADA`, `CANCELADA` |

Any other change of `status` (including from a terminal state, or skipping states such as `PROGRAMADO` → `FINALIZADA`) returns **400** with an error message. Updating title, description, or `dueDate` without changing `status` is always allowed, including on terminal tasks.

Status unchanged on update does not run a transition strategy (idempotent PUT for the same `status`).

## Policy A (loose) — checklist vs status

We use **Policy A**: `Task.status` and `TaskItem.completed` are **independent**.

- `FINALIZADA` does **not** require all checklist items to be completed.
- Toggling items does **not** automatically change `Task.status`.

## Policy B (strict checklist gate) — not implemented

An alternative (not enabled) would be to allow `FINALIZADA` only when every `TaskItem` is `completed` (or when the task has zero items). If product requirements need Policy B, enforce it in `TaskService` (or a dedicated policy component) and document it here.

## Checklist items

Items belong to exactly one task (`task_id` foreign key). Deleting a task deletes all items (`ON DELETE CASCADE`). `sort_order` is unique per task; new items are appended with the next available order unless changed via update.

## Use-case oriented HTTP behavior

**Composite update (task + items, one transaction):** `PUT /tasks/{id}/with-items` accepts task fields plus a full `items` list. Existing checklist rows for that task are removed and replaced by the payload (empty list clears all items). The same status transition rules as `PUT /tasks/{id}` apply. Duplicate `sort_order` values in the payload return **400**.

Interactive API docs (OpenAPI 3 / Swagger UI) are available when the app runs with the default profile: `/swagger-ui/index.html` (and `/v3/api-docs`). Query parameters for list/search are described there on **GET /tasks**.

To run the API and PostgreSQL locally in containers, use `docker-compose up --build` from the repository root ([`docker-compose.yml`](c:\projects\task-manager-api\docker-compose.yml)): **backend** on host **8080**, **postgres** on **5432**, database **tasks_db**, user/password **postgres** / **postgres**. Datasource env vars match `SPRING_DATASOURCE_*` in that file.

**List / search / pending:** `GET /tasks` supports optional query parameters: `q` (case-insensitive substring on **title OR description**, one conjunct), `titleContains` and `descriptionContains` (separate case-insensitive substring filters on a single column each), `status` (exact enum filter), and `pending=true` (restricts to `PROGRAMADO` and `EN_EJECUCION`). Every non-empty facet is **AND**-ed together; inside `q` only, title and description are combined with **OR**. Pagination uses `page` and `size`. Indexes on `tasks(status)` and `tasks(due_date)` support filtering and alert queries (substring search on text remains full scan unless you add e.g. `pg_trgm` later).

**Alerts (read-only):** `GET /api/alerts` returns computed rows for tasks that are **overdue** (`dueDate` in the past, status not terminal) or **due soon** (`dueDate` within the next `app.alerts.due-soon-days`, status still active). A scheduled job (`@Profile("!test")`) polls on `app.alerts.poll-ms` for operational hooks (logging); clients rely on the HTTP endpoint.
