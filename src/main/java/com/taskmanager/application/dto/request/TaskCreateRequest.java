package com.taskmanager.application.dto.request;

import com.taskmanager.domain.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;

public record TaskCreateRequest(
		@NotBlank @Size(max = 255) String title,
		String description,
		TaskStatus status,
		OffsetDateTime dueDate,
		OffsetDateTime executionDate) {

	public TaskCreateRequest(String title, String description, TaskStatus status, OffsetDateTime dueDate) {
		this(title, description, status, dueDate, null);
	}

	public TaskCreateRequest {
		if (status == null) {
			status = TaskStatus.PROGRAMADO;
		}
	}
}
