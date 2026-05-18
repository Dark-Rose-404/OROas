package com.app.repositories;

import com.app.models.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {

    // Tasks created by organizer
    @Query("SELECT t FROM Task t WHERE t.creatorId = :creatorId")
    List<Task> getAll(@Param("creatorId") Long creatorId);

    @Query("SELECT t FROM Task t WHERE t.supervisor.id = :supervisorId")
    List<Task> getBySupervisor(@Param("supervisorId") Long supervisorId);

    default Task createTask(Task task) {
        return save(task);
    }

    default Task update(Task task) {
        return save(task);
    }

    default Task get(Long id) {
        return findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Task not found: " + id));
    }

    @Query(value = """
    SELECT et.task_id
    FROM event_tasks et
    """, nativeQuery = true)
    Set<Long> findTaskIdsAssignedToEvents();

    @Query("""
    SELECT t
    FROM Task t
    WHERE t.events IS EMPTY
""")
    List<Task> getUnused();
}