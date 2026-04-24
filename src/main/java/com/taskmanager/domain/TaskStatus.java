package com.taskmanager.domain;

/**
 * Lifecycle state of a {@link Task}. Persisted as {@code VARCHAR} via {@link
 * jakarta.persistence.EnumType#STRING} on the entity mapping.
 */
public enum TaskStatus {
	/** Task is scheduled but not started. */
	PROGRAMADO,
	/** Task is actively being worked on. */
	EN_EJECUCION,
	/** Task finished successfully. */
	FINALIZADA,
	/** Task was cancelled before completion. */
	CANCELADA
}
