package com.taskmanager.application;

import com.taskmanager.application.dto.response.AlertResponse;
import com.taskmanager.domain.AlertType;
import com.taskmanager.domain.Task;
import com.taskmanager.domain.TaskPendingExecution;
import com.taskmanager.infrastructure.persistence.TaskRepository;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlertService {

	private final TaskRepository taskRepository;
	private final Clock clock;
	private final long dueSoonDays;

	public AlertService(
			TaskRepository taskRepository,
			Clock clock,
			@Value("${app.alerts.due-soon-days:7}") long dueSoonDays) {
		this.taskRepository = taskRepository;
		this.clock = clock;
		this.dueSoonDays = dueSoonDays;
	}

	@Transactional(readOnly = true)
	public List<AlertResponse> listAlerts() {
		OffsetDateTime now = OffsetDateTime.now(clock);
		OffsetDateTime until = now.plusDays(dueSoonDays);
		List<AlertResponse> out = new ArrayList<>();
		for (Task t : taskRepository.findOverdue(now)) {
			out.add(alert(AlertType.OVERDUE, t, now, "Task is past its due date and is not closed"));
		}
		for (Task t : taskRepository.findDueSoon(now, until)) {
			out.add(alert(AlertType.DUE_SOON, t, now, "Task is due within the configured window"));
		}
		out.sort(Comparator.comparing(AlertResponse::type).thenComparing(a -> a.taskId() == null ? 0L : a.taskId()));
		return out;
	}

	private static AlertResponse alert(AlertType type, Task task, OffsetDateTime now, String detail) {
		return new AlertResponse(
				type,
				task.getId(),
				task.getTitle(),
				task.getDueDate(),
				TaskPendingExecution.evaluate(task, now),
				detail);
	}
}
