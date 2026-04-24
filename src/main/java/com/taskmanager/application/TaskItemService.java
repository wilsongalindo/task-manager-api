package com.taskmanager.application;

import com.taskmanager.application.dto.request.TaskItemCreateRequest;
import com.taskmanager.application.dto.request.TaskItemUpdateRequest;
import com.taskmanager.application.dto.response.TaskItemResponse;
import com.taskmanager.application.exception.DuplicateSortOrderException;
import com.taskmanager.application.exception.TaskItemNotFoundException;
import com.taskmanager.application.exception.TaskNotFoundException;
import com.taskmanager.domain.Task;
import com.taskmanager.domain.TaskItem;
import com.taskmanager.infrastructure.persistence.TaskItemRepository;
import com.taskmanager.infrastructure.persistence.TaskRepository;
import java.time.Clock;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TaskItemService {

	private final TaskRepository taskRepository;
	private final TaskItemRepository taskItemRepository;
	private final Clock clock;

	@Transactional(readOnly = true)
	public List<TaskItemResponse> listByTask(Long taskId) {
		assertTaskExists(taskId);
		return taskItemRepository.findByTaskIdOrderBySortOrderAsc(taskId).stream()
				.map(this::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public TaskItemResponse get(Long taskId, Long itemId) {
		return toResponse(requireItem(taskId, itemId));
	}

	@Transactional
	public TaskItemResponse create(Long taskId, TaskItemCreateRequest request) {
		Task task = taskRepository.findById(taskId).orElseThrow(() -> new TaskNotFoundException(taskId));
		int sortOrder = taskItemRepository.nextSortOrder(taskId);
		TaskItem item = TaskItem.builder()
				.task(task)
				.title(request.title())
				.description(request.description())
				.completed(false)
				.sortOrder(sortOrder)
				.build();
		return toResponse(taskItemRepository.save(item));
	}

	@Transactional
	public TaskItemResponse update(Long taskId, Long itemId, TaskItemUpdateRequest request) {
		TaskItem item = requireItem(taskId, itemId);
		int newOrder = request.sortOrder();
		if (newOrder != item.getSortOrder()
				&& taskItemRepository.existsByTaskIdAndSortOrderAndIdNot(taskId, newOrder, itemId)) {
			throw new DuplicateSortOrderException();
		}
		item.setTitle(request.title());
		item.setDescription(request.description());
		item.setCompleted(request.completed());
		item.setSortOrder(newOrder);
		return toResponse(item);
	}

	@Transactional
	public TaskItemResponse toggleItem(Long taskId, Long itemId) {
		TaskItem item = requireItem(taskId, itemId);
		item.setCompleted(!item.isCompleted());
		return toResponse(item);
	}

	@Transactional
	public void delete(Long taskId, Long itemId) {
		TaskItem item = requireItem(taskId, itemId);
		taskItemRepository.delete(item);
	}

	private TaskItem requireItem(Long taskId, Long itemId) {
		assertTaskExists(taskId);
		return taskItemRepository
				.findByIdAndTaskId(itemId, taskId)
				.orElseThrow(() -> new TaskItemNotFoundException(taskId, itemId));
	}

	private void assertTaskExists(Long taskId) {
		if (!taskRepository.existsById(taskId)) {
			throw new TaskNotFoundException(taskId);
		}
	}

	private TaskItemResponse toResponse(TaskItem item) {
		return TaskItemResponse.from(item, clock);
	}
}
