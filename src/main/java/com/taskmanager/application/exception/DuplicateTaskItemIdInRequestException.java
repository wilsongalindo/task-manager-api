package com.taskmanager.application.exception;

public class DuplicateTaskItemIdInRequestException extends RuntimeException {

	public DuplicateTaskItemIdInRequestException(Long itemId) {
		super("Duplicate task item id in request: " + itemId);
	}
}
