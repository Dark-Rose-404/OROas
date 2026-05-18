//package com.com.app.services;
//
//import com.com.app.dto.ReviewDTO;
//import com.com.app.models.*;
//import com.com.app.repositories.*;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//
//import java.util.List;
//import java.util.stream.Collectors;
//
//@Service
//public class ReviewService {
//
//    @Autowired private ReviewRepository reviewRepository;
//    @Autowired private ParticipantRepository participantRepository;
//    @Autowired private GroupMemberRepository groupMemberRepository;
//
//    // ----------------------------------------------------------------
//    // GET REVIEWS FOR A PARTICIPANT
//    // ----------------------------------------------------------------
//    public List<ReviewDTO> getReviewsForParticipant(Long participantId) {
//        return reviewRepository.findByRecipientParticipantId(participantId)
//                .stream()
//                .map(this::toDTO)
//                .collect(Collectors.toList());
//    }
//
//    // ----------------------------------------------------------------
//    // SAVE A REVIEW ABOUT A GROUP MEMBER
//    // Validates that author and recipient are in the same group
//    // ----------------------------------------------------------------
//    @Transactional
//    public ReviewDTO saveReview(ReviewDTO dto, Long authorId) {
//        Participant author = participantRepository.findById(authorId)
//                .orElseThrow(() -> new RuntimeException("Author not found"));
//
//        Participant recipient = participantRepository.findById(dto.getRecipientParticipantId())
//                .orElseThrow(() -> new RuntimeException("Recipient not found"));
//
//        if (authorId.equals(dto.getRecipientParticipantId())) {
//            throw new IllegalStateException("You cannot review yourself.");
//        }
//
////        // Validate they share a group
////        boolean shareGroup = groupMemberRepository.findByGroupId(-1L).isEmpty(); // placeholder
////        // Real check: find any group where both author and recipient are members
////        boolean sharesGroup = groupMemberRepository.findAll().stream()
////                .filter(gm -> gm.getParticipant() != null &&
////                              gm.getParticipant().getId().equals(authorId))
////                .anyMatch(gm -> groupMemberRepository
////                        .findByGroupIdAndParticipantId(gm.getGroup().getId(), dto.getRecipientParticipantId())
////                        .isPresent());
////
////        if (!sharesGroup) {
////            throw new IllegalStateException("You can only review members of your own group.");
////        }
//        if (!groupMemberRepository.doParticipantsShareAGroup(authorId, dto.getRecipientParticipantId())) {
//            throw new IllegalStateException("You can only review members of your own group.");
//        }
//
//        Review review = new Review();
//        review.setTitle(dto.getTitle());
//        review.setDetailedText(dto.getDetailedText());
//        review.setRating(dto.getRating());
//        review.setAuthor(author);
//        review.setRecipientParticipant(recipient);
//
//        Review saved = reviewRepository.save(review);
//
//        // Recalculate recipient's average rating
//        List<Review> allReviews = reviewRepository.findByRecipientParticipantId(recipient.getId());
//        double avg = allReviews.stream().mapToDouble(Review::getRating).average().orElse(0.0);
//        recipient.setRating(avg);
//        participantRepository.save(recipient);
//
//        return toDTO(saved);
//    }
//
//    // ----------------------------------------------------------------
//    // HELPERS
//    // ----------------------------------------------------------------
//    private ReviewDTO toDTO(Review r) {
//        ReviewDTO dto = new ReviewDTO();
//        dto.setId(r.getId());
//        dto.setTitle(r.getTitle());
//        dto.setDetailedText(r.getDetailedText());
//        dto.setRating(r.getRating());
//        if (r.getAuthor() != null) {
//            dto.setAuthorId(r.getAuthor().getId());
//            dto.setAuthorFullName(r.getAuthor().getFullName());
//        }
//        if (r.getRecipientParticipant() != null) {
//            dto.setRecipientParticipantId(r.getRecipientParticipant().getId());
//        }
//        return dto;
//    }
//}
