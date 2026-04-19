package com.app.repositories;

import com.app.models.Registration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RegistrationRepository extends JpaRepository<Registration, Long> {

    // Used by GroupService to verify a participant is registered for an event
    @Query("""
            SELECT CASE WHEN COUNT(r) > 0 THEN true ELSE false END
            FROM Registration r
            WHERE r.participant.id = :participantId
              AND r.group.event.id = :eventId
            """)
    boolean existsByParticipantIdAndEventId(@Param("participantId") Long participantId,
                                             @Param("eventId") Long eventId);

    // All registrations for a participant
    List<Registration> findByParticipantId(Long participantId);

    // All registrations for a group
    List<Registration> findByGroupId(Long groupId);
}
