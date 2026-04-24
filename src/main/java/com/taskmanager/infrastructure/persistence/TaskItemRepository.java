package com.taskmanager.infrastructure.persistence;

import com.taskmanager.domain.TaskItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TaskItemRepository extends JpaRepository<TaskItem, Long> {

	List<TaskItem> findByTaskIdOrderBySortOrderAsc(Long taskId);

	Optional<TaskItem> findByIdAndTaskId(Long id, Long taskId);

	boolean existsByTaskIdAndSortOrderAndIdNot(Long taskId, int sortOrder, Long id);

	boolean existsByTaskIdAndSortOrder(Long taskId, int sortOrder);

	@Query("SELECT COALESCE(MAX(i.sortOrder), -1) + 1 FROM TaskItem i WHERE i.task.id = :taskId")
	int nextSortOrder(@Param("taskId") Long taskId);

	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("delete from TaskItem i where i.task.id = :taskId")
	void deleteByTaskId(@Param("taskId") Long taskId);
}
