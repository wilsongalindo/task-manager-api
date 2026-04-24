package com.taskmanager.application.dto.request;

import com.taskmanager.domain.TaskStatus;
import jakarta.validation.constraints.NotNull;

public record TaskStatusChangeRequest(@NotNull TaskStatus status) {}
