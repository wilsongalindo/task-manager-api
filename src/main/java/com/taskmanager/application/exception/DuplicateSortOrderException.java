package com.taskmanager.application.exception;

public class DuplicateSortOrderException extends RuntimeException {

	public DuplicateSortOrderException() {
		super("Sort order already in use for this task");
	}
}
