package com.tuckersoft.tropelcare.service;

import com.tuckersoft.tropelcare.dto.GuardianResponseDto;
import com.tuckersoft.tropelcare.entity.Guardian;
import com.tuckersoft.tropelcare.exception.NotFoundException;
import com.tuckersoft.tropelcare.repository.GuardianRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class GuardianService {
    private final GuardianRepository guardianRepository;

    public GuardianService(GuardianRepository guardianRepository) {
        this.guardianRepository = guardianRepository;
    }

    public List<GuardianResponseDto> findAll() {
        return guardianRepository.findAll().stream().map(this::toDto).toList();
    }

    public GuardianResponseDto findById(Long id) {
        return toDto(findEntityById(id));
    }

    public Guardian findEntityById(Long id) {
        return guardianRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe un guardián con id " + id));
    }

    public GuardianResponseDto toDto(Guardian guardian) {
        return new GuardianResponseDto(
                guardian.getId(),
                guardian.getDisplayName(),
                guardian.getEmail(),
                guardian.getNotificationEmail(),
                guardian.getCreatedAt()
        );
    }
}
