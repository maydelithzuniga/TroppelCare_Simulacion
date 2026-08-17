package com.tuckersoft.tropelcare.service;

import com.tuckersoft.tropelcare.enums.ResponseCode;
import com.tuckersoft.tropelcare.enums.SignalType;

public final class ResponseCodeMapper {
    private ResponseCodeMapper() {}

    public static ResponseCode fromSignalType(SignalType signalType) {
        return switch (signalType) {
            case HAMBRE -> ResponseCode.DISPATCH_NUTRIENT_PACK;
            case ABANDONO -> ResponseCode.SEND_COMPANIONSHIP_PROTOCOL;
            case MUTACION -> ResponseCode.ISOLATE_AND_OBSERVE;
            case FUGA -> ResponseCode.ACTIVATE_SECTOR_LOCK;
            case CONFLICTO -> ResponseCode.DEPLOY_MEDIATION_FIELD;
            case REPRODUCCION_MASIVA -> ResponseCode.ENABLE_POPULATION_CONTROL;
            case SENAL_CORRUPTA -> ResponseCode.ARCHIVE_AND_IGNORE;
        };
    }
}
