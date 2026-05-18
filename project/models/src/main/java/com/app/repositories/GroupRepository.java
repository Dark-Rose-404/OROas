package com.app.repositories;

import com.app.models.Group;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GroupRepository extends JpaRepository<Group, Long> {

    // Find all groups where a participant is a member
    @Query("""
        SELECT g FROM Group g 
        JOIN g.members gm 
        WHERE gm.participant.id = :participantId
    """)
    List<Group> findGroupsByParticipantId(@Param("participantId") Long participantId);

    // Find all groups for a specific event
    List<Group> findByEventId(Long eventId);

    // Find max group number for an event (to auto-increment)
    @Query("SELECT COALESCE(MAX(g.groupNumber), 0) FROM Group g WHERE g.event.id = :eventId")
    Integer findMaxGroupNumberByEventId(@Param("eventId") Long eventId);

    // Check if participant is a leader of a group
    @Query("SELECT CASE WHEN COUNT(gm) > 0 THEN true ELSE false END " +
           "FROM GroupMember gm WHERE gm.group.id = :groupId " +
           "AND gm.participant.id = :participantId AND gm.role = 'leader'")
    boolean isParticipantLeaderOfGroup(@Param("groupId") Long groupId,
                                       @Param("participantId") Long participantId);
}
