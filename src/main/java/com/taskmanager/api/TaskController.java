package com.taskmanager.api;

import com.taskmanager.domain.TaskStatus;
import com.taskmanager.application.dto.request.TaskCreateRequest;
import com.taskmanager.application.dto.request.TaskCreateWithItemsRequest;
import com.taskmanager.application.dto.request.TaskStatusChangeRequest;
import com.taskmanager.application.dto.request.TaskUpdateRequest;
import com.taskmanager.application.dto.request.TaskWithItemsUpdateRequest;
import com.taskmanager.application.dto.response.TaskResponse;
import com.taskmanager.application.dto.response.TaskWithItemsResponse;
import com.taskmanager.application.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/tasks")
@RequiredArgsConstructor
@Tag(name = "Tasks", description = "REST API under **/tasks** (CRUD, search, pending, status)")
public class TaskController {

	private final TaskService taskService;

	@GetMapping
	@Operation(
			summary = "List, search, and filter tasks",
			description =
					"""
					Paginated tasks. Optional filters are combined with **AND**. \
					`q` matches **title OR description** (case-insensitive substring). \
					`titleContains` and `descriptionContains` match a single column each; when both are set, a task must satisfy both. \
					`pending=true` restricts to non-terminal workflow states (PROGRAMADO, EN_EJECUCION). \
					`status` is an exact enum filter.""")
	public Page<TaskResponse> list(
			@Parameter(description = "Page index (0-based)") @RequestParam(defaultValue = "0") int page,
			@Parameter(description = "Page size") @RequestParam(defaultValue = "20") int size,
			@Parameter(description = "Unified search: substring in title OR description (case-insensitive)")
					@RequestParam(required = false)
					String q,
			@Parameter(description = "Substring match on title only (case-insensitive)")
					@RequestParam(required = false)
					String titleContains,
			@Parameter(description = "Substring match on description only (case-insensitive)")
					@RequestParam(required = false)
					String descriptionContains,
			@Parameter(description = "Exact task status") @RequestParam(required = false) TaskStatus status,
			@Parameter(description = "If true, only PROGRAMADO or EN_EJECUCION tasks")
					@RequestParam(defaultValue = "false")
					boolean pending) {
		return taskService.listTasks(
				q, titleContains, descriptionContains, status, pending, PageRequest.of(page, size));
	}

	@GetMapping("/search")
	@Operation(
			summary = "Search tasks (title or description)",
			description =
					"""
					Paginated search using a JPA **Specification**. Optional **`q`** matches a \
					case-insensitive substring in **title OR description**; optional **`status`** filters \
					by exact enum. When both are omitted, returns all tasks (paginated).""")
	public Page<TaskResponse> searchTasks(
			@Parameter(description = "Substring in title or description (case-insensitive)") @RequestParam(required = false)
					String q,
			@Parameter(description = "Exact task status filter") @RequestParam(required = false) TaskStatus status,
			@Parameter(description = "Page index (0-based)") @RequestParam(defaultValue = "0") int page,
			@Parameter(description = "Page size") @RequestParam(defaultValue = "20") int size) {
		return taskService.searchTasks(q, status, PageRequest.of(page, size));
	}

	@GetMapping("/pending")
	@Operation(
			summary = "Pending tasks by execution date",
			description =
					"""
					Paginated tasks in **PROGRAMADO** with **executionDate <= now** (server clock, UTC). \
					Uses a JPA **Specification** backed by the database (indexed on status and execution date). \
					Rows with a null **executionDate** are excluded.""")
	public Page<TaskResponse> listPending(
			@Parameter(description = "Page index (0-based)") @RequestParam(defaultValue = "0") int page,
			@Parameter(description = "Page size") @RequestParam(defaultValue = "20") int size) {
		return taskService.findPendingTasks(PageRequest.of(page, size));
	}

	@GetMapping("/{id}")
	public TaskResponse get(@PathVariable Long id) {
		return taskService.findById(id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public TaskResponse create(@Valid @RequestBody TaskCreateRequest request) {
		return taskService.create(request);
	}

	@PostMapping("/with-items")
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(
			summary = "Create task with checklist items",
			description =
					"""
					Creates a task in **PROGRAMADO** with nested items in one transaction. \
					Each item is stored with **completed=false** regardless of payload. \
					Items are persisted via cascade from the task aggregate.""")
	public TaskWithItemsResponse createWithItems(@Valid @RequestBody TaskCreateWithItemsRequest request) {
		return taskService.createWithItems(request);
	}

	@PutMapping("/{id}")
	public TaskResponse update(@PathVariable Long id, @Valid @RequestBody TaskUpdateRequest request) {
		return taskService.update(id, request);
	}

	@PatchMapping("/{id}/status")
	@Operation(
			summary = "Change task status",
			description =
					"""
					Updates **status** only. Allowed moves follow the task workflow state machine; \
					invalid edges and transitions from **FINALIZADA** / **CANCELADA** return **400**.""")
	public TaskResponse changeStatus(
			@PathVariable Long id, @Valid @RequestBody TaskStatusChangeRequest request) {
		return taskService.changeStatus(id, request);
	}

	@PutMapping("/{id}/with-items")
	@Operation(
			summary = "Update task and checklist (incremental items)",
			description =
					"""
					Updates header fields and status, then syncs checklist items on the aggregate: \
					rows with **id** are updated in place; rows **without id** are created; existing rows \
					whose id is omitted from the payload are removed (**orphanRemoval** on the task collection). \
					This avoids deleting and re-inserting the full item list.""")
	public TaskWithItemsResponse updateTask(
			@PathVariable Long id, @Valid @RequestBody TaskWithItemsUpdateRequest request) {
		return taskService.updateWithItems(id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable Long id) {
		taskService.delete(id);
	}
}
