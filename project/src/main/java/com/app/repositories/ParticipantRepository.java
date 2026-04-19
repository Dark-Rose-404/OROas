package com.app.repositories;

import com.app.models.Participant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ParticipantRepository extends JpaRepository<Participant, Long> {

    // All participants registered for a given event (via registrations → group → event)
    @Query("""
            SELECT DISTINCT r.participant
            FROM Registration r
            WHERE r.group.event.id = :eventId
            """)
    List<Participant> findByEventId(@Param("eventId") Long eventId);

    // Participants registered for an event who do NOT yet belong to any group
    @Query("""
            SELECT r.participant
            FROM Registration r
            WHERE r.group.event.id = :eventId
              AND r.participant.id NOT IN (
                  SELECT gm.participant.id
                  FROM GroupMember gm
                  WHERE gm.group.event.id = :eventId
              )
            """)
    List<Participant> findWithoutGroupByEventId(@Param("eventId") Long eventId);
}
