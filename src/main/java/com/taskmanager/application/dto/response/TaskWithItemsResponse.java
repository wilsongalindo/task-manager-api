package com.taskmanager.application.dto.response;

import java.util.List;

public record TaskWithItemsResponse(TaskResponse task, List<TaskItemResponse> items) {}
