package com.taskmanager.application.taskstate;

import static com.taskmanager.domain.TaskStatus.CANCELADA;
import static com.taskmanager.domain.TaskStatus.PROGRAMADO;

import com.taskmanager.domain.Task;
import com.taskmanager.domain.TaskStatus;
import org.springframework.stereotype.Component;

@Component
public class ProgramadoToCanceladaStrategy implements TaskTransitionStrategy {

	@Override
	public TaskStatus from() {
		return PROGRAMADO;
	}

	@Override
	public TaskStatus to() {
		return CANCELADA;
	}

	@Override
	public void apply(Task task) {
		// Hook for future side effects (audit, notifications).
	}
}
