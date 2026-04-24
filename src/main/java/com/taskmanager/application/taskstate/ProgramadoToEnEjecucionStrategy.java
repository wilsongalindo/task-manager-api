package com.taskmanager.application.taskstate;

import static com.taskmanager.domain.TaskStatus.EN_EJECUCION;
import static com.taskmanager.domain.TaskStatus.PROGRAMADO;

import com.taskmanager.domain.Task;
import com.taskmanager.domain.TaskStatus;
import org.springframework.stereotype.Component;

@Component
public class ProgramadoToEnEjecucionStrategy implements TaskTransitionStrategy {

	@Override
	public TaskStatus from() {
		return PROGRAMADO;
	}

	@Override
	public TaskStatus to() {
		return EN_EJECUCION;
	}

	@Override
	public void apply(Task task) {
		// Hook for future side effects (audit, notifications).
	}
}
