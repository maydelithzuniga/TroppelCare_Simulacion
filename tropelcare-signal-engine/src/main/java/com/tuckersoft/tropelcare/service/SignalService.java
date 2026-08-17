package com.tuckersoft.tropelcare.service;

import com.tuckersoft.tropelcare.dto.*;
import com.tuckersoft.tropelcare.entity.*;
import com.tuckersoft.tropelcare.enums.*;
import com.tuckersoft.tropelcare.event.TropelSignalCreatedEvent;
import com.tuckersoft.tropelcare.exception.BadRequestException;
import com.tuckersoft.tropelcare.exception.NotFoundException;
import com.tuckersoft.tropelcare.repository.*;
import jakarta.persistence.criteria.Predicate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

@Service
public class SignalService {
    private final TropelSignalRepository signalRepository;
    private final TropelRepository tropelRepository;
    private final GuardianRepository guardianRepository;
    private final SectorRepository sectorRepository;
    private final CareResponseRepository careResponseRepository;
    private final NotificationLogRepository notificationLogRepository;
    private final GitHubModelsClient githubModelsClient;
    private final AiClassificationParser aiClassificationParser;
    private final ApplicationEventPublisher eventPublisher;

    public SignalService(
            TropelSignalRepository signalRepository,
            TropelRepository tropelRepository,
            GuardianRepository guardianRepository,
            SectorRepository sectorRepository,
            CareResponseRepository careResponseRepository,
            NotificationLogRepository notificationLogRepository,
            GitHubModelsClient githubModelsClient,
            AiClassificationParser aiClassificationParser,
            ApplicationEventPublisher eventPublisher
    ) {
        this.signalRepository = signalRepository;
        this.tropelRepository = tropelRepository;
        this.guardianRepository = guardianRepository;
        this.sectorRepository = sectorRepository;
        this.careResponseRepository = careResponseRepository;
        this.notificationLogRepository = notificationLogRepository;
        this.githubModelsClient = githubModelsClient;
        this.aiClassificationParser = aiClassificationParser;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public SignalResponseDto create(SignalCreateRequest request) {
        Tropel tropel = tropelRepository.findById(request.tropelId())
                .orElseThrow(() -> new NotFoundException("No existe un Tropel con id " + request.tropelId()));

        if (!tropel.getGuardian().getId().equals(request.guardianId())) {
            throw new BadRequestException("El guardianId no corresponde al guardián responsable de este Tropel");
        }

        Guardian guardian = guardianRepository.findById(request.guardianId())
                .orElseThrow(() -> new NotFoundException("No existe un guardián con id " + request.guardianId()));

        AiClassificationDto classification = classifyWithFallback(request.rawContent());

        if (!classification.fallback()) {
            updateTropelStats(tropel, classification.severity());
            updateSectorStability(tropel.getSector(), classification.signalType());
            tropelRepository.save(tropel);
            sectorRepository.save(tropel.getSector());
        }

        Instant now = Instant.now();
        TropelSignal signal = new TropelSignal();
        signal.setTropel(tropel);
        signal.setGuardian(guardian);
        signal.setSenderTag(request.senderTag());
        signal.setRawContent(request.rawContent());
        signal.setSignalType(classification.signalType());
        signal.setSeverity(classification.severity());
        signal.setAssignedUnit(classification.assignedUnit());
        signal.setRecommendedAction(classification.recommendedAction());
        signal.setPersonalityNote(classification.personalityNote());
        signal.setStatus(classification.status());
        signal.setCreatedAt(now);
        signal.setUpdatedAt(now);
        TropelSignal savedSignal = signalRepository.save(signal);

        CareResponse careResponse = new CareResponse();
        careResponse.setSignal(savedSignal);
        careResponse.setResponseCode(ResponseCodeMapper.fromSignalType(savedSignal.getSignalType()));
        careResponse.setDescription(savedSignal.getRecommendedAction());
        careResponse.setCreatedAt(Instant.now());
        careResponseRepository.save(careResponse);

        if (!classification.fallback()) {
            eventPublisher.publishEvent(new TropelSignalCreatedEvent(savedSignal.getId()));
        }

        return toDto(savedSignal);
    }

    @Transactional(readOnly = true)
    public PagedResponseDto<SignalResponseDto> findAll(
            String signalType,
            String severity,
            String status,
            Long tropelId,
            Long guardianId,
            String from,
            String to,
            int page,
            int size
    ) {
        SignalType signalTypeEnum = EnumParser.parseOptional(SignalType.class, signalType, "signalType");
        Severity severityEnum = EnumParser.parseOptional(Severity.class, severity, "severity");
        SignalStatus statusEnum = EnumParser.parseOptional(SignalStatus.class, status, "status");
        Instant fromInstant = parseDateStart(from);
        Instant toInstant = parseDateEnd(to);

        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.max(size, 1), Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<TropelSignal> result = signalRepository.findAll(
                specification(signalTypeEnum, severityEnum, statusEnum, tropelId, guardianId, fromInstant, toInstant),
                pageable
        );
        return new PagedResponseDto<>(
                result.getContent().stream().map(this::toDto).toList(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.getNumber(),
                result.getSize()
        );
    }

    @Transactional(readOnly = true)
    public SignalResponseDto findById(Long id) {
        return toDto(findEntityById(id));
    }

    @Transactional(readOnly = true)
    public CareResponseDto findCareResponse(Long signalId) {
        CareResponse response = careResponseRepository.findBySignalId(signalId)
                .orElseThrow(() -> new NotFoundException("No existe una respuesta de cuidado para la señal #" + signalId));
        return new CareResponseDto(
                response.getId(),
                response.getSignal().getId(),
                response.getResponseCode().name(),
                response.getDescription(),
                response.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<NotificationLogDto> findNotificationLogs(Long signalId) {
        if (!signalRepository.existsById(signalId)) {
            throw new NotFoundException("No existe una señal con id " + signalId);
        }
        return notificationLogRepository.findBySignalIdOrderByCreatedAtDesc(signalId)
                .stream()
                .map(log -> new NotificationLogDto(
                        log.getId(),
                        log.getSignal().getId(),
                        log.getRecipientEmail(),
                        log.getSubject(),
                        log.getNotifStatus().name(),
                        log.getErrorMessage(),
                        log.getSentAt(),
                        log.getCreatedAt()
                ))
                .toList();
    }

    public TropelSignal findEntityById(Long id) {
        return signalRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe una señal con id " + id));
    }

    public SignalResponseDto toDto(TropelSignal signal) {
        return new SignalResponseDto(
                signal.getId(),
                signal.getTropel().getId(),
                signal.getTropel().getName(),
                signal.getGuardian().getId(),
                signal.getGuardian().getDisplayName(),
                signal.getSenderTag(),
                signal.getRawContent(),
                signal.getSignalType().name(),
                signal.getSeverity().name(),
                signal.getAssignedUnit(),
                signal.getRecommendedAction(),
                signal.getPersonalityNote(),
                signal.getStatus().name(),
                signal.getCreatedAt(),
                signal.getUpdatedAt()
        );
    }

    private AiClassificationDto classifyWithFallback(String rawContent) {
        try {
            String modelContent = githubModelsClient.classify(rawContent);
            return aiClassificationParser.parse(modelContent);
        } catch (Exception ex) {
            return AiClassificationDto.fallbackClassification();
        }
    }

    private void updateTropelStats(Tropel tropel, Severity severity) {
        int energyDelta;
        int chaosDelta;
        int mutationDelta = 0;

        switch (severity) {
            case LEVE -> { energyDelta = -5; chaosDelta = 5; }
            case MODERADO -> { energyDelta = -10; chaosDelta = 15; }
            case GRAVE -> { energyDelta = -20; chaosDelta = 30; }
            case CRITICO -> { energyDelta = -30; chaosDelta = 45; mutationDelta = 1; }
            default -> throw new IllegalStateException("Gravedad no soportada: " + severity);
        }

        int newEnergy = clamp(tropel.getEnergyLevel() + energyDelta, 0, 100);
        int newChaos = clamp(tropel.getChaosIndex() + chaosDelta, 0, 100);
        int newMutation = clamp(tropel.getMutationStage() + mutationDelta, 0, 5);

        tropel.setEnergyLevel(newEnergy);
        tropel.setChaosIndex(newChaos);
        tropel.setMutationStage(newMutation);

        if (newChaos >= 80) {
            tropel.setVitalState(VitalState.CRITICO);
        } else if (newEnergy <= 20) {
            tropel.setVitalState(VitalState.HAMBRIENTO);
        } else if (severity == Severity.CRITICO) {
            tropel.setVitalState(VitalState.MUTANDO);
        } else if (severity == Severity.GRAVE) {
            tropel.setVitalState(VitalState.AGITADO);
        }

        tropel.setUpdatedAt(Instant.now());
    }

    private void updateSectorStability(Sector sector, SignalType signalType) {
        if (signalType == SignalType.FUGA) {
            sector.setStabilityLevel(Math.max(0, sector.getStabilityLevel() - 10));
        } else if (signalType == SignalType.REPRODUCCION_MASIVA) {
            sector.setStabilityLevel(Math.max(0, sector.getStabilityLevel() - 15));
        }
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private Instant parseDateStart(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return LocalDate.parse(value).atStartOfDay().toInstant(ZoneOffset.UTC);
        } catch (Exception ex) {
            throw new BadRequestException("Fecha inválida en from. Usa formato YYYY-MM-DD");
        }
    }

    private Instant parseDateEnd(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return LocalDate.parse(value).plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        } catch (Exception ex) {
            throw new BadRequestException("Fecha inválida en to. Usa formato YYYY-MM-DD");
        }
    }

    private Specification<TropelSignal> specification(
            SignalType signalType,
            Severity severity,
            SignalStatus status,
            Long tropelId,
            Long guardianId,
            Instant from,
            Instant to
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (signalType != null) predicates.add(cb.equal(root.get("signalType"), signalType));
            if (severity != null) predicates.add(cb.equal(root.get("severity"), severity));
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            if (tropelId != null) predicates.add(cb.equal(root.get("tropel").get("id"), tropelId));
            if (guardianId != null) predicates.add(cb.equal(root.get("guardian").get("id"), guardianId));
            if (from != null) predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            if (to != null) predicates.add(cb.lessThan(root.get("createdAt"), to));
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
