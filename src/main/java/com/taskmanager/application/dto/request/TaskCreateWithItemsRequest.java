package com.taskmanager.application.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.List;

public record TaskCreateWithItemsRequest(
		@NotBlank @Size(max = 255) String title,
		String description,
		OffsetDateTime dueDate,
		OffsetDateTime executionDate,
		@NotNull @Valid List<TaskCreateItemRequest> items) {

	public TaskCreateWithItemsRequest(
			String title, String description, OffsetDateTime dueDate, List<TaskCreateItemRequest> items) {
		this(title, description, dueDate, null, items);
	}

	public TaskCreateWithItemsRequest {
		if (items == null) {
			items = List.of();
		}
	}
}
