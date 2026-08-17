package com.tuckersoft.tropelcare.service;

import com.tuckersoft.tropelcare.dto.SectorCreateRequest;
import com.tuckersoft.tropelcare.dto.SectorResponseDto;
import com.tuckersoft.tropelcare.entity.Sector;
import com.tuckersoft.tropelcare.enums.Climate;
import com.tuckersoft.tropelcare.exception.ConflictException;
import com.tuckersoft.tropelcare.exception.NotFoundException;
import com.tuckersoft.tropelcare.repository.SectorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class SectorService {
    private final SectorRepository sectorRepository;

    public SectorService(SectorRepository sectorRepository) {
        this.sectorRepository = sectorRepository;
    }

    @Transactional
    public SectorResponseDto create(SectorCreateRequest request) {
        if (sectorRepository.existsBySectorCode(request.sectorCode())) {
            throw new ConflictException("Ya existe un sector con código " + request.sectorCode());
        }
        Sector sector = new Sector();
        sector.setSectorCode(request.sectorCode());
        sector.setClimate(EnumParser.parse(Climate.class, request.climate(), "climate"));
        sector.setCapacity(request.capacity());
        sector.setCurrentLoad(0);
        sector.setStabilityLevel(100);
        sector.setCreatedAt(Instant.now());
        return toDto(sectorRepository.save(sector));
    }

    @Transactional(readOnly = true)
    public List<SectorResponseDto> findAll() {
        return sectorRepository.findAll().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public SectorResponseDto findById(Long id) {
        return toDto(findEntityById(id));
    }

    @Transactional(readOnly = true)
    public Sector findEntityById(Long id) {
        return sectorRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe un sector con id " + id));
    }

    public SectorResponseDto toDto(Sector sector) {
        return new SectorResponseDto(
                sector.getId(),
                sector.getSectorCode(),
                sector.getClimate().name(),
                sector.getCapacity(),
                sector.getCurrentLoad(),
                sector.getStabilityLevel(),
                sector.getCreatedAt()
        );
    }
}
