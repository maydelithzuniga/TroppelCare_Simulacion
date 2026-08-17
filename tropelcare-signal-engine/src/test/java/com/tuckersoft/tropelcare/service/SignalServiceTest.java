package com.tuckersoft.tropelcare.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tuckersoft.tropelcare.dto.SignalCreateRequest;
import com.tuckersoft.tropelcare.dto.SignalResponseDto;
import com.tuckersoft.tropelcare.dto.TropelCreateRequest;
import com.tuckersoft.tropelcare.entity.Guardian;
import com.tuckersoft.tropelcare.entity.Sector;
import com.tuckersoft.tropelcare.entity.Tropel;
import com.tuckersoft.tropelcare.entity.TropelSignal;
import com.tuckersoft.tropelcare.enums.Climate;
import com.tuckersoft.tropelcare.enums.Species;
import com.tuckersoft.tropelcare.enums.VitalState;
import com.tuckersoft.tropelcare.event.TropelSignalCreatedEvent;
import com.tuckersoft.tropelcare.exception.BadRequestException;
import com.tuckersoft.tropelcare.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SignalServiceTest {

    @Mock TropelSignalRepository signalRepository;
    @Mock TropelRepository tropelRepository;
    @Mock GuardianRepository guardianRepository;
    @Mock SectorRepository sectorRepository;
    @Mock CareResponseRepository careResponseRepository;
    @Mock NotificationLogRepository notificationLogRepository;
    @Mock GitHubModelsClient githubModelsClient;
    @Mock ApplicationEventPublisher eventPublisher;

    private SignalService signalService;
    private AiClassificationParser parser;
    private Guardian guardian;
    private Sector sector;
    private Tropel tropel;

    @BeforeEach
    void setUp() {
        parser = new AiClassificationParser(new ObjectMapper());
        signalService = new SignalService(
                signalRepository,
                tropelRepository,
                guardianRepository,
                sectorRepository,
                careResponseRepository,
                notificationLogRepository,
                githubModelsClient,
                parser,
                eventPublisher
        );
        guardian = guardian();
        sector = sector(10, 1);
        tropel = tropel(guardian, sector);

        lenient().when(tropelRepository.findById(1L)).thenReturn(Optional.of(tropel));
        lenient().when(guardianRepository.findById(1L)).thenReturn(Optional.of(guardian));
        lenient().when(signalRepository.save(any(TropelSignal.class))).thenAnswer(invocation -> {
            TropelSignal signal = invocation.getArgument(0);
            if (signal.getId() == null) signal.setId(5L);
            return signal;
        });
    }

    @Test
    void aiJsonValido_persisteClasificacionYStatusRecibida() {
        when(githubModelsClient.classify(anyString())).thenReturn("""
                {"signalType":"HAMBRE","severity":"MODERADO","assignedUnit":"Laboratorio de Nutricion","recommendedAction":"Enviar paquete de nutrientes.","personalityNote":"BipBop está hambriento y dramático."}
                """);

        SignalResponseDto response = signalService.create(validRequest());

        assertEquals("HAMBRE", response.signalType());
        assertEquals("MODERADO", response.severity());
        assertEquals("Laboratorio de Nutricion", response.assignedUnit());
        assertEquals("Enviar paquete de nutrientes.", response.recommendedAction());
        assertEquals("RECIBIDA", response.status());
    }

    @Test
    void aiConTextoExtra_extraeJsonCorrectamente() {
        when(githubModelsClient.classify(anyString())).thenReturn("texto previo >>> {\"signalType\":\"MUTACION\",\"severity\":\"GRAVE\",\"assignedUnit\":\"Division Genetica\",\"recommendedAction\":\"Aislar y observar.\"} <<< texto final");

        SignalResponseDto response = signalService.create(validRequest());

        assertEquals("MUTACION", response.signalType());
        assertEquals("GRAVE", response.severity());
        assertEquals("Division Genetica", response.assignedUnit());
        assertEquals("RECIBIDA", response.status());
    }

    @Test
    void cuandoIaLanzaExcepcion_persisteFallbackYNoPropaga() {
        when(githubModelsClient.classify(anyString())).thenThrow(new RuntimeException("timeout"));

        SignalResponseDto response = signalService.create(validRequest());

        assertEquals("SENAL_CORRUPTA", response.signalType());
        assertEquals("LEVE", response.severity());
        assertEquals("Archivo de Senales", response.assignedUnit());
        assertEquals("Archivar la señal y revisar manualmente si se repite.", response.recommendedAction());
        assertEquals("ERROR", response.status());
        verify(eventPublisher, never()).publishEvent(any(Object.class));
        verify(tropelRepository, never()).save(any());
    }

    @Test
    void gravedadCritico_incrementaChaosYMutacionSinSuperarLimites() {
        tropel.setEnergyLevel(90);
        tropel.setChaosIndex(70);
        tropel.setMutationStage(5);
        when(githubModelsClient.classify(anyString())).thenReturn("""
                {"signalType":"MUTACION","severity":"CRITICO","assignedUnit":"Division Genetica","recommendedAction":"Aislar en cámara genética."}
                """);

        signalService.create(validRequest());

        assertEquals(60, tropel.getEnergyLevel());
        assertEquals(100, tropel.getChaosIndex());
        assertEquals(5, tropel.getMutationStage());
        assertEquals(VitalState.CRITICO, tropel.getVitalState());
    }

    @Test
    void publicaEventoSoloSiLaClasificacionFueExitosa() {
        when(githubModelsClient.classify(anyString()))
                .thenReturn("{\"signalType\":\"CONFLICTO\",\"severity\":\"LEVE\",\"assignedUnit\":\"Consejo de Mediacion\",\"recommendedAction\":\"Activar campo de mediación.\"}")
                .thenThrow(new RuntimeException("IA caída"));

        signalService.create(validRequest());
        signalService.create(validRequest());

        ArgumentCaptor<TropelSignalCreatedEvent> captor = ArgumentCaptor.forClass(TropelSignalCreatedEvent.class);
        verify(eventPublisher, times(1)).publishEvent(captor.capture());
        assertEquals(5L, captor.getValue().signalId());
    }

    @Test
    void registrarTropelEnSectorLleno_lanzaBadRequest() {
        TropelRepository tropelRepo = mock(TropelRepository.class);
        SectorRepository sectorRepo = mock(SectorRepository.class);
        GuardianRepository guardianRepo = mock(GuardianRepository.class);
        TropelSignalRepository signalRepo = mock(TropelSignalRepository.class);
        TropelService tropelService = new TropelService(tropelRepo, sectorRepo, guardianRepo, signalRepo);

        Sector fullSector = sector(1, 1);
        when(tropelRepo.existsByName("BipBop")).thenReturn(false);
        when(sectorRepo.findById(1L)).thenReturn(Optional.of(fullSector));
        when(guardianRepo.findById(1L)).thenReturn(Optional.of(guardian));

        TropelCreateRequest request = new TropelCreateRequest("BipBop", "GLITCHY", 1L, 1L);
        BadRequestException ex = assertThrows(BadRequestException.class, () -> tropelService.create(request));
        assertTrue(ex.getMessage().contains("está lleno"));
    }

    private SignalCreateRequest validRequest() {
        return new SignalCreateRequest(1L, 1L, "sensor-norte-7", "BipBop lleva varios ciclos emitiendo una señal extraña.");
    }

    private Guardian guardian() {
        Guardian guardian = new Guardian();
        guardian.setId(1L);
        guardian.setDisplayName("Cameron Walker");
        guardian.setEmail("cameron@tuckersoft.com");
        guardian.setNotificationEmail("team@example.com");
        guardian.setCreatedAt(Instant.now());
        return guardian;
    }

    private Sector sector(int capacity, int currentLoad) {
        Sector sector = new Sector();
        sector.setId(1L);
        sector.setSectorCode("SECTOR-7");
        sector.setClimate(Climate.RETRO_ARCADE);
        sector.setCapacity(capacity);
        sector.setCurrentLoad(currentLoad);
        sector.setStabilityLevel(100);
        sector.setCreatedAt(Instant.now());
        return sector;
    }

    private Tropel tropel(Guardian guardian, Sector sector) {
        Tropel tropel = new Tropel();
        tropel.setId(1L);
        tropel.setName("BipBop");
        tropel.setSpecies(Species.GLITCHY);
        tropel.setVitalState(VitalState.ESTABLE);
        tropel.setEnergyLevel(80);
        tropel.setChaosIndex(10);
        tropel.setMutationStage(0);
        tropel.setGuardian(guardian);
        tropel.setSector(sector);
        tropel.setCreatedAt(Instant.now());
        tropel.setUpdatedAt(Instant.now());
        return tropel;
    }
}
