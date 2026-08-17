package com.tuckersoft.tropelcare.dto;

import com.tuckersoft.tropelcare.enums.Severity;
import com.tuckersoft.tropelcare.enums.SignalStatus;
import com.tuckersoft.tropelcare.enums.SignalType;

public record AiClassificationDto(
        SignalType signalType,
        Severity severity,
        String assignedUnit,
        String recommendedAction,
        String personalityNote,
        SignalStatus status,
        boolean fallback
) {
    public static AiClassificationDto fallbackClassification() {
        return new AiClassificationDto(
                SignalType.SENAL_CORRUPTA,
                Severity.LEVE,
                "Archivo de Senales",
                "Archivar la señal y revisar manualmente si se repite.",
                null,
                SignalStatus.ERROR,
                true
        );
    }
}