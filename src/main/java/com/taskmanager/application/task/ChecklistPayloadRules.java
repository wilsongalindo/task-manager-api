package com.taskmanager.application.task;

import com.taskmanager.application.dto.request.TaskCreateItemRequest;
import com.taskmanager.application.dto.request.TaskItemUpsertRequest;
import com.taskmanager.application.exception.DuplicateSortOrderException;
import com.taskmanager.application.exception.DuplicateTaskItemIdInRequestException;
import java.util.HashSet;
import java.util.List;

/** Validates checklist-related request invariants before persistence. */
public final class ChecklistPayloadRules {

	private ChecklistPayloadRules() {}

	public static void assertUniqueSortOrdersOnCreate(List<TaskCreateItemRequest> items) {
		HashSet<Integer> seenOrders = new HashSet<>();
		for (TaskCreateItemRequest it : items) {
			if (!seenOrders.add(it.sortOrder())) {
				throw new DuplicateSortOrderException();
			}
		}
	}

	public static void assertUniqueSortOrdersAndItemIds(List<TaskItemUpsertRequest> items) {
		HashSet<Integer> seenOrders = new HashSet<>();
		HashSet<Long> seenItemIds = new HashSet<>();
		for (TaskItemUpsertRequest it : items) {
			if (!seenOrders.add(it.sortOrder())) {
				throw new DuplicateSortOrderException();
			}
			Long id = it.id();
			if (id != null && !seenItemIds.add(id)) {
				throw new DuplicateTaskItemIdInRequestException(id);
			}
		}
	}
}
