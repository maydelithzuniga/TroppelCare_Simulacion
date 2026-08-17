package com.tuckersoft.tropelcare.repository;

import com.tuckersoft.tropelcare.entity.Guardian;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GuardianRepository extends JpaRepository<Guardian, Long> {
    boolean existsByEmail(String email);
    Optional<Guardian> findByEmail(String email);
}
