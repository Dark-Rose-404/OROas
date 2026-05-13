package com.app.repositories;

import com.app.models.Supervisor;
import com.app.models.Task;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SupervisorRepository
        extends JpaRepository<Supervisor, Long> {

    default Supervisor get(Long id) {
        return findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Supervisor not found: " + id));
    }
}