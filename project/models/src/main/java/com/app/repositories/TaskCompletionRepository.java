package com.app.repositories;

import com.app.models.TaskCompletion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface TaskCompletionRepository extends JpaRepository<TaskCompletion, Long> {

    // Finds the specific completion record for a group and a task
    @Query("""
        SELECT tc FROM Group g 
        JOIN g.taskCompletions tc 
        WHERE g.id = :groupId AND tc.task.id = :taskId
    """)
    Optional<TaskCompletion> findByGroupAndTask(@Param("groupId") Long groupId,
                                                @Param("taskId") Long taskId);
}