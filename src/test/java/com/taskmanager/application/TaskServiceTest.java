package com.taskmanager.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.taskmanager.application.dto.request.TaskCreateRequest;
import com.taskmanager.application.dto.request.TaskStatusChangeRequest;
import com.taskmanager.application.dto.request.TaskUpdateRequest;
import com.taskmanager.application.exception.InvalidTransitionException;
import com.taskmanager.application.exception.TaskNotFoundException;
import com.taskmanager.application.task.TaskChecklistSynchronizer;
import com.taskmanager.application.taskstate.TaskTransitionStrategyFactory;
import com.taskmanager.domain.Task;
import com.taskmanager.domain.TaskStatus;
import com.taskmanager.infrastructure.persistence.TaskRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

	@Mock
	private TaskRepository taskRepository;

	@Mock
	private TaskTransitionStrategyFactory taskTransitionStrategyFactory;

	@Mock
	private TaskChecklistSynchronizer taskChecklistSynchronizer;

	private Clock clock;
	private TaskService taskService;

	@BeforeEach
	void setUp() {
		clock = Clock.fixed(Instant.parse("2026-04-23T10:00:00Z"), ZoneOffset.UTC);
		taskService = new TaskService(
				taskRepository, taskTransitionStrategyFactory, taskChecklistSynchronizer, clock);
	}

	@Test
	void create_persistsTaskInProgramado() {
		when(taskRepository.save(any(Task.class))).thenAnswer(inv -> {
			Task t = inv.getArgument(0);
			t.setId(42L);
			return t;
		});

		var res = taskService.create(new TaskCreateRequest("Title", "Desc", null, null, null));

		assertThat(res.id()).isEqualTo(42L);
		assertThat(res.title()).isEqualTo("Title");
		assertThat(res.status()).isEqualTo(TaskStatus.PROGRAMADO);
		verify(taskRepository).save(any(Task.class));
	}

	@Test
	void create_rejectsNonProgramadoInitialStatus() {
		assertThatThrownBy(() -> taskService.create(
						new TaskCreateRequest("T", null, TaskStatus.EN_EJECUCION, null, null)))
				.isInstanceOf(InvalidTransitionException.class)
				.hasMessageContaining("PROGRAMADO");
		verify(taskRepository, never()).save(any());
	}

	@Test
	void findById_returnsTaskWhenPresent() {
		Task task = Task.builder()
				.id(7L)
				.title("X")
				.status(TaskStatus.PROGRAMADO)
				.build();
		when(taskRepository.findById(7L)).thenReturn(Optional.of(task));

		var res = taskService.findById(7L);

		assertThat(res.id()).isEqualTo(7L);
		assertThat(res.title()).isEqualTo("X");
	}

	@Test
	void findById_throwsWhenMissing() {
		when(taskRepository.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> taskService.findById(99L)).isInstanceOf(TaskNotFoundException.class);
	}

	@Test
	void update_appliesTransitionAndHeader() {
		Task task = Task.builder()
				.id(1L)
				.title("Old")
				.status(TaskStatus.PROGRAMADO)
				.build();
		when(taskRepository.findById(1L)).thenReturn(Optional.of(task));

		taskService.update(
				1L, new TaskUpdateRequest("New", "D", TaskStatus.EN_EJECUCION, null, null));

		verify(taskTransitionStrategyFactory).applyTransition(task, TaskStatus.EN_EJECUCION);
		assertThat(task.getTitle()).isEqualTo("New");
		assertThat(task.getStatus()).isEqualTo(TaskStatus.EN_EJECUCION);
	}

	@Test
	void update_throwsWhenLeavingTerminalState() {
		Task task = Task.builder()
				.id(1L)
				.title("Done")
				.status(TaskStatus.FINALIZADA)
				.build();
		when(taskRepository.findById(1L)).thenReturn(Optional.of(task));

		assertThatThrownBy(() -> taskService.update(
						1L, new TaskUpdateRequest("Done", null, TaskStatus.EN_EJECUCION, null, null)))
				.isInstanceOf(InvalidTransitionException.class)
				.hasMessageContaining("terminal");
		verify(taskTransitionStrategyFactory, never()).applyTransition(any(), any());
	}

	@Test
	void changeStatus_invokesStateMachine() {
		Task task = Task.builder()
				.id(3L)
				.status(TaskStatus.PROGRAMADO)
				.build();
		when(taskRepository.findById(3L)).thenReturn(Optional.of(task));

		taskService.changeStatus(3L, new TaskStatusChangeRequest(TaskStatus.EN_EJECUCION));

		verify(taskTransitionStrategyFactory).applyTransition(task, TaskStatus.EN_EJECUCION);
		assertThat(task.getStatus()).isEqualTo(TaskStatus.EN_EJECUCION);
	}

	@Test
	void changeStatus_throwsFromTerminal() {
		Task task = Task.builder().id(2L).status(TaskStatus.CANCELADA).build();
		when(taskRepository.findById(2L)).thenReturn(Optional.of(task));

		assertThatThrownBy(() -> taskService.changeStatus(2L, new TaskStatusChangeRequest(TaskStatus.PROGRAMADO)))
				.isInstanceOf(InvalidTransitionException.class)
				.hasMessageContaining("terminal");
	}

	@Test
	void delete_callsRepositoryWhenTaskExists() {
		when(taskRepository.existsById(5L)).thenReturn(true);

		taskService.delete(5L);

		verify(taskRepository).deleteById(5L);
	}

	@Test
	void delete_throwsWhenMissing() {
		when(taskRepository.existsById(8L)).thenReturn(false);

		assertThatThrownBy(() -> taskService.delete(8L)).isInstanceOf(TaskNotFoundException.class);
		verify(taskRepository, never()).deleteById(any());
	}

	@Test
	@SuppressWarnings("unchecked")
	void searchTasks_queriesRepositoryWithSpecification() {
		Pageable pageable = PageRequest.of(0, 10);
		Task task = Task.builder().id(1L).title("A").status(TaskStatus.PROGRAMADO).build();
		when(taskRepository.findAll(any(Specification.class), eq(pageable)))
				.thenReturn(new PageImpl<>(List.of(task)));

		Page<?> page = taskService.searchTasks("needle", TaskStatus.PROGRAMADO, pageable);

		assertThat(page.getTotalElements()).isEqualTo(1);
		ArgumentCaptor<Specification<Task>> captor = ArgumentCaptor.forClass(Specification.class);
		verify(taskRepository).findAll(captor.capture(), eq(pageable));
		assertThat(captor.getValue()).isNotNull();
	}

	@Test
	@SuppressWarnings("unchecked")
	void findPendingTasks_queriesRepositoryWithSpecification() {
		Pageable pageable = PageRequest.of(0, 5);
		OffsetDateTime past = OffsetDateTime.now(clock).minusDays(1);
		Task task = Task.builder()
				.id(9L)
				.title("Pending")
				.status(TaskStatus.PROGRAMADO)
				.executionDate(past)
				.build();
		when(taskRepository.findAll(any(Specification.class), eq(pageable)))
				.thenReturn(new PageImpl<>(List.of(task)));

		Page<?> page = taskService.findPendingTasks(pageable);

		assertThat(page.getContent()).hasSize(1);
		verify(taskRepository).findAll(any(Specification.class), eq(pageable));
	}
}
