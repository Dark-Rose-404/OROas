package com.app.controllers;

import com.app.dto.ReviewDTO;
import com.app.models.Participant;
import com.app.models.Review;
import com.app.repositories.GroupMemberRepository;
import com.app.repositories.ParticipantRepository;
import com.app.repositories.ReviewRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    @Autowired private ReviewRepository reviewRepository;
    @Autowired private ParticipantRepository participantRepository;
    @Autowired private GroupMemberRepository groupMemberRepository;

    // -------------------------------------------------------------------------
    // DIAGRAM: Peržiūrėti atsiliepimus apie grupės narį
    // Steps 11-14: getReviews() -> getAll() -> reviews list
    // -------------------------------------------------------------------------
    @GetMapping("/participant/{participantId}")
    public ResponseEntity<?> getReviewsForParticipant(@PathVariable Long participantId) {
        List<ReviewDTO> reviews = reviewRepository.findByRecipientParticipantId(participantId)
                .stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(reviews);
    }

    // -------------------------------------------------------------------------
    // DIAGRAM: Peržiūrėti atsiliepimus apie grupės narį [wants to leave a review]
    // Steps 19-22: saveReview() -> saveReview() -> saved review entity tracking
    // -------------------------------------------------------------------------
    @PostMapping("/save") // Resolves onto: /api/reviews/save
    @Transactional
    public ResponseEntity<?> saveReview(@RequestBody ReviewDTO dto, HttpSession session) {
        Long authorId = (Long) session.getAttribute("userId");
        if (authorId == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));

        if (authorId.equals(dto.getRecipientParticipantId())) {
            return ResponseEntity.badRequest().body(Map.of("error", "You cannot review yourself."));
        }

        if (!groupMemberRepository.doParticipantsShareAGroup(authorId, dto.getRecipientParticipantId())) {
            return ResponseEntity.badRequest().body(Map.of("error", "You can only review members of your own group."));
        }

        Participant author = participantRepository.findById(authorId)
                .orElseThrow(() -> new RuntimeException("Author not found"));
        Participant recipient = participantRepository.findById(dto.getRecipientParticipantId())
                .orElseThrow(() -> new RuntimeException("Recipient not found"));

        Review review = new Review();
        review.setTitle(dto.getTitle());
        review.setDetailedText(dto.getDetailedText());
        review.setRating(dto.getRating());
        review.setAuthor(author);
        review.setRecipientParticipant(recipient);

        Review saved = reviewRepository.save(review);

        List<Review> allReviews = reviewRepository.findByRecipientParticipantId(recipient.getId());
        double avg = allReviews.stream().mapToDouble(Review::getRating).average().orElse(0.0);
        recipient.setRating(avg);
        participantRepository.save(recipient);

        return ResponseEntity.ok(toDTO(saved));
    }

    private com.app.dto.ReviewDTO toDTO(com.app.models.Review r) {
        com.app.dto.ReviewDTO dto = new com.app.dto.ReviewDTO();
        dto.setId(r.getId());
        dto.setTitle(r.getTitle());
        dto.setDetailedText(r.getDetailedText());
        dto.setRating(r.getRating());

        // Explicitly query IDs instead of passing proxy entities downstream
        if (r.getAuthor() != null) {
            dto.setAuthorId(r.getAuthor().getId());
            dto.setAuthorFullName(r.getAuthor().getFirstName() + " " + r.getAuthor().getLastName());
        }
        if (r.getRecipientParticipant() != null) {
            dto.setRecipientParticipantId(r.getRecipientParticipant().getId());
        }
        return dto;
    }
}