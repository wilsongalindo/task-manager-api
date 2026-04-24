package com.taskmanager.application.task;

import com.taskmanager.application.dto.request.TaskItemUpsertRequest;
import com.taskmanager.application.exception.TaskItemNotFoundException;
import com.taskmanager.domain.Task;
import com.taskmanager.domain.TaskItem;
import com.taskmanager.infrastructure.persistence.TaskRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Applies incremental checklist updates on the task aggregate: removes omitted rows, stabilizes
 * sort orders for the unique constraint, then updates existing lines and appends new ones.
 */
@Component
@RequiredArgsConstructor
public class TaskChecklistSynchronizer {

	private final TaskRepository taskRepository;

	public void synchronize(Task task, long taskId, List<TaskItemUpsertRequest> requests) {
		ChecklistPayloadRules.assertUniqueSortOrdersAndItemIds(requests);
		Set<Long> idsInPayload = nonNullIds(requests);
		task.getItems().removeIf(item -> item.getId() != null && !idsInPayload.contains(item.getId()));
		assignTemporarySortOrders(task);
		taskRepository.flush();
		applyUpdates(task, taskId, requests);
		applyCreates(task, requests);
	}

	private static Set<Long> nonNullIds(List<TaskItemUpsertRequest> requests) {
		HashSet<Long> ids = new HashSet<>();
		for (TaskItemUpsertRequest r : requests) {
			if (r.id() != null) {
				ids.add(r.id());
			}
		}
		return ids;
	}

	private static void assignTemporarySortOrders(Task task) {
		int tempOrder = -1;
		for (TaskItem item : new ArrayList<>(task.getItems())) {
			item.setSortOrder(tempOrder--);
		}
	}

	private static void applyUpdates(Task task, long taskId, List<TaskItemUpsertRequest> requests) {
		for (TaskItemUpsertRequest req : requests) {
			if (req.id() == null) {
				continue;
			}
			TaskItem item = findManagedItem(task, req.id());
			if (item == null) {
				throw new TaskItemNotFoundException(taskId, req.id());
			}
			item.setTitle(req.title());
			item.setDescription(req.description());
			item.setCompleted(req.completed());
			item.setSortOrder(req.sortOrder());
		}
	}

	private static void applyCreates(Task task, List<TaskItemUpsertRequest> requests) {
		for (TaskItemUpsertRequest req : requests) {
			if (req.id() != null) {
				continue;
			}
			TaskItem item = TaskItem.builder()
					.task(task)
					.title(req.title())
					.description(req.description())
					.completed(req.completed())
					.sortOrder(req.sortOrder())
					.build();
			task.getItems().add(item);
		}
	}

	private static TaskItem findManagedItem(Task task, Long itemId) {
		return task.getItems().stream()
				.filter(i -> itemId.equals(i.getId()))
				.findFirst()
				.orElse(null);
	}
}
