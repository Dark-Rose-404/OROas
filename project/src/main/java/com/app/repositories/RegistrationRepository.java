package com.app.repositories;

import com.app.models.Registration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RegistrationRepository extends JpaRepository<Registration, Long> {

    List<Registration> findByParticipantId(Long participantId);

    // Used by GroupService to verify a participant is registered for an event
    @Query("""
        SELECT CASE WHEN COUNT(r) > 0 THEN true ELSE false END
        FROM Registration r
        WHERE r.participant.id = :participantId
          AND r.event.id = :eventId
        """)

    boolean existsByParticipantIdAndEventId(Long participantId, Long eventId);

    @Query("SELECT r FROM Registration r WHERE r.participant.id = :participantId AND r.event.id = :eventId")
    Optional<Registration> findByParticipantIdAndEventId(
            @Param("participantId") Long participantId,
            @Param("eventId") Long eventId);

    @Query("SELECT r FROM Registration r WHERE r.participant.id = :participantId")
    List<Registration> getParticipantOldEvents(@Param("participantId") Long participantId);

    @Query("SELECT r FROM Registration r WHERE r.group.id = :groupId")
    List<Registration> findByGroupId(@Param("groupId") Long groupId);

    /**
     * Finds the average completion time across all past events for a participant.
     * This matches the "Gauti dalyvio užduočių atlikimo trukmės vidurkį" logic
     * in the activity diagram.
     */
    @Query("""
        SELECT AVG(tc.duration) 
        FROM GroupMember gm
        JOIN gm.group g
        JOIN g.taskCompletions tc
        WHERE gm.participant.id = :participantId
          AND tc.completed = true
    """)
    Optional<Double> findAverageCompletionTimeByParticipant(@Param("participantId") Long participantId);

    @Query("""
        SELECT DISTINCT r FROM Registration r
        JOIN r.participant p
        LEFT JOIN r.group g
        JOIN r.event e
        WHERE e.id = :eventId
    """)
    List<Registration> findByEventById(@Param("eventId") Long eventId);
}
