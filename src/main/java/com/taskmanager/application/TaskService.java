package com.taskmanager.application;

import com.taskmanager.application.dto.request.TaskCreateItemRequest;
import com.taskmanager.application.dto.request.TaskCreateRequest;
import com.taskmanager.application.dto.request.TaskCreateWithItemsRequest;
import com.taskmanager.application.dto.request.TaskItemUpsertRequest;
import com.taskmanager.application.dto.request.TaskStatusChangeRequest;
import com.taskmanager.application.dto.request.TaskUpdateRequest;
import com.taskmanager.application.dto.request.TaskWithItemsUpdateRequest;
import com.taskmanager.application.dto.response.TaskItemResponse;
import com.taskmanager.application.dto.response.TaskResponse;
import com.taskmanager.application.dto.response.TaskWithItemsResponse;
import com.taskmanager.application.exception.InvalidTransitionException;
import com.taskmanager.application.exception.TaskNotFoundException;
import com.taskmanager.application.task.ChecklistPayloadRules;
import com.taskmanager.application.task.TaskChecklistSynchronizer;
import com.taskmanager.application.task.TaskListingSpecificationComposer;
import com.taskmanager.application.taskstate.TaskTransitionStrategyFactory;
import com.taskmanager.domain.Task;
import com.taskmanager.domain.TaskItem;
import com.taskmanager.domain.TaskStatus;
import com.taskmanager.infrastructure.persistence.TaskRepository;
import com.taskmanager.infrastructure.persistence.TaskSpecifications;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TaskService {

	private final TaskRepository taskRepository;
	private final TaskTransitionStrategyFactory taskTransitionStrategyFactory;
	private final TaskChecklistSynchronizer taskChecklistSynchronizer;
	private final Clock clock;

	@Transactional(readOnly = true)
	public Page<TaskResponse> listTasks(
			String q,
			String titleContains,
			String descriptionContains,
			TaskStatus status,
			boolean pending,
			Pageable pageable) {
		Optional<Specification<Task>> spec =
				TaskListingSpecificationComposer.compose(q, titleContains, descriptionContains, status, pending);
		Page<Task> page =
				spec.isEmpty() ? taskRepository.findAll(pageable) : taskRepository.findAll(spec.get(), pageable);
		return page.map(t -> TaskResponse.from(t, clock));
	}

	@Transactional(readOnly = true)
	public Page<TaskResponse> findPendingTasks(Pageable pageable) {
		OffsetDateTime now = OffsetDateTime.now(clock);
		Specification<Task> spec = TaskSpecifications.programadoWithExecutionOnOrBefore(now);
		return taskRepository.findAll(spec, pageable).map(t -> TaskResponse.from(t, clock));
	}

	@Transactional(readOnly = true)
	public Page<TaskResponse> searchTasks(String q, TaskStatus status, Pageable pageable) {
		Specification<Task> spec = TaskSpecifications.forSearch(q, status);
		return taskRepository.findAll(spec, pageable).map(t -> TaskResponse.from(t, clock));
	}

	@Transactional(readOnly = true)
	public TaskResponse findById(Long id) {
		return taskRepository
				.findById(id)
				.map(t -> TaskResponse.from(t, clock))
				.orElseThrow(() -> new TaskNotFoundException(id));
	}

	@Transactional
	public TaskResponse create(TaskCreateRequest request) {
		if (request.status() != TaskStatus.PROGRAMADO) {
			throw new InvalidTransitionException("New tasks must start in PROGRAMADO state");
		}
		Task task = Task.builder()
				.title(request.title())
				.description(request.description())
				.status(TaskStatus.PROGRAMADO)
				.dueDate(request.dueDate())
				.executionDate(request.executionDate())
				.build();
		Task saved = taskRepository.save(task);
		return TaskResponse.from(saved, clock);
	}

	@Transactional
	public TaskWithItemsResponse createWithItems(TaskCreateWithItemsRequest request) {
		ChecklistPayloadRules.assertUniqueSortOrdersOnCreate(request.items());
		Task task = Task.builder()
				.title(request.title())
				.description(request.description())
				.status(TaskStatus.PROGRAMADO)
				.dueDate(request.dueDate())
				.executionDate(request.executionDate())
				.build();
		for (TaskCreateItemRequest it : request.items()) {
			TaskItem item = TaskItem.builder()
					.task(task)
					.title(it.title())
					.description(it.description())
					.completed(false)
					.sortOrder(it.sortOrder())
					.build();
			task.getItems().add(item);
		}
		Task saved = taskRepository.save(task);
		return toWithItemsResponse(saved);
	}

	@Transactional
	public TaskResponse update(Long id, TaskUpdateRequest request) {
		Task task = requireTaskById(id);
		applyTaskHeaderAndStatus(
				task,
				request.title(),
				request.description(),
				request.status(),
				request.dueDate(),
				request.executionDate());
		return TaskResponse.from(task, clock);
	}

	@Transactional
	public TaskResponse changeStatus(Long id, TaskStatusChangeRequest request) {
		Task task = requireTaskById(id);
		applyStatusTransition(task, request.status());
		return TaskResponse.from(task, clock);
	}

	@Transactional
	public TaskWithItemsResponse updateWithItems(Long taskId, TaskWithItemsUpdateRequest request) {
		Task task = requireTaskById(taskId);
		applyTaskHeaderAndStatus(
				task,
				request.title(),
				request.description(),
				request.status(),
				request.dueDate(),
				request.executionDate());
		taskChecklistSynchronizer.synchronize(task, taskId, request.items());
		taskRepository.save(task);
		return toWithItemsResponse(task);
	}

	private TaskWithItemsResponse toWithItemsResponse(Task task) {
		var itemViews = task.getItems().stream()
				.sorted(Comparator.comparingInt(TaskItem::getSortOrder))
				.map(i -> TaskItemResponse.from(i, clock))
				.toList();
		return new TaskWithItemsResponse(TaskResponse.from(task, clock), itemViews);
	}

	private Task requireTaskById(Long id) {
		return taskRepository.findById(id).orElseThrow(() -> new TaskNotFoundException(id));
	}

	private void applyStatusTransition(Task task, TaskStatus next) {
		TaskStatus current = task.getStatus();
		if (!next.equals(current)) {
			if (current == TaskStatus.FINALIZADA || current == TaskStatus.CANCELADA) {
				throw new InvalidTransitionException("Cannot change status from a terminal state");
			}
			taskTransitionStrategyFactory.applyTransition(task, next);
		}
		task.setStatus(next);
	}

	private void applyTaskHeaderAndStatus(
			Task task,
			String title,
			String description,
			TaskStatus next,
			OffsetDateTime dueDate,
			OffsetDateTime executionDate) {
		applyStatusTransition(task, next);
		task.setTitle(title);
		task.setDescription(description);
		task.setDueDate(dueDate);
		task.setExecutionDate(executionDate);
	}

	@Transactional
	public void delete(Long id) {
		if (!taskRepository.existsById(id)) {
			throw new TaskNotFoundException(id);
		}
		taskRepository.deleteById(id);
	}
}
