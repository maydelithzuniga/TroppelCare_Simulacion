package com.tuckersoft.tropelcare.repository;

import com.tuckersoft.tropelcare.entity.TropelSignal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface TropelSignalRepository extends JpaRepository<TropelSignal, Long>, JpaSpecificationExecutor<TropelSignal> {
    List<TropelSignal> findByTropelIdAndPersonalityNoteIsNotNullOrderByCreatedAtDesc(Long tropelId);
}
