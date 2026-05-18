package com.app.controllers;

import com.app.dto.GroupCreateRequest;
import com.app.dto.GroupDTO;
import com.app.dto.GroupMemberDTO;
import com.app.dto.ReviewDTO;
import com.app.models.*;
import com.app.repositories.*;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import jakarta.servlet.http.HttpSession;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
public class GroupController {

    @Autowired private GroupRepository groupRepository;
    @Autowired private GroupMemberRepository groupMemberRepository;
    @Autowired private TaskRepository taskRepository;
    @Autowired private TaskCompletionRepository taskCompletionRepository;
    @Autowired private ParticipantRepository participantRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private RegistrationRepository registrationRepository;

    private boolean isAuthenticated(HttpSession session) {
        return session.getAttribute("userId") != null;
    }

    private Long getSessionUserId(HttpSession session) {
        return (Long) session.getAttribute("userId");
    }

    // DIAGRAM: Peržiūrėti grupes -> Supports fallback loops
    @GetMapping({"/api/groups/user-groups", "/api/groups"})
    @ResponseBody
    public ResponseEntity<?> getUserGroups(HttpSession session) {
        Long participantId = getSessionUserId(session);
        if (participantId == null) return ResponseEntity.status(401).body("Unauthorized");

        List<Group> groups = groupRepository.findGroupsByParticipantId(participantId);
        List<GroupDTO> dtos = groups.stream()
                .map(g -> toGroupDTO(g, participantId))
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    // DIAGRAM: Sukurti grupę -> REST implementation
    @PostMapping("/api/groups/create")
    @ResponseBody
    @Transactional
    public ResponseEntity<?> createGroup(@RequestParam Long eventId, @RequestBody List<Long> memberIds, HttpSession session) {
        Long participantId = getSessionUserId(session);
        if (participantId == null) return ResponseEntity.status(401).body("Unauthorized");

        Participant leader = participantRepository.findById(participantId)
                .orElseThrow(() -> new RuntimeException("Participant not found"));
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Event not found"));

        if (event.getStatus() != Event.EventStatus.not_started) {
            return ResponseEntity.badRequest().body("Cannot create a group for this event status.");
        }
        if (!registrationRepository.existsByParticipantIdAndEventId(participantId, eventId)) {
            return ResponseEntity.badRequest().body("You must be registered for this event.");
        }
        if (groupMemberRepository.existsByParticipantIdAndEventId(participantId, eventId)) {
            return ResponseEntity.badRequest().body("You are already in a group for this event.");
        }

        Group group = new Group();
        int nextNumber = groupRepository.findMaxGroupNumberByEventId(eventId) + 1;
        group.setGroupNumber(nextNumber);
        group.setEvent(event);
        group = groupRepository.save(group);

        GroupMember leaderMember = new GroupMember();
        leaderMember.setGroup(group);
        leaderMember.setParticipant(leader);
        leaderMember.setRole(GroupMember.MemberRole.leader);
        groupMemberRepository.save(leaderMember);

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

            updateRegistrationGroup(memberId, eventId, group);
        }

        updateRegistrationGroup(participantId, eventId, group);
        return ResponseEntity.ok(Map.of("success", true, "groupId", group.getId()));
    }

