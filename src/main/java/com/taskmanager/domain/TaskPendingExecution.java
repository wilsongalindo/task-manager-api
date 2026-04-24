package com.taskmanager.domain;

import java.time.OffsetDateTime;

/**
 * Dynamic rule aligned with {@code GET /tasks/pending}: {@link TaskStatus#PROGRAMADO} and
 * {@code executionDate <= now}.
 */
public final class TaskPendingExecution {

	private TaskPendingExecution() {}

	public static boolean evaluate(Task task, OffsetDateTime now) {
		if (task.getStatus() != TaskStatus.PROGRAMADO) {
			return false;
		}
		if (task.getExecutionDate() == null) {
			return false;
		}
		return !task.getExecutionDate().isAfter(now);
	}
}
