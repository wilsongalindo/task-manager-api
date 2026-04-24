package com.taskmanager.application.taskstate;

import com.taskmanager.domain.Task;
import com.taskmanager.domain.TaskStatus;
import com.taskmanager.application.exception.InvalidTransitionException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * State-machine entry point: resolves the {@link TaskTransitionStrategy} for a pair of statuses
 * and validates that only registered transitions run.
 */
@Component
public class TaskTransitionStrategyFactory {

	private final Map<TransitionKey, TaskTransitionStrategy> transitions;

	public TaskTransitionStrategyFactory(List<TaskTransitionStrategy> strategies) {
		Map<TransitionKey, TaskTransitionStrategy> map = new HashMap<>();
		for (TaskTransitionStrategy strategy : strategies) {
			TransitionKey key = new TransitionKey(strategy.from(), strategy.to());
			if (map.put(key, strategy) != null) {
				throw new IllegalStateException("Duplicate transition strategy for " + key);
			}
		}
		this.transitions = Map.copyOf(map);
	}

	/** Same status is always allowed (no-op); otherwise the edge must be registered. */
	public boolean isTransitionAllowed(TaskStatus from, TaskStatus to) {
		if (from == to) {
			return true;
		}
		return transitions.containsKey(new TransitionKey(from, to));
	}

	/**
	 * @throws InvalidTransitionException when {@code from != to} and no strategy exists for the
	 *     pair
	 */
	public void validateTransition(TaskStatus from, TaskStatus to) {
		if (!isTransitionAllowed(from, to)) {
			throw new InvalidTransitionException(from, to);
		}
	}

	/**
	 * Validates and runs side effects for moving {@code task} from its current status to {@code to}.
	 * Does nothing when {@code to} equals the task's current status.
	 */
	public void applyTransition(Task task, TaskStatus to) {
		TaskStatus from = task.getStatus();
		if (from == to) {
			return;
		}
		validateTransition(from, to);
		transitions.get(new TransitionKey(from, to)).apply(task);
	}
}
