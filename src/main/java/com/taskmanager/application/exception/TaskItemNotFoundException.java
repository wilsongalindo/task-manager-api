package com.taskmanager.application.exception;

public class TaskItemNotFoundException extends RuntimeException {

	public TaskItemNotFoundException(Long taskId, Long itemId) {
		super("Task item not found: taskId=" + taskId + ", itemId=" + itemId);
	}
}
