package com.taskmanager.application.dto.response;

import com.taskmanager.domain.Task;
import com.taskmanager.domain.TaskPendingExecution;
import com.taskmanager.domain.TaskStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;

public record TaskResponse(
		Long id,
		String title,
		String description,
		TaskStatus status,
		OffsetDateTime dueDate,
		OffsetDateTime executionDate,
		boolean pendingExecution,
		Instant createdAt,
		Instant updatedAt) {

	public static TaskResponse from(Task task, Clock clock) {
		OffsetDateTime now = OffsetDateTime.now(clock);
		boolean pendingExecution = TaskPendingExecution.evaluate(task, now);
		return new TaskResponse(
				task.getId(),
				task.getTitle(),
				task.getDescription(),
				task.getStatus(),
				task.getDueDate(),
				task.getExecutionDate(),
				pendingExecution,
				task.getCreatedAt(),
				task.getUpdatedAt());
	}
}
