package com.tuckersoft.tropelcare.service;

import com.tuckersoft.tropelcare.enums.SignalType;

import java.util.Map;

public final class AssignedUnitMapper {
    private static final Map<SignalType, String> UNITS = Map.of(
            SignalType.HAMBRE, "Laboratorio de Nutricion",
            SignalType.ABANDONO, "Unidad de Bienestar",
            SignalType.MUTACION, "Division Genetica",
            SignalType.FUGA, "Equipo de Contencion",
            SignalType.CONFLICTO, "Consejo de Mediacion",
            SignalType.REPRODUCCION_MASIVA, "Control Demografico",
            SignalType.SENAL_CORRUPTA, "Archivo de Senales"
    );

    private AssignedUnitMapper() {}

    public static String expectedUnit(SignalType signalType) {
        return UNITS.get(signalType);
    }

    public static boolean isExpectedUnit(SignalType signalType, String unit) {
        return expectedUnit(signalType).equals(unit);
    }
}
