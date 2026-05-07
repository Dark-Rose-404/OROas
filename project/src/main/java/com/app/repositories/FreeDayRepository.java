package com.app.repositories;

import com.app.models.FreeDay;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FreeDayRepository extends JpaRepository<FreeDay, Long> {
    List<FreeDay> findByParticipantId(Long participantId);
}
