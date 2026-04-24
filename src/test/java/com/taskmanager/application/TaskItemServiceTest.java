package com.taskmanager.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.taskmanager.application.dto.request.TaskItemCreateRequest;
import com.taskmanager.application.dto.request.TaskItemUpdateRequest;
import com.taskmanager.application.exception.DuplicateSortOrderException;
import com.taskmanager.application.exception.TaskItemNotFoundException;
import com.taskmanager.application.exception.TaskNotFoundException;
import com.taskmanager.domain.Task;
import com.taskmanager.domain.TaskItem;
import com.taskmanager.domain.TaskStatus;
import com.taskmanager.infrastructure.persistence.TaskItemRepository;
import com.taskmanager.infrastructure.persistence.TaskRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TaskItemServiceTest {

	@Mock
	private TaskRepository taskRepository;

	@Mock
	private TaskItemRepository taskItemRepository;

	private Clock clock;
	private TaskItemService taskItemService;

	@BeforeEach
	void setUp() {
		clock = Clock.fixed(Instant.parse("2026-04-23T10:00:00Z"), ZoneOffset.UTC);
		taskItemService = new TaskItemService(taskRepository, taskItemRepository, clock);
	}

	@Test
	void listByTask_returnsMappedItems() {
		when(taskRepository.existsById(1L)).thenReturn(true);
		Task parent = Task.builder().id(1L).title("T").status(TaskStatus.PROGRAMADO).build();
		TaskItem item = TaskItem.builder()
				.id(10L)
				.task(parent)
				.title("Step")
				.completed(false)
				.sortOrder(0)
				.build();
		when(taskItemRepository.findByTaskIdOrderBySortOrderAsc(1L)).thenReturn(List.of(item));

		var rows = taskItemService.listByTask(1L);

		assertThat(rows).hasSize(1);
		assertThat(rows.getFirst().id()).isEqualTo(10L);
		assertThat(rows.getFirst().title()).isEqualTo("Step");
	}

	@Test
	void get_throwsWhenItemMissing() {
		when(taskRepository.existsById(1L)).thenReturn(true);
		when(taskItemRepository.findByIdAndTaskId(2L, 1L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> taskItemService.get(1L, 2L)).isInstanceOf(TaskItemNotFoundException.class);
	}

	@Test
	void create_savesItemWithNextSortOrder() {
		Task task = Task.builder().id(1L).status(TaskStatus.PROGRAMADO).build();
		when(taskRepository.findById(1L)).thenReturn(Optional.of(task));
		when(taskItemRepository.nextSortOrder(1L)).thenReturn(3);
		when(taskItemRepository.save(any(TaskItem.class))).thenAnswer(inv -> {
			TaskItem saved = inv.getArgument(0);
			saved.setId(100L);
			return saved;
		});

		var res = taskItemService.create(1L, new TaskItemCreateRequest("New", null));

		assertThat(res.id()).isEqualTo(100L);
		assertThat(res.sortOrder()).isEqualTo(3);
		verify(taskItemRepository).save(any(TaskItem.class));
	}

	@Test
	void create_throwsWhenTaskMissing() {
		when(taskRepository.findById(9L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> taskItemService.create(9L, new TaskItemCreateRequest("X", null)))
				.isInstanceOf(TaskNotFoundException.class);
	}

	@Test
	void update_throwsOnDuplicateSortOrder() {
		when(taskRepository.existsById(1L)).thenReturn(true);
		TaskItem item = TaskItem.builder()
				.id(5L)
				.task(Task.builder().id(1L).build())
				.title("A")
				.sortOrder(0)
				.build();
		when(taskItemRepository.findByIdAndTaskId(5L, 1L)).thenReturn(Optional.of(item));
		when(taskItemRepository.existsByTaskIdAndSortOrderAndIdNot(1L, 1, 5L)).thenReturn(true);

		assertThatThrownBy(() ->
						taskItemService.update(1L, 5L, new TaskItemUpdateRequest("A", null, false, 1)))
				.isInstanceOf(DuplicateSortOrderException.class);
	}

	@Test
	void toggleItem_flipsCompleted() {
		when(taskRepository.existsById(1L)).thenReturn(true);
		Task parent = Task.builder().id(1L).status(TaskStatus.PROGRAMADO).build();
		TaskItem item = TaskItem.builder()
				.id(7L)
				.task(parent)
				.title("Step")
				.completed(false)
				.sortOrder(0)
				.build();
		when(taskItemRepository.findByIdAndTaskId(7L, 1L)).thenReturn(Optional.of(item));

		var first = taskItemService.toggleItem(1L, 7L);
		var second = taskItemService.toggleItem(1L, 7L);

		assertThat(first.completed()).isTrue();
		assertThat(second.completed()).isFalse();
	}

	@Test
	void toggleItem_throwsWhenItemNotFound() {
		when(taskRepository.existsById(1L)).thenReturn(true);
		when(taskItemRepository.findByIdAndTaskId(99L, 1L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> taskItemService.toggleItem(1L, 99L))
				.isInstanceOf(TaskItemNotFoundException.class);
	}

	@Test
	void delete_removesItem() {
		when(taskRepository.existsById(1L)).thenReturn(true);
		TaskItem item = TaskItem.builder()
				.id(4L)
				.task(Task.builder().id(1L).build())
				.title("Z")
				.sortOrder(0)
				.build();
		when(taskItemRepository.findByIdAndTaskId(4L, 1L)).thenReturn(Optional.of(item));

		taskItemService.delete(1L, 4L);

		verify(taskItemRepository).delete(eq(item));
	}
}
