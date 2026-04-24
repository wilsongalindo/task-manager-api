package com.taskmanager.application.task;

import com.taskmanager.domain.Task;
import com.taskmanager.domain.TaskStatus;
import com.taskmanager.infrastructure.persistence.TaskSpecifications;
import java.util.Optional;
import org.springframework.data.jpa.domain.Specification;

/**
 * Builds a single {@link Specification} for combined task list filters. Empty when no predicates
 * apply so callers can use {@code findAll(Pageable)} without composing a trivial conjunction.
 */
public final class TaskListingSpecificationComposer {

	private TaskListingSpecificationComposer() {}

	public static Optional<Specification<Task>> compose(
			String q,
			String titleContains,
			String descriptionContains,
			TaskStatus status,
			boolean pending) {
		boolean hasQ = q != null && !q.isBlank();
		boolean hasTitle = titleContains != null && !titleContains.isBlank();
		boolean hasDesc = descriptionContains != null && !descriptionContains.isBlank();
		if (!pending && !hasQ && !hasTitle && !hasDesc && status == null) {
			return Optional.empty();
		}
		Specification<Task> spec = (root, query, cb) -> cb.conjunction();
		if (pending) {
			spec = spec.and(TaskSpecifications.pendingStatuses());
		}
		if (status != null) {
			spec = spec.and(TaskSpecifications.statusEquals(status));
		}
		if (hasQ) {
			spec = spec.and(TaskSpecifications.titleOrDescriptionContainsIgnoreCase(q));
		}
		if (hasTitle) {
			spec = spec.and(TaskSpecifications.titleContainsIgnoreCase(titleContains));
		}
		if (hasDesc) {
			spec = spec.and(TaskSpecifications.descriptionContainsIgnoreCase(descriptionContains));
		}
		return Optional.of(spec);
	}
}
