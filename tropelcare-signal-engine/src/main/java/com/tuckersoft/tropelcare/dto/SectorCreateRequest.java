package com.tuckersoft.tropelcare.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SectorCreateRequest(
        @NotBlank String sectorCode,
        @NotBlank String climate,
        @NotNull @Min(1) @Max(100000) Integer capacity
) {}
