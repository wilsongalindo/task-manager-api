package com.taskmanager.application.exception;

public class TaskNotFoundException extends RuntimeException {

	public TaskNotFoundException(Long id) {
		super("Task not found: " + id);
	}
}
