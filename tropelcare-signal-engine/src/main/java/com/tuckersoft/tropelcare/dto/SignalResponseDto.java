package com.tuckersoft.tropelcare.dto;

import java.time.Instant;

public record SignalResponseDto(
        Long id,
        Long tropelId,
        String tropelName,
        Long guardianId,
        String guardianName,
        String senderTag,
        String rawContent,
        String signalType,
        String severity,
        String assignedUnit,
        String recommendedAction,
        String personalityNote,
        String status,
        Instant createdAt,
        Instant updatedAt
) {}
