package com.app.repositories;

import com.app.models.GroupMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GroupMemberRepository extends JpaRepository<GroupMember, Long> {

    List<GroupMember> findByGroupId(Long groupId);

    @Query("SELECT gm FROM GroupMember gm WHERE gm.group.id = :groupId AND gm.participant.id = :participantId")
    Optional<GroupMember> findByGroupIdAndParticipantId(@Param("groupId") Long groupId,
                                                         @Param("participantId") Long participantId);

    void deleteByGroupId(Long groupId);

    @Query("SELECT CASE WHEN COUNT(gm) > 0 THEN true ELSE false END " +
           "FROM GroupMember gm WHERE gm.participant.id = :participantId " +
           "AND gm.group.event.id = :eventId")
    boolean existsByParticipantIdAndEventId(@Param("participantId") Long participantId,
                                             @Param("eventId") Long eventId);

    @Query("SELECT gm FROM GroupMember gm WHERE gm.participant.id = :participantId AND gm.group.event.id = :eventId")
    Optional<GroupMember> findByParticipantIdAndEventId(@Param("participantId") Long participantId,
                                                        @Param("eventId") Long eventId);

    @Query("SELECT CASE WHEN COUNT(gm) > 0 THEN true ELSE false END " +
            "FROM GroupMember gm WHERE gm.group.id IN (" +
            "  SELECT gm2.group.id FROM GroupMember gm2 WHERE gm2.participant.id = :authorId" +
            ") AND gm.participant.id = :recipientId")
    boolean doParticipantsShareAGroup(@Param("authorId") Long authorId,
                                      @Param("recipientId") Long recipientId);


}
