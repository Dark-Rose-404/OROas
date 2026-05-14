package com.app.repositories;

import com.app.models.Event;
import com.app.models.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {

    default Event createEvent(Event event) {
        return save(event);
    }
    // Used by GroupService.getFutureEvents() to fetch only not_started events
    List<Event> findByStatusIn(List<Event.EventStatus> statuses);

    // Events belonging to a specific organizer
    List<Event> findByOrganizer_Id(Long id);
}
