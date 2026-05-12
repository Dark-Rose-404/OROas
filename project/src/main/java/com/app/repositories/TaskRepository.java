package com.app.repositories;

import com.app.models.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {

    // Tasks created by organizer
    @Query("SELECT t FROM Task t WHERE t.creatorId = :creatorId")
    List<Task> getAll(@Param("creatorId") Long creatorId);
}