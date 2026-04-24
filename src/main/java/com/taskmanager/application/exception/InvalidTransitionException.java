package com.taskmanager.application.exception;

import com.taskmanager.domain.TaskStatus;

public class InvalidTransitionException extends RuntimeException {

	public InvalidTransitionException(TaskStatus from, TaskStatus to) {
		super("Invalid status transition: " + from + " -> " + to);
	}

	public InvalidTransitionException(String message) {
		super(message);
	}
}
