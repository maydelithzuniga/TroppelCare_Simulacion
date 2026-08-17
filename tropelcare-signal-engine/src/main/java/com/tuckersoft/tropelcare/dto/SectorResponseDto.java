package com.tuckersoft.tropelcare.dto;

import java.time.Instant;

public record SectorResponseDto(
        Long id,
        String sectorCode,
        String climate,
        Integer capacity,
        Integer currentLoad,
        Integer stabilityLevel,
        Instant createdAt
) {}
