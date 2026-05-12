package com.app.repositories;

import com.app.models.Supervisor;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SupervisorRepository
        extends JpaRepository<Supervisor, Long> {
}