package com.tuckersoft.tropelcare.dto;

import java.time.Instant;

public record ErrorResponseDto(
        String error,
        String message,
        Instant timestamp,
        String path
) {}
