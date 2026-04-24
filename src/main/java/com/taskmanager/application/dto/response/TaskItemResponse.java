package com.taskmanager.application.dto.response;

import com.taskmanager.domain.TaskItem;
import com.taskmanager.domain.TaskPendingExecution;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;

public record TaskItemResponse(
		Long id,
		Long taskId,
		boolean pendingExecution,
		String title,
		String description,
		boolean completed,
		int sortOrder,
		Instant createdAt) {

	public static TaskItemResponse from(TaskItem item, Clock clock) {
		OffsetDateTime now = OffsetDateTime.now(clock);
		boolean pendingExecution = TaskPendingExecution.evaluate(item.getTask(), now);
		return new TaskItemResponse(
				item.getId(),
				item.getTask().getId(),
				pendingExecution,
				item.getTitle(),
				item.getDescription(),
				item.isCompleted(),
				item.getSortOrder(),
				item.getCreatedAt());
	}
}