    private GroupDTO toGroupDTO(Group g, Long currentParticipantId) {
        GroupDTO dto = new GroupDTO();
        dto.setId(g.getId());
        dto.setGroupNumber(g.getGroupNumber());
        dto.setFinalResult(g.getFinalResult());
        dto.setCreatedDate(g.getCreatedDate());
        dto.setEventId(g.getEvent().getId());
        dto.setEventName(g.getEvent().getName());
        dto.setLeader(groupRepository.isParticipantLeaderOfGroup(g.getId(), currentParticipantId));
        dto.setMembers(groupMemberRepository.findByGroupId(g.getId()).stream().map(this::toMemberDTO).collect(Collectors.toList()));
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
    public boolean saveArrivalTime(Long groupId, Long taskId) {
        try {
            TaskCompletion completion = taskCompletionRepository.findByGroupAndTask(groupId, taskId)
                    .orElse(new TaskCompletion());

            // Steps 4-5: saveTime() -> time saved
            completion.setTask(taskRepository.get(taskId));
            completion.setArrivalDate(LocalDate.now());
            taskCompletionRepository.save(completion);

            // Steps 6-7: saveGroupTaskStatus() -> status saved
            Group group = groupRepository.findById(groupId)
                    .orElseThrow(() -> new IllegalArgumentException("Group not found: " + groupId));

            if (!group.getTaskCompletions().contains(completion)) {
                group.getTaskCompletions().add(completion);
                groupRepository.save(group);
            }

            // Step 8: returns 'saved' status back to OverseerController
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // Mapping logic extracted natively into the Controller
    private GroupDTO toGroupDTO(Group group) {
        GroupDTO dto = new GroupDTO();
        dto.setId(group.getId());
        dto.setGroupNumber(group.getGroupNumber());
        dto.setFinalResult(group.getFinalResult());
        dto.setCreatedDate(group.getCreatedDate());
        dto.setEventId(group.getEvent().getId());

        List<GroupMemberDTO> members = groupMemberRepository.findByGroupId(group.getId())
                .stream().map(gm -> {
                    GroupMemberDTO mDto = new GroupMemberDTO();
                    mDto.setId(gm.getId());
                    if (gm.getParticipant() != null) {
                        mDto.setParticipantId(gm.getParticipant().getId());
                        mDto.setFullName(gm.getParticipant().getFullName());
                        mDto.setEmail(gm.getParticipant().getEmail());
                        mDto.setRating(gm.getParticipant().getRating());
                    }
                    mDto.setRole(gm.getRole().name());
                    return mDto;
                }).collect(Collectors.toList());

        dto.setMembers(members);
        return dto;
    }

    private boolean isParticipant(HttpSession session) {
        return "participant".equalsIgnoreCase((String) session.getAttribute("userRole"));
    }

    @GetMapping("/GroupPage")
    public String openGroupsPage(HttpSession session, Model model) {
        if (!isAuthenticated(session)) return "redirect:/LoginPage";
        String role = (String) session.getAttribute("userRole");
        if (!"participant".equalsIgnoreCase(role)) return "redirect:/MainPage";

        Long currentUserId = (Long) session.getAttribute("userId");
        model.addAttribute("userId", currentUserId);
        return "GroupPage";
    }

    @GetMapping("/GroupCreatePage")
    public String openGroupCreatePage(HttpSession session, Model model) {
        if (!isAuthenticated(session)) return "redirect:/LoginPage";
        if (!isParticipant(session)) return "redirect:/MainPage";

        model.addAttribute("userId", session.getAttribute("userId"));
        return "GroupCreatePage";
    }


    @GetMapping("/GroupEditPage")
    public String openGroupEditPage(HttpSession session, Model model) {
        if (!isAuthenticated(session)) return "redirect:/LoginPage";
        if (!isParticipant(session)) return "redirect:/MainPage";

        model.addAttribute("userId", session.getAttribute("userId"));
        return "GroupEditPage";
    }

    @GetMapping("/GroupMemberList")
    public String openGroupMembersList(HttpSession session, Model model) {
        if (!isAuthenticated(session)) return "redirect:/LoginPage";
        if (!isParticipant(session)) return "redirect:/MainPage";

        model.addAttribute("userId", session.getAttribute("userId"));
        return "GroupMemberList";
    }

    @GetMapping("/ReviewPage")
    public String openReviewPage(HttpSession session, Model model) {
        if (!isAuthenticated(session)) return "redirect:/LoginPage";
        if (!isParticipant(session)) return "redirect:/MainPage";

        model.addAttribute("userId", session.getAttribute("userId"));
        return "ReviewPage";
    }



    // DIAGRAM: Redaguoti grupę -> Info Fetch
    @GetMapping("/api/groups/{groupId}/info")
    @ResponseBody
    public ResponseEntity<?> getGroupInfo(@PathVariable("groupId") Long groupId, HttpSession session) {
        Long participantId = getSessionUserId(session);
        if (participantId == null) return ResponseEntity.status(401).body("Unauthorized");

        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new RuntimeException("Group not found"));
        return ResponseEntity.ok(toGroupDTO(group, participantId));
    }

    // DIAGRAM: Redaguoti grupę -> Robust Payload Mutation Handler
    @PutMapping({"/api/groups/{groupId}/edit", "/api/groups/{groupId}"})
    @ResponseBody
    @Transactional
    public ResponseEntity<?> editGroup(@PathVariable("groupId") Long groupId,
                                       @RequestBody Map<String, Object> payload,
                                       HttpSession session) {
        Long leaderId = getSessionUserId(session);
        if (leaderId == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));

        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new RuntimeException("Group not found"));

        if (!groupRepository.isParticipantLeaderOfGroup(groupId, leaderId)) {
            return ResponseEntity.status(403).body(Map.of("error", "Only the group leader can edit the group."));
        }

        // Safely parse integers/longs from either "remove" or "memberIdsToRemove" keys
        List<?> removeRaw = (List<?>) payload.get("remove");
        if (removeRaw == null) removeRaw = (List<?>) payload.get("memberIdsToRemove");

        List<?> addRaw = (List<?>) payload.get("add");
        if (addRaw == null) addRaw = (List<?>) payload.get("memberIdsToAdd");

        if (removeRaw != null) {
            for (Object item : removeRaw) {
                Long id = Long.valueOf(item.toString());
                if (id.equals(leaderId)) return ResponseEntity.badRequest().body(Map.of("error", "Cannot remove leader."));
                groupMemberRepository.findByGroupIdAndParticipantId(groupId, id)
                        .ifPresent(gm -> {
                            groupMemberRepository.delete(gm);
                            updateRegistrationGroup(id, group.getEvent().getId(), null);
                        });
            }
        }

        if (addRaw != null) {
            for (Object item : addRaw) {
                Long id = Long.valueOf(item.toString());
                if (id.equals(leaderId) || groupMemberRepository.existsByParticipantIdAndEventId(id, group.getEvent().getId())) continue;
                Participant member = participantRepository.findById(id).orElse(null);
                if (member == null) continue;

                GroupMember gm = new GroupMember();
                gm.setGroup(group);
                gm.setParticipant(member);
                gm.setRole(GroupMember.MemberRole.participant);
                groupMemberRepository.save(gm);

                updateRegistrationGroup(id, group.getEvent().getId(), group);
            }
        }

        return ResponseEntity.ok(Map.of("success", true));
    }

