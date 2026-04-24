package com.taskmanager.application.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TaskItemUpdateRequest(
		@NotBlank @Size(max = 255) String title,
		String description,
		@NotNull Boolean completed,
		@NotNull Integer sortOrder) {}
