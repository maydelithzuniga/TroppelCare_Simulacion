package com.tuckersoft.tropelcare.dto;

import java.time.Instant;

public record GuardianResponseDto(
        Long id,
        String displayName,
        String email,
        String notificationEmail,
        Instant createdAt
) {}