    // DIAGRAM: Pašalinti grupę
    @DeleteMapping({"/api/groups/{groupId}/delete", "/api/groups/{groupId}"})
    @ResponseBody
    @Transactional
    public ResponseEntity<?> deleteGroup(@PathVariable("groupId") Long groupId, HttpSession session) {
        Long leaderId = getSessionUserId(session);
        if (leaderId == null) return ResponseEntity.status(401).body("Unauthorized");

        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new RuntimeException("Group not found"));

        if (!groupRepository.isParticipantLeaderOfGroup(groupId, leaderId)) {
            return ResponseEntity.status(403).body("Only the group leader can delete the group.");
        }

        List<Registration> regs = registrationRepository.findByGroupId(groupId);
        regs.forEach(r -> r.setGroup(null));
        registrationRepository.saveAll(regs);

        groupMemberRepository.deleteByGroupId(groupId);
        groupRepository.delete(group);

        return ResponseEntity.ok(Map.of("success", true));
    }

    // DIAGRAM: Peržiūrėti atsiliepimus apie grupės narį -> Resolves GroupMemberList 404
    @GetMapping("/api/groups/{groupId}/members")
    @ResponseBody
    public ResponseEntity<?> getGroupMembers(@PathVariable("groupId") Long groupId) {
        List<GroupMemberDTO> members = groupMemberRepository.findByGroupId(groupId)
                .stream()
                .map(this::toMemberDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(members);
    }

    // Overseer View Fallbacks
    @GetMapping("/api/overseers/{supervisorId}/events/{eventId}/groups")
    @ResponseBody
    public ResponseEntity<?> getGroupsByEvent(@PathVariable Long supervisorId,
                                              @PathVariable Long eventId,
                                              HttpSession session) {
        if (!isAuthenticated(session)) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        List<Group> groups = groupRepository.findByEventId(eventId);
        List<GroupDTO> dtos = groups.stream().map(this::toGroupDTO).toList();
        return ResponseEntity.ok(dtos);
    }

    @GetMapping("/api/overseers/{supervisorId}/events/{eventId}/groups/{groupId}")
    @ResponseBody
    public ResponseEntity<?> getGroup(@PathVariable Long supervisorId,
                                      @PathVariable Long eventId,
                                      @PathVariable Long groupId,
                                      HttpSession session) {
        if (!isAuthenticated(session)) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new IllegalArgumentException("Group not found: " + groupId));

        if (!group.getEvent().getId().equals(eventId)) {
            return ResponseEntity.status(404).body(Map.of("error", "Group does not belong to this event"));
        }

        return ResponseEntity.ok(toGroupDTO(group));
    }

    // =========================================================================
    // 3. INTERNAL HELPER TRANSLATION UTILITIES
    // =========================================================================

    private void updateRegistrationGroup(Long participantId, Long eventId, Group group) {
        registrationRepository.findByParticipantIdAndEventId(participantId, eventId)
                .ifPresent(reg -> {
                    reg.setGroup(group);
                    registrationRepository.save(reg);
                });
    }

//    @GetMapping("/api/groups/members/{participantId}/reviews")
//    @ResponseBody
//    public ResponseEntity<List<ReviewDTO>> getMemberReviews(@PathVariable Long participantId) {
//        return ResponseEntity.ok(reviewService.getReviewsForParticipant(participantId));
//    }
//
//    @PostMapping("/api/groups/members/{participantId}/reviews")
//    @ResponseBody
//    public ResponseEntity<?> writeReview(@PathVariable Long participantId,
//                                         @RequestBody ReviewDTO dto,
//                                         @RequestParam Long authorId) {
//        try {
//            dto.setRecipientParticipantId(participantId);
//            ReviewDTO saved = reviewService.saveReview(dto, authorId);
//            return ResponseEntity.ok(saved);
//        } catch (IllegalStateException e) {
//            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
//        }
//    }

