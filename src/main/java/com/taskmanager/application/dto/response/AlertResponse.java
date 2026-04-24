package com.taskmanager.application.dto.response;

import com.taskmanager.domain.AlertType;
import java.time.OffsetDateTime;

public record AlertResponse(
		AlertType type,
		Long taskId,
		String title,
		OffsetDateTime dueDate,
		boolean pendingExecution,
		String detail) {}
