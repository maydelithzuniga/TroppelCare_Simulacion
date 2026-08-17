package com.tuckersoft.tropelcare.service;

import com.tuckersoft.tropelcare.dto.PagedResponseDto;
import com.tuckersoft.tropelcare.dto.TropelCreateRequest;
import com.tuckersoft.tropelcare.dto.TropelDiaryResponseDto;
import com.tuckersoft.tropelcare.dto.TropelResponseDto;
import com.tuckersoft.tropelcare.entity.Guardian;
import com.tuckersoft.tropelcare.entity.Sector;
import com.tuckersoft.tropelcare.entity.Tropel;
import com.tuckersoft.tropelcare.entity.TropelSignal;
import com.tuckersoft.tropelcare.enums.Species;
import com.tuckersoft.tropelcare.enums.VitalState;
import com.tuckersoft.tropelcare.exception.BadRequestException;
import com.tuckersoft.tropelcare.exception.ConflictException;
import com.tuckersoft.tropelcare.exception.NotFoundException;
import com.tuckersoft.tropelcare.repository.GuardianRepository;
import com.tuckersoft.tropelcare.repository.SectorRepository;
import com.tuckersoft.tropelcare.repository.TropelRepository;
import com.tuckersoft.tropelcare.repository.TropelSignalRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class TropelService {
    private final TropelRepository tropelRepository;
    private final SectorRepository sectorRepository;
    private final GuardianRepository guardianRepository;
    private final TropelSignalRepository signalRepository;

    public TropelService(
            TropelRepository tropelRepository,
            SectorRepository sectorRepository,
            GuardianRepository guardianRepository,
            TropelSignalRepository signalRepository
    ) {
        this.tropelRepository = tropelRepository;
        this.sectorRepository = sectorRepository;
        this.guardianRepository = guardianRepository;
        this.signalRepository = signalRepository;
    }

    @Transactional
    public TropelResponseDto create(TropelCreateRequest request) {
        if (tropelRepository.existsByName(request.name())) {
            throw new ConflictException("Ya existe un Tropel con nombre " + request.name());
        }

        Sector sector = sectorRepository.findById(request.sectorId())
                .orElseThrow(() -> new NotFoundException("No existe un sector con id " + request.sectorId()));
        Guardian guardian = guardianRepository.findById(request.guardianId())
                .orElseThrow(() -> new NotFoundException("No existe un guardián con id " + request.guardianId()));

        if (sector.getCurrentLoad() >= sector.getCapacity()) {
            throw new BadRequestException("El sector " + sector.getSectorCode() + " está lleno");
        }

        Instant now = Instant.now();
        Tropel tropel = new Tropel();
        tropel.setName(request.name());
        tropel.setSpecies(EnumParser.parse(Species.class, request.species(), "species"));
        tropel.setVitalState(VitalState.ESTABLE);
        tropel.setEnergyLevel(80);
        tropel.setChaosIndex(10);
        tropel.setMutationStage(0);
        tropel.setSector(sector);
        tropel.setGuardian(guardian);
        tropel.setCreatedAt(now);
        tropel.setUpdatedAt(now);

        sector.setCurrentLoad(sector.getCurrentLoad() + 1);
        sectorRepository.save(sector);
        return toDto(tropelRepository.save(tropel));
    }

    @Transactional(readOnly = true)
    public PagedResponseDto<TropelResponseDto> findAll(
            String species,
            String vitalState,
            Long sectorId,
            Long guardianId,
            int page,
            int size
    ) {
        Species speciesEnum = EnumParser.parseOptional(Species.class, species, "species");
        VitalState vitalStateEnum = EnumParser.parseOptional(VitalState.class, vitalState, "vitalState");
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.max(size, 1), Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Tropel> result = tropelRepository.findAll(specification(speciesEnum, vitalStateEnum, sectorId, guardianId), pageable);
        return new PagedResponseDto<>(
                result.getContent().stream().map(this::toDto).toList(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.getNumber(),
                result.getSize()
        );
    }

    @Transactional(readOnly = true)
    public TropelResponseDto findById(Long id) {
        return toDto(findEntityById(id));
    }

    @Transactional(readOnly = true)
    public TropelDiaryResponseDto diary(Long tropelId) {
        Tropel tropel = findEntityById(tropelId);
        List<TropelDiaryResponseDto.DiaryNoteDto> notes = signalRepository
                .findByTropelIdAndPersonalityNoteIsNotNullOrderByCreatedAtDesc(tropelId)
                .stream()
                .filter(signal -> signal.getPersonalityNote() != null && !signal.getPersonalityNote().isBlank())
                .map(signal -> new TropelDiaryResponseDto.DiaryNoteDto(signal.getId(), signal.getPersonalityNote(), signal.getCreatedAt()))
                .toList();
        return new TropelDiaryResponseDto(tropel.getId(), tropel.getName(), notes);
    }

    public Tropel findEntityById(Long id) {
        return tropelRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe un Tropel con id " + id));
    }

    public TropelResponseDto toDto(Tropel tropel) {
        return new TropelResponseDto(
                tropel.getId(),
                tropel.getName(),
                tropel.getSpecies().name(),
                tropel.getVitalState().name(),
                tropel.getEnergyLevel(),
                tropel.getChaosIndex(),
                tropel.getMutationStage(),
                tropel.getSector().getId(),
                tropel.getSector().getSectorCode(),
                tropel.getGuardian().getId(),
                tropel.getGuardian().getDisplayName(),
                tropel.getCreatedAt(),
                tropel.getUpdatedAt()
        );
    }

    private Specification<Tropel> specification(Species species, VitalState vitalState, Long sectorId, Long guardianId) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (species != null) predicates.add(cb.equal(root.get("species"), species));
            if (vitalState != null) predicates.add(cb.equal(root.get("vitalState"), vitalState));
            if (sectorId != null) predicates.add(cb.equal(root.get("sector").get("id"), sectorId));
            if (guardianId != null) predicates.add(cb.equal(root.get("guardian").get("id"), guardianId));
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
