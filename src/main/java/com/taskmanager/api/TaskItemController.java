package com.taskmanager.api;

import com.taskmanager.application.dto.request.TaskItemCreateRequest;
import com.taskmanager.application.dto.request.TaskItemUpdateRequest;
import com.taskmanager.application.dto.response.TaskItemResponse;
import com.taskmanager.application.TaskItemService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/tasks/{taskId}/items")
@RequiredArgsConstructor
public class TaskItemController {

	private final TaskItemService taskItemService;

	@GetMapping
	public List<TaskItemResponse> list(@PathVariable Long taskId) {
		return taskItemService.listByTask(taskId);
	}

	@GetMapping("/{itemId}")
	public TaskItemResponse get(@PathVariable Long taskId, @PathVariable Long itemId) {
		return taskItemService.get(taskId, itemId);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public TaskItemResponse create(@PathVariable Long taskId, @Valid @RequestBody TaskItemCreateRequest request) {
		return taskItemService.create(taskId, request);
	}

	@PutMapping("/{itemId}")
	public TaskItemResponse update(
			@PathVariable Long taskId,
			@PathVariable Long itemId,
			@Valid @RequestBody TaskItemUpdateRequest request) {
		return taskItemService.update(taskId, itemId, request);
	}

	@PatchMapping("/{itemId}/toggle")
	public TaskItemResponse toggleItem(@PathVariable Long taskId, @PathVariable Long itemId) {
		return taskItemService.toggleItem(taskId, itemId);
	}

	@DeleteMapping("/{itemId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable Long taskId, @PathVariable Long itemId) {
		taskItemService.delete(taskId, itemId);
	}
}
