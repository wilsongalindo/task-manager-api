package com.taskmanager.api.exception;

import java.util.List;

public record ApiError(String message, List<FieldError> fieldErrors) {

	public static ApiError ofMessage(String message) {
		return new ApiError(message, List.of());
	}

	public record FieldError(String field, String message) {
	}
}
