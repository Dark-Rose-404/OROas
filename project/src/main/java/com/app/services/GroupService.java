package com.app.services;

import com.app.dto.GroupDTO;
import com.app.dto.GroupMemberDTO;
import com.app.models.*;
import com.app.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class GroupService {

    @Autowired private GroupRepository groupRepository;
    @Autowired private GroupMemberRepository groupMemberRepository;
    @Autowired private ParticipantRepository participantRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private RegistrationRepository registrationRepository;

    // ----------------------------------------------------------------
    // 1. GET ALL GROUPS FOR CURRENT USER
    // ----------------------------------------------------------------
    public List<GroupDTO> getUserGroups(Long participantId) {
        List<Group> groups = groupRepository.findGroupsByParticipantId(participantId);
        return groups.stream()
                .map(g -> toDTO(g, participantId))
                .collect(Collectors.toList());
    }

    // ----------------------------------------------------------------
    // 2. CREATE GROUP
    // ----------------------------------------------------------------
    @Transactional
    public GroupDTO createGroup(Long participantId, Long eventId, List<Long> memberIds) {
        Participant leader = participantRepository.findById(participantId)
                .orElseThrow(() -> new RuntimeException("Participant not found"));

        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Event not found"));

        // Validate event is not started or finished
        if (event.getStatus() == Event.EventStatus.started ||
            event.getStatus() == Event.EventStatus.finished ||
            event.getStatus() == Event.EventStatus.cancelled) {
            throw new IllegalStateException("Cannot create a group for an event that has already started, finished, or been cancelled.");
        }

        // Validate leader is registered for the event
        if (!registrationRepository.existsByParticipantIdAndEventId(participantId, eventId)) {
            throw new IllegalStateException("You must be registered for this event to create a group.");
        }

        // Validate leader not already in a group for this event
        if (groupMemberRepository.existsByParticipantIdAndEventId(participantId, eventId)) {
            throw new IllegalStateException("You are already in a group for this event.");
        }

        // Create group
        Group group = new Group();
        int nextNumber = groupRepository.findMaxGroupNumberByEventId(eventId) + 1;
        group.setGroupNumber(nextNumber);
        group.setEvent(event);
        group = groupRepository.save(group);

        // Add leader
        GroupMember leaderMember = new GroupMember();
        leaderMember.setGroup(group);
        leaderMember.setParticipant(leader);
        leaderMember.setRole(GroupMember.MemberRole.leader);
        groupMemberRepository.save(leaderMember);

        // Add other members
        for (Long memberId : memberIds) {
            if (memberId.equals(participantId)) continue;
            Participant member = participantRepository.findById(memberId).orElse(null);
            if (member == null) continue;
            if (!registrationRepository.existsByParticipantIdAndEventId(memberId, eventId)) continue;
            if (groupMemberRepository.existsByParticipantIdAndEventId(memberId, eventId)) continue;

            GroupMember gm = new GroupMember();
            gm.setGroup(group);
            gm.setParticipant(member);
            gm.setRole(GroupMember.MemberRole.participant);
            groupMemberRepository.save(gm);

            updateParticipantRegistrationGroup(memberId, eventId, group);
        }

        // Save registration record for group
        Registration reg = registrationRepository
                .findByParticipantIdAndEventId(participantId, eventId)
                .orElse(new Registration());
        reg.setParticipant(leader);
        reg.setEvent(event);
        reg.setGroup(group);
        registrationRepository.save(reg);

        return toDTO(groupRepository.findById(group.getId()).orElseThrow(), participantId);
    }

    // ----------------------------------------------------------------
    // 3. EDIT GROUP (remove members)
    // ----------------------------------------------------------------
    @Transactional
    public GroupDTO editGroup(Long groupId, Long leaderId, List<Long> memberIdsToRemove, List<Long> memberIdsToAdd) {
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new RuntimeException("Group not found"));

        if (!groupRepository.isParticipantLeaderOfGroup(groupId, leaderId)) {
            throw new IllegalStateException("Only the group leader can edit the group.");
        }

        // Remove members
        for (Long memberId : memberIdsToRemove) {
            if (memberId.equals(leaderId)) {
                throw new IllegalStateException("Cannot remove the group leader.");
            }
            groupMemberRepository.findByGroupIdAndParticipantId(groupId, memberId)
                    .ifPresent(gm -> {
                        groupMemberRepository.delete(gm);
                        updateParticipantRegistrationGroup(memberId, group.getEvent().getId(), null);
                    });
        }

        // Add members
        Event event = group.getEvent();
        for (Long memberId : memberIdsToAdd) {
            if (memberId.equals(leaderId)) continue;
            if (groupMemberRepository.existsByParticipantIdAndEventId(memberId, event.getId())) continue; // already in a group
            Participant member = participantRepository.findById(memberId).orElse(null);
            if (member == null) continue;
            if (!registrationRepository.existsByParticipantIdAndEventId(memberId, event.getId())) continue;

            GroupMember gm = new GroupMember();
            gm.setGroup(group);
            gm.setParticipant(member);
            gm.setRole(GroupMember.MemberRole.participant);
            groupMemberRepository.save(gm);

            updateParticipantRegistrationGroup(memberId, event.getId(), group);
        }

        return toDTO(groupRepository.findById(groupId).orElseThrow(), leaderId);
    }

    // ----------------------------------------------------------------
    // 4. DELETE GROUP
    // ----------------------------------------------------------------
    @Transactional
    public void deleteGroup(Long groupId, Long leaderId) {
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new RuntimeException("Group not found"));

        if (!groupRepository.isParticipantLeaderOfGroup(groupId, leaderId)) {
            throw new IllegalStateException("Only the group leader can delete the group.");
        }

        // Detach registrations from group instead of deleting them
        List<Registration> regs = registrationRepository.findByGroupId(groupId);
        regs.forEach(r -> r.setGroup(null));
        registrationRepository.saveAll(regs);

        groupMemberRepository.deleteByGroupId(groupId);
        groupRepository.delete(group);
    }

    // ----------------------------------------------------------------
    // 5. GET MEMBERS OF A GROUP (for review page)
    // ----------------------------------------------------------------
    public List<GroupMemberDTO> getGroupMembers(Long groupId) {
        return groupMemberRepository.findByGroupId(groupId)
                .stream()
                .map(this::toMemberDTO)
                .collect(Collectors.toList());
    }

    // ----------------------------------------------------------------
    // GET FUTURE EVENTS (for group creation page)
    // ----------------------------------------------------------------
    public List<Event> getFutureEvents(Long participantId) {
        List<Event> allFuture = eventRepository.findByStatusIn(List.of(Event.EventStatus.not_started));
        return allFuture.stream()
                .filter(e -> !groupMemberRepository.existsByParticipantIdAndEventId(participantId, e.getId()))
                .collect(Collectors.toList());
    }

    // ----------------------------------------------------------------
    // GET PARTICIPANTS FOR AN EVENT (for group creation page)
    // ----------------------------------------------------------------
    public List<GroupMemberDTO> getEventParticipants(Long eventId) {
        return participantRepository.findWithoutGroupByEventId(eventId)
                .stream()
                .map(p -> {
                    GroupMemberDTO dto = new GroupMemberDTO();
                    dto.setParticipantId(p.getId());
                    dto.setFullName(p.getFullName());
                    dto.setEmail(p.getEmail());
                    dto.setRating(p.getRating());
                    return dto;
                })
                .collect(Collectors.toList());
    }

    // ----------------------------------------------------------------
    // HELPERS
    // ----------------------------------------------------------------
    private GroupDTO toDTO(Group g, Long currentParticipantId) {
        GroupDTO dto = new GroupDTO();
        dto.setId(g.getId());
        dto.setGroupNumber(g.getGroupNumber());
        dto.setFinalResult(g.getFinalResult());
        dto.setCreatedDate(g.getCreatedDate());
        dto.setEventId(g.getEvent().getId());
        dto.setEventName(g.getEvent().getName());
        dto.setLeader(groupRepository.isParticipantLeaderOfGroup(g.getId(), currentParticipantId));

        List<GroupMemberDTO> members = groupMemberRepository.findByGroupId(g.getId())
                .stream().map(this::toMemberDTO).collect(Collectors.toList());
        dto.setMembers(members);
        return dto;
    }

    private GroupMemberDTO toMemberDTO(GroupMember gm) {
        GroupMemberDTO dto = new GroupMemberDTO();
        dto.setId(gm.getId());
        if (gm.getParticipant() != null) {
            dto.setParticipantId(gm.getParticipant().getId());
            dto.setFullName(gm.getParticipant().getFullName());
            dto.setEmail(gm.getParticipant().getEmail());
            dto.setRating(gm.getParticipant().getRating());
        }
        dto.setRole(gm.getRole().name());
        return dto;
    }

    @Transactional
    public void generateGroupsByExperience(Long eventId, int groupSize) {
        // 1. Get event and participants without groups (Step 3-4 in Sequence Diagram)
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Event not found"));

        List<Participant> participants = participantRepository.findWithoutGroupByEventId(eventId);
        if (participants.isEmpty()) return;

        // 2. Calculate experience score for each participant (Activity loop)
        // Formula: (Rating * k1) + (Avg_Completion_Time * k2)
        List<ParticipantExperience> pExpList = participants.stream()
                .map(p -> calculateExperience(p))
                .sorted((a, b) -> Double.compare(b.score, a.score)) // Sort descending (Step 23)
                .collect(Collectors.toList());

        // 3. Calculate number of groups (Step 24)
        int numGroups = (int) Math.ceil((double) participants.size() / groupSize);
        List<Group> newGroups = new ArrayList<>();

        // 4. Create the group entities (Step 25)
        int startNumber = groupRepository.findMaxGroupNumberByEventId(eventId) + 1;
        for (int i = 0; i < numGroups; i++) {
            Group g = new Group();
            g.setEvent(event);
            g.setGroupNumber(startNumber + i);
            newGroups.add(groupRepository.save(g));
        }

        // 5. Assign participants to groups in a circle (Activity: "Grupės eina ratu")
        for (int i = 0; i < pExpList.size(); i++) {
            Group targetGroup = newGroups.get(i % numGroups);
            Participant p = pExpList.get(i).participant;

            GroupMember gm = new GroupMember();
            gm.setGroup(targetGroup);
            gm.setParticipant(p);

            // First person in each group (step 28)
            gm.setRole(GroupMember.MemberRole.participant);
            groupMemberRepository.save(gm);

            updateParticipantRegistrationGroup(p.getId(), eventId, targetGroup);
        }
    }

    private void updateParticipantRegistrationGroup(Long participantId, Long eventId, Group group) {
        registrationRepository.findByParticipantIdAndEventId(participantId, eventId)
                .ifPresent(reg -> {
                    reg.setGroup(group);
                    registrationRepository.save(reg);
                });
    }

    private ParticipantExperience calculateExperience(Participant p) {
        // Matches Activity Diagram logic for experience calculation
        double k1 = 0.6; // Rating weight
        double k2 = 0.4; // Time weight

        // Step 5-18: Get past event data and task completion times
        // This is a simplified version; in a full DB you'd query TaskCompletion records
        double avgTimeScore = registrationRepository.findAverageCompletionTimeByParticipant(p.getId()).orElse(0.0);
        double rating = p.getRating() != null ? p.getRating() : 0.0;

        double totalScore = (rating * k1) + (avgTimeScore * k2);
        return new ParticipantExperience(p, totalScore);
    }

    // Inner helper class
    private static class ParticipantExperience {
        Participant participant;
        double score;
        ParticipantExperience(Participant p, double s) { this.participant = p; this.score = s; }
    }

}
