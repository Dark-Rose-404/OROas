package com.app.repositories;

import com.app.models.Event;
import com.app.models.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {

    default Event createEvent(Event event) {
        return save(event);
    }
    // Used by GroupService.getFutureEvents() to fetch only not_started events
    List<Event> findByStatusIn(List<Event.EventStatus> statuses);

    // Events belonging to a specific organizer
    List<Event> findByOrganizer_Id(Long id);

    @Query("""
        SELECT DISTINCT e
        FROM Event e
        LEFT JOIN FETCH e.tasks
        WHERE e.organizer.id = :organizerId
        ORDER BY e.startDate DESC
    """)
    List<Event> findByOrganizerId(
            @Param("organizerId") Long organizerId
    );

    @Query("""
        SELECT DISTINCT e
        FROM Event e
        LEFT JOIN FETCH e.tasks
        WHERE e.id = :eventId
        AND e.organizer.id = :organizerId
    """)
    Optional<Event> findByIdAndOrganizerId(
            @Param("eventId") Long eventId,
            @Param("organizerId") Long organizerId
    );
}
