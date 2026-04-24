package com.taskmanager.infrastructure.persistence;

import com.taskmanager.domain.Task;
import com.taskmanager.domain.TaskStatus;
import java.time.OffsetDateTime;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

public final class TaskSpecifications {

	private TaskSpecifications() {}

	public static Specification<Task> pendingStatuses() {
		return (root, query, cb) -> root.get("status").in(TaskStatus.PROGRAMADO, TaskStatus.EN_EJECUCION);
	}

	public static Specification<Task> statusEquals(TaskStatus status) {
		return (root, query, cb) -> cb.equal(root.get("status"), status);
	}

	/** Tasks in {@link TaskStatus#PROGRAMADO} whose execution date is on or before {@code now}. */
	public static Specification<Task> programadoWithExecutionOnOrBefore(OffsetDateTime now) {
		return (root, query, cb) ->
				cb.and(cb.equal(root.get("status"), TaskStatus.PROGRAMADO), cb.lessThanOrEqualTo(root.get("executionDate"), now));
	}

	/**
	 * Search tasks by optional text in **title OR description** (case-insensitive substring) and
	 * optional exact {@link TaskStatus}. All predicates are combined with AND.
	 */
	public static Specification<Task> forSearch(String q, TaskStatus status) {
		Specification<Task> spec = (root, query, cb) -> cb.conjunction();
		if (q != null && !q.isBlank()) {
			spec = spec.and(titleOrDescriptionContainsIgnoreCase(q.trim()));
		}
		if (status != null) {
			spec = spec.and(statusEquals(status));
		}
		return spec;
	}

	public static Specification<Task> titleOrDescriptionContainsIgnoreCase(String q) {
		return (root, query, cb) -> {
			String pattern = "%" + q.toLowerCase(Locale.ROOT) + "%";
			return cb.or(
					cb.like(cb.lower(root.get("title")), pattern),
					cb.like(cb.lower(cb.coalesce(root.get("description"), "")), pattern));
		};
	}

	public static Specification<Task> titleContainsIgnoreCase(String fragment) {
		return (root, query, cb) -> {
			String pattern = "%" + fragment.toLowerCase(Locale.ROOT) + "%";
			return cb.like(cb.lower(root.get("title")), pattern);
		};
	}

	public static Specification<Task> descriptionContainsIgnoreCase(String fragment) {
		return (root, query, cb) -> {
			String pattern = "%" + fragment.toLowerCase(Locale.ROOT) + "%";
			return cb.like(cb.lower(cb.coalesce(root.get("description"), "")), pattern);
		};
	}
}
