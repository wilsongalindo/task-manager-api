package com.taskmanager.infrastructure.persistence;

import com.taskmanager.domain.Task;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TaskRepository extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {

	@Query(
			"""
			select t from Task t
			where t.dueDate is not null
			and t.dueDate < :now
			and t.status not in ('FINALIZADA', 'CANCELADA')
			""")
	List<Task> findOverdue(@Param("now") OffsetDateTime now);

	@Query(
			"""
			select t from Task t
			where t.dueDate is not null
			and t.dueDate >= :fromInclusive
			and t.dueDate <= :untilInclusive
			and t.status in ('PROGRAMADO', 'EN_EJECUCION')
			""")
	List<Task> findDueSoon(
			@Param("fromInclusive") OffsetDateTime fromInclusive, @Param("untilInclusive") OffsetDateTime untilInclusive);
}
