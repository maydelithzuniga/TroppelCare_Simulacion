package com.tuckersoft.tropelcare.dto;

import java.time.Instant;
import java.util.List;

public record TropelDiaryResponseDto(
        Long tropelId,
        String tropelName,
        List<DiaryNoteDto> notes
) {
    public record DiaryNoteDto(
            Long signalId,
            String personalityNote,
            Instant createdAt
    ) {}
}
