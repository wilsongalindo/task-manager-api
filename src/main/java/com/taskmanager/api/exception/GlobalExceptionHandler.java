package com.taskmanager.api.exception;

import com.taskmanager.application.exception.DuplicateSortOrderException;
import com.taskmanager.application.exception.DuplicateTaskItemIdInRequestException;
import com.taskmanager.application.exception.InvalidTransitionException;
import com.taskmanager.application.exception.TaskItemNotFoundException;
import com.taskmanager.application.exception.TaskNotFoundException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(TaskNotFoundException.class)
	public ResponseEntity<ApiError> handleNotFound(TaskNotFoundException ex) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiError.ofMessage(ex.getMessage()));
	}

	@ExceptionHandler(TaskItemNotFoundException.class)
	public ResponseEntity<ApiError> handleItemNotFound(TaskItemNotFoundException ex) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiError.ofMessage(ex.getMessage()));
	}

	@ExceptionHandler(DuplicateSortOrderException.class)
	public ResponseEntity<ApiError> handleDuplicateSortOrder(DuplicateSortOrderException ex) {
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiError.ofMessage(ex.getMessage()));
	}

	@ExceptionHandler(DuplicateTaskItemIdInRequestException.class)
	public ResponseEntity<ApiError> handleDuplicateItemIdInRequest(DuplicateTaskItemIdInRequestException ex) {
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiError.ofMessage(ex.getMessage()));
	}

	@ExceptionHandler(InvalidTransitionException.class)
	public ResponseEntity<ApiError> handleInvalidTransition(InvalidTransitionException ex) {
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiError.ofMessage(ex.getMessage()));
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex) {
		List<ApiError.FieldError> errors = ex.getBindingResult().getFieldErrors().stream()
				.map(err -> new ApiError.FieldError(err.getField(), err.getDefaultMessage()))
				.toList();
		return ResponseEntity.status(HttpStatus.BAD_REQUEST)
				.body(new ApiError("Validation failed", errors));
	}
}
