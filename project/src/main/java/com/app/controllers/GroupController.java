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
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/groups")
public class GroupController {

    @Autowired private GroupService groupService;
    @Autowired private ReviewService reviewService;

    // ----------------------------------------------------------------
    // USE CASE 1: Peržiūrėti grupes  (View groups)
    // GET /api/groups?participantId=123
    // ----------------------------------------------------------------
    @GetMapping
    public ResponseEntity<List<GroupDTO>> getUserGroups(@RequestParam(required = false) Long participantId) {
        return ResponseEntity.ok(groupService.getUserGroups(participantId));
    }

    // ----------------------------------------------------------------
    // USE CASE 2: Sukurti grupę  (Create group)
    // POST /api/groups
    // Body: { eventId, leaderId, memberIds: [] }
    // ----------------------------------------------------------------
    @PostMapping
    public ResponseEntity<?> createGroup(@RequestBody GroupCreateRequest request) {
        GroupDTO created = groupService.createGroup(request.leaderId, request.eventId, request.memberIds);
        return new ResponseEntity<>(created, HttpStatus.CREATED); // Returns 201
    }

    // ----------------------------------------------------------------
    // USE CASE 3: Redaguoti grupę  (Edit group – remove members)
    // PUT /api/groups/{groupId}
    // Body: { leaderId, memberIdsToRemove: [] }
    // ----------------------------------------------------------------
    @PutMapping("/{groupId}")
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


    // ----------------------------------------------------------------
    // USE CASE 4: Pašalinti grupę  (Delete group)
    // DELETE /api/groups/{groupId}?leaderId=123
    // ----------------------------------------------------------------
    @DeleteMapping("/{groupId}")
    public ResponseEntity<?> deleteGroup(@PathVariable Long groupId,
                                         @RequestParam Long leaderId) {
        try {
            groupService.deleteGroup(groupId, leaderId);
            return ResponseEntity.ok(Map.of("message", "Group deleted successfully."));
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
            // return ResponseEntity.noContent().build(); // Returns 204 No Content GAL PAKEIST I SITA
        }
    }

    // ----------------------------------------------------------------
    // USE CASE 5: Peržiūrėti atsiliepimus apie grupės narį  (View / write review)
    // GET  /api/groups/{groupId}/members          → list members
    // GET  /api/groups/members/{participantId}/reviews → reviews for member
    // POST /api/groups/members/{participantId}/reviews → write review
    // ----------------------------------------------------------------
    @GetMapping("/{groupId}/members")
    public ResponseEntity<List<GroupMemberDTO>> getGroupMembers(@PathVariable Long groupId) {
        return ResponseEntity.ok(groupService.getGroupMembers(groupId));
    }

    @GetMapping("/members/{participantId}/reviews")
    public ResponseEntity<List<ReviewDTO>> getMemberReviews(@PathVariable Long participantId) {
        return ResponseEntity.ok(reviewService.getReviewsForParticipant(participantId));
    }

    @PostMapping("/members/{participantId}/reviews")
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

    // ----------------------------------------------------------------
    // HELPER endpoints used by the frontend
    // ----------------------------------------------------------------
    @GetMapping("/events/future")
    public ResponseEntity<List<Event>> getFutureEvents(@RequestParam(required = false) Long participantId) {
        return ResponseEntity.ok(groupService.getFutureEvents(participantId));
    }

    @GetMapping("/events/{eventId}/participants")
    public ResponseEntity<List<GroupMemberDTO>> getEventParticipants(@PathVariable Long eventId) {
        return ResponseEntity.ok(groupService.getEventParticipants(eventId));
    }
}