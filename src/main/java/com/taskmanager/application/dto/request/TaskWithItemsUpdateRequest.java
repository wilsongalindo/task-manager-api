package com.taskmanager.application.dto.request;

import com.taskmanager.domain.TaskStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.List;

public record TaskWithItemsUpdateRequest(
		@NotBlank @Size(max = 255) String title,
		String description,
		@NotNull TaskStatus status,
		OffsetDateTime dueDate,
		OffsetDateTime executionDate,
		/**
		 * Desired checklist after the update. Lines with {@link TaskItemUpsertRequest#id} update
		 * that row; lines with {@code id == null} insert a new row; existing rows not listed are
		 * removed via the task aggregate's collection ({@code orphanRemoval}).
		 */
		@NotNull @Valid List<TaskItemUpsertRequest> items) {

	public TaskWithItemsUpdateRequest(
			String title,
			String description,
			TaskStatus status,
			OffsetDateTime dueDate,
			List<TaskItemUpsertRequest> items) {
		this(title, description, status, dueDate, null, items);
	}
}
