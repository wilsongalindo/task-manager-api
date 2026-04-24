package com.taskmanager.application.dto.request;

import com.taskmanager.domain.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;

public record TaskUpdateRequest(
		@NotBlank @Size(max = 255) String title,
		String description,
		@NotNull TaskStatus status,
		OffsetDateTime dueDate,
		OffsetDateTime executionDate) {

	public TaskUpdateRequest(String title, String description, TaskStatus status, OffsetDateTime dueDate) {
		this(title, description, status, dueDate, null);
	}
}