//    @GetMapping("/api/groups/events/future")
//    @ResponseBody
//    public ResponseEntity<List<Event>> getFutureEvents(@RequestParam(required = false) Long participantId) {
//        return ResponseEntity.ok(groupService.getFutureEvents(participantId));
//    }

    @GetMapping("/api/groups/events/{eventId}/participants")
    @ResponseBody
    public ResponseEntity<List<GroupMemberDTO>> getEventParticipants(@PathVariable Long eventId) {
        List<GroupMemberDTO> list = participantRepository.getParticipantsWithoutGroup(eventId)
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
        return ResponseEntity.ok(list);
    }

    private static class ParticipantExperience {
        Participant participant;
        double score;
        ParticipantExperience(Participant p, double s) { this.participant = p; this.score = s; }
    }

    @PostMapping("/api/events/{eventId}/generate-groups")
    @ResponseBody
    @Transactional
    public ResponseEntity<?> generateGroups(@PathVariable Long eventId,
                                            @RequestParam int groupSize,
                                            HttpSession session) {
        if (!isAuthenticated(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }

        try {
            Event event = eventRepository.findById(eventId)
                    .orElseThrow(() -> new RuntimeException("Event not found"));

            List<Participant> participants = participantRepository.getParticipantsWithoutGroup(eventId);
            if (participants.isEmpty()) {
                return ResponseEntity.ok(Map.of("message", "No group-less participants found to organize."));
            }

            List<ParticipantExperience> pExpList = new ArrayList<>();
            for (Participant p : participants) {
                pExpList.add(calculateDetailedExperience(p));
            }

            pExpList.sort((a, b) -> Double.compare(b.score, a.score));

            int numGroups = (int) Math.ceil((double) participants.size() / groupSize);
            List<Group> newGroups = new ArrayList<>();
            int startNumber = groupRepository.findMaxGroupNumberByEventId(eventId) + 1;

            for (int i = 0; i < numGroups; i++) {
                Group g = new Group();
                g.setEvent(event);
                g.setGroupNumber(startNumber + i);
                newGroups.add(groupRepository.save(g));
            }

            int participantIndex = 0;
            int totalParticipants = pExpList.size();

            for (int m = 0; m < groupSize; m++) {
                for (Group targetGroup : newGroups) {
                    if (participantIndex < totalParticipants) {
                        Participant p = pExpList.get(participantIndex).participant;

                        GroupMember gm = new GroupMember();
                        gm.setGroup(targetGroup);
                        gm.setParticipant(p);
                        gm.setRole(GroupMember.MemberRole.participant);
                        groupMemberRepository.save(gm);

                        updateRegistrationGroup(p.getId(), eventId, targetGroup);
                        participantIndex++;
                    }
                }
            }

            return ResponseEntity.ok(Map.of("message", "Groups successfully generated"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    private ParticipantExperience calculateDetailedExperience(Participant p) {
        List<Registration> pastRegistrations = registrationRepository.getParticipantOldEvents(p.getId());
        if (pastRegistrations.isEmpty()) {
            return new ParticipantExperience(p, 0.0);
        }

        double totalEventTimeAverage = 0.0;
        int eventsWithCompletions = 0;

        for (Registration reg : pastRegistrations) {
            if (reg.getGroup() == null) continue;

            List<TaskCompletion> eventTaskList = reg.getGroup().getTaskCompletions();
            if (eventTaskList == null || eventTaskList.isEmpty()) continue;

            double currentEventTotalTime = 0.0;
            int completedTasksInEvent = 0;

            for (TaskCompletion tc : eventTaskList) {
                if (tc.isCompleted() && tc.getArrivalDate() != null && tc.getDepartureDate() != null) {
                    long duration = java.time.Duration.between(
                            tc.getArrivalDate().atStartOfDay(),
                            tc.getDepartureDate().atStartOfDay()
                    ).toMinutes();

                    currentEventTotalTime += duration;
                    completedTasksInEvent++;
                }
            }

            if (completedTasksInEvent > 0) {
                totalEventTimeAverage += (currentEventTotalTime / completedTasksInEvent);
                eventsWithCompletions++;
            }
        }

        double finalAvgTime = (eventsWithCompletions > 0) ? (totalEventTimeAverage / eventsWithCompletions) : 0.0;
        double rating = (p.getRating() != null) ? p.getRating() : 0.0;
        double experienceScore = (rating * 0.6) + (finalAvgTime * 0.4);

        return new ParticipantExperience(p, experienceScore);
    }
}