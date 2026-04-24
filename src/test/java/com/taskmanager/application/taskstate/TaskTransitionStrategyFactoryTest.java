package com.taskmanager.application.taskstate;

import static com.taskmanager.domain.TaskStatus.EN_EJECUCION;
import static com.taskmanager.domain.TaskStatus.FINALIZADA;
import static com.taskmanager.domain.TaskStatus.PROGRAMADO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.taskmanager.application.exception.InvalidTransitionException;
import com.taskmanager.domain.Task;
import com.taskmanager.domain.TaskStatus;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TaskTransitionStrategyFactoryTest {

	private TaskTransitionStrategyFactory factory;

	@BeforeEach
	void setUp() {
		factory = new TaskTransitionStrategyFactory(
				List.of(
						new ProgramadoToEnEjecucionStrategy(),
						new ProgramadoToCanceladaStrategy(),
						new EnEjecucionToFinalizadaStrategy(),
						new EnEjecucionToCanceladaStrategy()));
	}

	@Test
	void rejectsDuplicateTransitionRegistration() {
		assertThatThrownBy(
						() -> new TaskTransitionStrategyFactory(
								List.of(
										new ProgramadoToEnEjecucionStrategy(),
										new ProgramadoToEnEjecucionStrategy())))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("Duplicate transition strategy");
	}

	@ParameterizedTest
	@CsvSource({
		"PROGRAMADO, PROGRAMADO, true",
		"PROGRAMADO, EN_EJECUCION, true",
		"PROGRAMADO, CANCELADA, true",
		"PROGRAMADO, FINALIZADA, false",
		"EN_EJECUCION, FINALIZADA, true",
		"EN_EJECUCION, CANCELADA, true",
		"EN_EJECUCION, PROGRAMADO, false",
		"FINALIZADA, FINALIZADA, true",
		"FINALIZADA, EN_EJECUCION, false",
		"CANCELADA, CANCELADA, true",
		"CANCELADA, PROGRAMADO, false"
	})
	void isTransitionAllowed(String fromName, String toName, boolean expected) {
		TaskStatus from = TaskStatus.valueOf(fromName);
		TaskStatus to = TaskStatus.valueOf(toName);
		assertThat(factory.isTransitionAllowed(from, to)).isEqualTo(expected);
	}

	@Test
	void validateTransitionThrowsWhenDisallowed() {
		assertThatThrownBy(() -> factory.validateTransition(PROGRAMADO, FINALIZADA))
				.isInstanceOf(InvalidTransitionException.class)
				.hasMessageContaining("PROGRAMADO")
				.hasMessageContaining("FINALIZADA");
	}

	@Test
	void applyTransitionSkipsStrategyWhenStatusUnchanged() {
		Task task = Task.builder().title("t").status(PROGRAMADO).build();
		factory.applyTransition(task, PROGRAMADO);
		assertThat(task.getStatus()).isEqualTo(PROGRAMADO);
	}

	@Test
	void applyTransitionDoesNotThrowForRegisteredEdge() {
		Task task = Task.builder().title("t").status(PROGRAMADO).build();
		factory.applyTransition(task, EN_EJECUCION);
		assertThat(task.getStatus()).isEqualTo(PROGRAMADO);
	}
}
