package com.taskmanager.application.taskstate;

import com.taskmanager.domain.Task;
import com.taskmanager.domain.TaskStatus;

/**
 * Strategy for a single allowed {@code from -> to} task status transition. Each concrete type
 * represents one edge in the state machine; the {@link TaskTransitionStrategyFactory} validates
 * requests and delegates to the matching strategy.
 */
public interface TaskTransitionStrategy {

	TaskStatus from();

	TaskStatus to();

	/**
	 * Runs side effects when the transition is committed (e.g. audit, domain events). The
	 * aggregate's status is updated by the caller after strategies run.
	 */
	void apply(Task task);

	default boolean supports(TaskStatus from, TaskStatus to) {
		return from() == from && to() == to;
	}
}
