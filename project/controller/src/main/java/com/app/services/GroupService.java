//package com.com.app.services;
//
//import com.com.app.dto.GroupDTO;
//import com.com.app.dto.GroupMemberDTO;
//import com.com.app.models.*;
//import com.com.app.repositories.*;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//
//import java.util.ArrayList;
//import java.util.List;
//import java.util.stream.Collectors;
//
//@Service
//public class GroupService {
//
//    @Autowired private GroupRepository groupRepository;
//    @Autowired private GroupMemberRepository groupMemberRepository;
//    @Autowired private ParticipantRepository participantRepository;
//    @Autowired private EventRepository eventRepository;
//    @Autowired private RegistrationRepository registrationRepository;
//
//    // ----------------------------------------------------------------
//    // 1. GET ALL GROUPS FOR CURRENT USER
//    // ----------------------------------------------------------------
//    public List<GroupDTO> getUserGroups(Long participantId) {
//        List<Group> groups = groupRepository.findGroupsByParticipantId(participantId);
//        return groups.stream()
//                .map(g -> toDTO(g, participantId))
//                .collect(Collectors.toList());
//    }
//
//    // ----------------------------------------------------------------
//    // 2. CREATE GROUP
//    // ----------------------------------------------------------------
//    @Transactional
//    public GroupDTO createGroup(Long participantId, Long eventId, List<Long> memberIds) {
//        Participant leader = participantRepository.findById(participantId)
//                .orElseThrow(() -> new RuntimeException("Participant not found"));
//
//        Event event = eventRepository.findById(eventId)
//                .orElseThrow(() -> new RuntimeException("Event not found"));
//
//        // Validate event is not started or finished
//        if (event.getStatus() == Event.EventStatus.started ||
//            event.getStatus() == Event.EventStatus.finished ||
//            event.getStatus() == Event.EventStatus.cancelled) {
//            throw new IllegalStateException("Cannot create a group for an event that has already started, finished, or been cancelled.");
//        }
//
//        // Validate leader is registered for the event
//        if (!registrationRepository.existsByParticipantIdAndEventId(participantId, eventId)) {
//            throw new IllegalStateException("You must be registered for this event to create a group.");
//        }
//
//        // Validate leader not already in a group for this event
//        if (groupMemberRepository.existsByParticipantIdAndEventId(participantId, eventId)) {
//            throw new IllegalStateException("You are already in a group for this event.");
//        }
//
//        // Create group
//        Group group = new Group();
//        int nextNumber = groupRepository.findMaxGroupNumberByEventId(eventId) + 1;
//        group.setGroupNumber(nextNumber);
//        group.setEvent(event);
//        group = groupRepository.save(group);
//
//        // Add leader
//        GroupMember leaderMember = new GroupMember();
//        leaderMember.setGroup(group);
//        leaderMember.setParticipant(leader);
//        leaderMember.setRole(GroupMember.MemberRole.leader);
//        groupMemberRepository.save(leaderMember);
//
//        // Add other members
//        for (Long memberId : memberIds) {
//            if (memberId.equals(participantId)) continue;
//            Participant member = participantRepository.findById(memberId).orElse(null);
//            if (member == null) continue;
//            if (!registrationRepository.existsByParticipantIdAndEventId(memberId, eventId)) continue;
//            if (groupMemberRepository.existsByParticipantIdAndEventId(memberId, eventId)) continue;
//
//            GroupMember gm = new GroupMember();
//            gm.setGroup(group);
//            gm.setParticipant(member);
//            gm.setRole(GroupMember.MemberRole.participant);
//            groupMemberRepository.save(gm);
//
//            updateParticipantRegistrationGroup(memberId, eventId, group);
//        }
//
//        // Save registration record for group
//        Registration reg = registrationRepository
//                .findByParticipantIdAndEventId(participantId, eventId)
//                .orElse(new Registration());
//        reg.setParticipant(leader);
//        reg.setEvent(event);
//        reg.setGroup(group);
//        registrationRepository.save(reg);
//
//        return toDTO(groupRepository.findById(group.getId()).orElseThrow(), participantId);
//    }
//
//    // ----------------------------------------------------------------
//    // 3. EDIT GROUP (remove members)
//    // ----------------------------------------------------------------
//    @Transactional
//    public GroupDTO editGroup(Long groupId, Long leaderId, List<Long> memberIdsToRemove, List<Long> memberIdsToAdd) {
//        Group group = groupRepository.findById(groupId)
//                .orElseThrow(() -> new RuntimeException("Group not found"));
//
//        if (!groupRepository.isParticipantLeaderOfGroup(groupId, leaderId)) {
//            throw new IllegalStateException("Only the group leader can edit the group.");
//        }
//
//        // Remove members
//        for (Long memberId : memberIdsToRemove) {
//            if (memberId.equals(leaderId)) {
//                throw new IllegalStateException("Cannot remove the group leader.");
//            }
//            groupMemberRepository.findByGroupIdAndParticipantId(groupId, memberId)
//                    .ifPresent(gm -> {
//                        groupMemberRepository.delete(gm);
//                        updateParticipantRegistrationGroup(memberId, group.getEvent().getId(), null);
//                    });
//        }
//
//        // Add members
//        Event event = group.getEvent();
//        for (Long memberId : memberIdsToAdd) {
//            if (memberId.equals(leaderId)) continue;
//            if (groupMemberRepository.existsByParticipantIdAndEventId(memberId, event.getId())) continue; // already in a group
//            Participant member = participantRepository.findById(memberId).orElse(null);
//            if (member == null) continue;
//            if (!registrationRepository.existsByParticipantIdAndEventId(memberId, event.getId())) continue;
//
//            GroupMember gm = new GroupMember();
//            gm.setGroup(group);
//            gm.setParticipant(member);
//            gm.setRole(GroupMember.MemberRole.participant);
//            groupMemberRepository.save(gm);
//
//            updateParticipantRegistrationGroup(memberId, event.getId(), group);
//        }
//
//        return toDTO(groupRepository.findById(groupId).orElseThrow(), leaderId);
//    }
//
//    // ----------------------------------------------------------------
//    // 4. DELETE GROUP
//    // ----------------------------------------------------------------
//    @Transactional
//    public void deleteGroup(Long groupId, Long leaderId) {
//        Group group = groupRepository.findById(groupId)
//                .orElseThrow(() -> new RuntimeException("Group not found"));
//
//        if (!groupRepository.isParticipantLeaderOfGroup(groupId, leaderId)) {
//            throw new IllegalStateException("Only the group leader can delete the group.");
//        }
//
//        // Detach registrations from group instead of deleting them
//        List<Registration> regs = registrationRepository.findByGroupId(groupId);
//        regs.forEach(r -> r.setGroup(null));
//        registrationRepository.saveAll(regs);
//
//        groupMemberRepository.deleteByGroupId(groupId);
//        groupRepository.delete(group);
//    }
//
//    // ----------------------------------------------------------------
//    // 5. GET MEMBERS OF A GROUP (for review page)
//    // ----------------------------------------------------------------
//    public List<GroupMemberDTO> getGroupMembers(Long groupId) {
//        return groupMemberRepository.findByGroupId(groupId)
//                .stream()
//                .map(this::toMemberDTO)
//                .collect(Collectors.toList());
//    }
//
//    // ----------------------------------------------------------------
//    // GET FUTURE EVENTS (for group creation page)
//    // ----------------------------------------------------------------
//    public List<Event> getFutureEvents(Long participantId) {
//        List<Event> allFuture = eventRepository.findByStatusIn(List.of(Event.EventStatus.not_started));
//        return allFuture.stream()
//                .filter(e -> !groupMemberRepository.existsByParticipantIdAndEventId(participantId, e.getId()))
//                .collect(Collectors.toList());
//    }
//
//    // ----------------------------------------------------------------
//    // GET PARTICIPANTS FOR AN EVENT (for group creation page)
//    // ----------------------------------------------------------------
//    public List<GroupMemberDTO> getEventParticipants(Long eventId) {
//        return participantRepository.getParticipantsWithoutGroup(eventId)
//                .stream()
//                .map(p -> {
//                    GroupMemberDTO dto = new GroupMemberDTO();
//                    dto.setParticipantId(p.getId());
//                    dto.setFullName(p.getFullName());
//                    dto.setEmail(p.getEmail());
//                    dto.setRating(p.getRating());
//                    return dto;
//                })
//                .collect(Collectors.toList());
//    }
//
//    // ----------------------------------------------------------------
//    // HELPERS
//    // ----------------------------------------------------------------
//    private GroupDTO toDTO(Group g, Long currentParticipantId) {
//        GroupDTO dto = new GroupDTO();
//        dto.setId(g.getId());
//        dto.setGroupNumber(g.getGroupNumber());
//        dto.setFinalResult(g.getFinalResult());
//        dto.setCreatedDate(g.getCreatedDate());
//        dto.setEventId(g.getEvent().getId());
//        dto.setEventName(g.getEvent().getName());
//        dto.setLeader(groupRepository.isParticipantLeaderOfGroup(g.getId(), currentParticipantId));
//
//        List<GroupMemberDTO> members = groupMemberRepository.findByGroupId(g.getId())
//                .stream().map(this::toMemberDTO).collect(Collectors.toList());
//        dto.setMembers(members);
//        return dto;
//    }
//
//    private GroupMemberDTO toMemberDTO(GroupMember gm) {
//        GroupMemberDTO dto = new GroupMemberDTO();
//        dto.setId(gm.getId());
//        if (gm.getParticipant() != null) {
//            dto.setParticipantId(gm.getParticipant().getId());
//            dto.setFullName(gm.getParticipant().getFullName());
//            dto.setEmail(gm.getParticipant().getEmail());
//            dto.setRating(gm.getParticipant().getRating());
//        }
//        dto.setRole(gm.getRole().name());
//        return dto;
//    }
//
//    @Transactional
//    public void generateGroupsByExperience(Long eventId, int groupSize) {
//
//        Event event = eventRepository.findById(eventId)
//                .orElseThrow(() -> new RuntimeException("Event not found"));
//        // (Step 3-4 in Sequence Diagram)
//        List<Participant> participants = participantRepository.getParticipantsWithoutGroup(eventId);
//        if (participants.isEmpty()) return;
//
//        // STEPS 5-22: loop (participants.count)
//        List<ParticipantExperience> pExpList = new ArrayList<>();
//        for (Participant p : participants) {
//            ParticipantExperience exp = calculateDetailedExperience(p);
//            pExpList.add(exp);
//        }
//
//        // Step 23
//        sortParticipantsByExperienceDes(pExpList);
//
//        // Step 24
//        int numGroups = calculateNumberOfGroups(groupSize, participants);
//
//        // Step 25-26
//        List<Group> newGroups = new ArrayList<>();
//        createAllNewGroups(eventId, numGroups, event, newGroups);
//
//
//        int participantIndex = 0;
//        int totalParticipants = pExpList.size();
//        int maxMembersPerGroup = groupSize;
//
//        for (int m = 0; m < maxMembersPerGroup; m++) {
//            for (int g = 0; g < newGroups.size(); g++) {
//                if (participantIndex < totalParticipants) {
//                    // Step 27: takeNextParticipant()
//                    ParticipantExperience nextExp = takeNextParticipant(pExpList, participantIndex);
//                    Participant p = nextExp.participant;
//                    Group targetGroup = newGroups.get(g);
//                    // Step 28: assignAsGroupMember()
//                    GroupMember gm = new GroupMember();
//                    gm.setGroup(targetGroup);
//                    gm.setParticipant(p);
//                    gm.setRole(GroupMember.MemberRole.participant);
//                    groupMemberRepository.save(gm);
//
//                    updateParticipantRegistrationGroup(p.getId(), eventId, targetGroup);
//
//                    participantIndex++;
//                }
//            }
//        }
//    }
//
//    private static ParticipantExperience takeNextParticipant(List<ParticipantExperience> pExpList, int participantIndex) {
//        return pExpList.get(participantIndex);
//    }
//
//    private void createAllNewGroups(Long eventId, int numGroups, Event event, List<Group> newGroups) {
//        int startNumber = groupRepository.findMaxGroupNumberByEventId(eventId) + 1;
//        for (int i = 0; i < numGroups; i++) {
//            Group g = new Group();
//            g.setEvent(event);
//            g.setGroupNumber(startNumber + i);
//            newGroups.add(groupRepository.save(g));
//        }
//    }
//
//    private static int calculateNumberOfGroups(int groupSize, List<Participant> participants) {
//        return (int) Math.ceil((double) participants.size() / groupSize);
//    }
//
//    private static void sortParticipantsByExperienceDes(List<ParticipantExperience> pExpList) {
//        pExpList.sort((a, b) -> Double.compare(b.score, a.score));
//    }
//
//    private ParticipantExperience calculateDetailedExperience(Participant p) {
//        // Step 5-6: Get past registrations (participated events list)
//        List<Registration> pastRegistrations = registrationRepository.getParticipantOldEvents(p.getId());
//
//        // Step 7: (alt block)
//        if (isEmpty(pastRegistrations)) {
//            // Step 22: setParticipantExperienceToZero()
//            return new ParticipantExperience(p, 0.0);
//        }
//
//        double totalEventTimeAverage = 0.0;
//        int eventsWithCompletions = 0;
//
//        // Step 7 loop (event.Count): Loop through past events
//        for (Registration reg : pastRegistrations) {
//            if (reg.getGroup() == null) continue;
//
//            // Steps 8-9, 10-11
//            List<TaskCompletion> eventTaskList = reg.getGroup().getTaskCompletions();
//            if (eventTaskList == null || eventTaskList.isEmpty()) continue;
//
//            double currentEventTotalTime = 0.0;
//            int completedTasksInEvent = 0;
//
//            for (TaskCompletion tc : eventTaskList) {
//                // Step 12
//                if (isTaskCompleted(tc)) {
//
//                    // Step 13-14
//                    long duration = getTime(tc);
//
//                    // Step 15: addTimeToTotal()
//                    currentEventTotalTime = addTimeToTotal(currentEventTotalTime, duration);
//                    completedTasksInEvent++;
//                }
//            }
//
//            // Step 16-17: countTotalEventTimeAverage() / addAverageTimeToTotal()
//            if (completedTasksInEvent > 0) {
//                totalEventTimeAverage = addAverageTimeToTotal(totalEventTimeAverage, currentEventTotalTime, completedTasksInEvent);
//                eventsWithCompletions++;
//            }
//        }
//
//        // Step 18
//        double finalAvgTime = countAverageTime(eventsWithCompletions, totalEventTimeAverage);
//
//        // Step 19-20: getParticipantRating()
//        double rating = getParticipantRating(p);
//
//        // Step 21: calculateParticipantExperience()
//        // Formula using your weights: (Rating * 0.6) + (AverageSpeedFactor * 0.4)
//        // Note: Since lower time is better, you might want to invert time or use a specific speed factor
//        double experienceScore = calculateParticipantExperience(rating, finalAvgTime);
//
//        return new ParticipantExperience(p, experienceScore);
//    }
//
//    private static double calculateParticipantExperience(double rating, double finalAvgTime) {
//        return (rating * 0.6) + (finalAvgTime * 0.4);
//    }
//
//    private static double getParticipantRating(Participant p) {
//        return (p.getRating() != null) ? p.getRating() : 0.0;
//    }
//
//    private static double countAverageTime(int eventsWithCompletions, double totalEventTimeAverage) {
//        return (eventsWithCompletions > 0) ? (totalEventTimeAverage / eventsWithCompletions) : 0.0;
//    }
//
//    private static double addAverageTimeToTotal(double totalEventTimeAverage, double currentEventTotalTime, int completedTasksInEvent) {
//        totalEventTimeAverage += countTotalEventTimeAverage(currentEventTotalTime, completedTasksInEvent);
//        return totalEventTimeAverage;
//    }
//
//    private static double countTotalEventTimeAverage(double currentEventTotalTime, int completedTasksInEvent) {
//        return currentEventTotalTime / completedTasksInEvent;
//    }
//
//    private static double addTimeToTotal(double currentEventTotalTime, long duration) {
//        currentEventTotalTime += duration;
//        return currentEventTotalTime;
//    }
//
//    private static long getTime(TaskCompletion tc) {
//        return java.time.Duration.between(
//                tc.getArrivalDate().atStartOfDay(),
//                tc.getDepartureDate().atStartOfDay()
//        ).toMinutes();
//    }
//
//    private static boolean isTaskCompleted(TaskCompletion tc) {
//        return tc.isCompleted() && tc.getArrivalDate() != null && tc.getDepartureDate() != null;
//    }
//
//    private static boolean isEmpty(List<Registration> pastRegistrations) {
//        return pastRegistrations.isEmpty();
//    }
//
//    private void updateParticipantRegistrationGroup(Long participantId, Long eventId, Group group) {
//        registrationRepository.findByParticipantIdAndEventId(participantId, eventId)
//                .ifPresent(reg -> {
//                    reg.setGroup(group);
//                    registrationRepository.save(reg);
//                });
//    }
//
//    // Inner helper class
//    private static class ParticipantExperience {
//        Participant participant;
//        double score;
//        ParticipantExperience(Participant p, double s) { this.participant = p; this.score = s; }
//    }
//
//}
