package com.tuckersoft.tropelcare.dto;

import java.util.List;

public record PagedResponseDto<T>(
        List<T> content,
        long totalElements,
        int totalPages,
        int currentPage,
        int size
) {}
