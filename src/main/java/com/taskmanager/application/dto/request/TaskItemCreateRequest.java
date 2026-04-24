package com.taskmanager.application.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TaskItemCreateRequest(@NotBlank @Size(max = 255) String title, String description) {}
