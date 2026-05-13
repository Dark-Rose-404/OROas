package com.app.repositories;

import com.app.dto.EventDTO;
import com.app.models.Event;
import com.app.models.Supervisor;
import com.app.models.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OverseerRepository extends JpaRepository<Supervisor, Long> {

    default Supervisor get(Long id) {
        return findById(id)
                .orElseThrow(() -> new RuntimeException("Supervisor not found: " + id));
    }

    // Fixed to return Event entities instead of DTOs
    @Query("""
        SELECT DISTINCT e
        FROM Task t
        JOIN t.events e
        WHERE t.supervisor.id = :supervisorId
        ORDER BY e.startDate ASC
    """)
    List<Event> findSupervisedEvents(@Param("supervisorId") Long supervisorId);

    @Query("""
        SELECT t
        FROM Task t
        JOIN t.events e
        WHERE e.id = :eventId
          AND t.supervisor.id = :supervisorId
        ORDER BY t.sequenceNumber ASC
    """)
    List<Task> findTasksBySupervisorAndEvent(@Param("supervisorId") Long supervisorId,
                                             @Param("eventId") Long eventId);
}