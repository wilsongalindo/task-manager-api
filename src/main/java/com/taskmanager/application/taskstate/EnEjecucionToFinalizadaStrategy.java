package com.taskmanager.application.taskstate;

import static com.taskmanager.domain.TaskStatus.EN_EJECUCION;
import static com.taskmanager.domain.TaskStatus.FINALIZADA;

import com.taskmanager.domain.Task;
import com.taskmanager.domain.TaskStatus;
import org.springframework.stereotype.Component;

@Component
public class EnEjecucionToFinalizadaStrategy implements TaskTransitionStrategy {

	@Override
	public TaskStatus from() {
		return EN_EJECUCION;
	}

	@Override
	public TaskStatus to() {
		return FINALIZADA;
	}

	@Override
	public void apply(Task task) {
		// Hook for future side effects (audit, notifications).
	}
}
