package com.app.repositories;

import com.app.models.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findByRecipientParticipantId(Long participantId);

    List<Review> findByAuthorId(Long authorId);

    List<Review> findByRecipientOrganizerId(Long organizerId);
}
