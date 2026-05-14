package com.app.controllers;

import com.app.dto.GroupCreateRequest;
import com.app.dto.GroupDTO;
import com.app.dto.GroupMemberDTO;
import com.app.dto.ReviewDTO;
import com.app.models.Event;
import com.app.services.GroupService;
import com.app.services.ReviewService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import jakarta.servlet.http.HttpSession;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
public class GroupController {

    @Autowired private GroupService groupService;
    @Autowired private ReviewService reviewService;

    private boolean isAuthenticated(HttpSession session) {
        return session.getAttribute("userId") != null;
    }

    // ============================================================
    // VIEW ROUTES
    // ============================================================

    private boolean isParticipant(HttpSession session) {
        return "participant".equalsIgnoreCase((String) session.getAttribute("userRole"));
    }

//    @GetMapping("/GroupPage")
//    public String openGroupsPage(HttpSession session, Model model) {
//        if (!isAuthenticated(session)) return "redirect:/LoginPage";
//        if (!isParticipant(session)) return "redirect:/MainPage"; // Redirect if not a participant
//
//        model.addAttribute("userId", session.getAttribute("userId")); // Pass actual session ID
//        return "GroupPage";
//    }
    @GetMapping("/GroupPage")
    public String openGroupsPage(HttpSession session, Model model) {
        // 1. Safety check
        if (!isAuthenticated(session)) return "redirect:/LoginPage";

        // 2. Role check (ensure only participants can see this)
        String role = (String) session.getAttribute("userRole");
        if (!"participant".equalsIgnoreCase(role)) return "redirect:/MainPage";

        // 3. CRITICAL: Pass the session ID to the HTML page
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
    public String openGroupMembersPage(HttpSession session, Model model) {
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

    // ============================================================
    // API ROUTES
    // ============================================================

    // ----------------------------------------------------------------
    // USE CASE 1: Peržiūrėti grupes  (View groups)
    // GET /api/groups?participantId=123
    // ----------------------------------------------------------------
    @GetMapping("/api/groups")
    @ResponseBody
    public ResponseEntity<List<GroupDTO>> getUserGroups(@RequestParam(required = false) Long participantId) {
        return ResponseEntity.ok(groupService.getUserGroups(participantId));
    }

    @PostMapping("/api/groups")
    @ResponseBody
    public ResponseEntity<?> createGroup(@RequestBody GroupCreateRequest request) {
        GroupDTO created = groupService.createGroup(request.leaderId, request.eventId, request.memberIds);
        return new ResponseEntity<>(created, HttpStatus.CREATED); // Returns 201
    }

    @PutMapping("/api/groups/{groupId}")
    @ResponseBody
    public ResponseEntity<?> editGroup(@PathVariable Long groupId,
                                       @RequestBody Map<String, Object> body) {
        try {
            Long leaderId = Long.parseLong(body.get("leaderId").toString());

            @SuppressWarnings("unchecked")
            List<Integer> rawRemove = (List<Integer>) body.getOrDefault("memberIdsToRemove", List.of());
            List<Long> toRemove = rawRemove.stream().map(Long::valueOf).toList();

            @SuppressWarnings("unchecked")
            List<Integer> rawAdd = (List<Integer>) body.getOrDefault("memberIdsToAdd", List.of());
            List<Long> toAdd = rawAdd.stream().map(Long::valueOf).toList();

            GroupDTO updated = groupService.editGroup(groupId, leaderId, toRemove, toAdd);
            return ResponseEntity.ok(updated);
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/api/groups/{groupId}")
    @ResponseBody
    public ResponseEntity<?> deleteGroup(@PathVariable Long groupId,
                                         @RequestParam Long leaderId) {
        try {
            groupService.deleteGroup(groupId, leaderId);
            return ResponseEntity.ok(Map.of("message", "Group deleted successfully."));
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/api/groups/{groupId}/members")
    @ResponseBody
    public ResponseEntity<List<GroupMemberDTO>> getGroupMembers(@PathVariable Long groupId) {
        return ResponseEntity.ok(groupService.getGroupMembers(groupId));
    }

    @GetMapping("/api/groups/members/{participantId}/reviews")
    @ResponseBody
    public ResponseEntity<List<ReviewDTO>> getMemberReviews(@PathVariable Long participantId) {
        return ResponseEntity.ok(reviewService.getReviewsForParticipant(participantId));
    }

    @PostMapping("/api/groups/members/{participantId}/reviews")
    @ResponseBody
    public ResponseEntity<?> writeReview(@PathVariable Long participantId,
                                         @RequestBody ReviewDTO dto,
                                         @RequestParam Long authorId) {
        try {
            dto.setRecipientParticipantId(participantId);
            ReviewDTO saved = reviewService.saveReview(dto, authorId);
            return ResponseEntity.ok(saved);
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/api/groups/events/future")
    @ResponseBody
    public ResponseEntity<List<Event>> getFutureEvents(@RequestParam(required = false) Long participantId) {
        return ResponseEntity.ok(groupService.getFutureEvents(participantId));
    }

    @GetMapping("/api/groups/events/{eventId}/participants")
    @ResponseBody
    public ResponseEntity<List<GroupMemberDTO>> getEventParticipants(@PathVariable Long eventId) {
        return ResponseEntity.ok(groupService.getEventParticipants(eventId));
    }

    @PostMapping("/api/events/{eventId}/generate-groups")
    @ResponseBody
    public ResponseEntity<?> generateGroups(@PathVariable Long eventId,
                                            @RequestParam int groupSize,
                                            HttpSession session) {
        if (!isAuthenticated(session)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Unauthorized"));
        }

        try {
            // This method in your service should implement the logic in image_9fda7c.png
            groupService.generateGroupsByExperience(eventId, groupSize);
            return ResponseEntity.ok(Map.of("message", "Groups successfully generated"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}