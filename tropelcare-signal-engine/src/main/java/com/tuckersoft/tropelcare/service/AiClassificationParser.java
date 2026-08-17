package com.tuckersoft.tropelcare.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tuckersoft.tropelcare.dto.AiClassificationDto;
import com.tuckersoft.tropelcare.enums.Severity;
import com.tuckersoft.tropelcare.enums.SignalStatus;
import com.tuckersoft.tropelcare.enums.SignalType;
import org.springframework.stereotype.Component;

@Component
public class AiClassificationParser {
    private final ObjectMapper objectMapper;

    public AiClassificationParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public AiClassificationDto parse(String modelContent) {
        try {
            String json = extractJson(modelContent);
            JsonNode root = objectMapper.readTree(json);

            SignalType signalType = SignalType.valueOf(requiredText(root, "signalType"));
            Severity severity = Severity.valueOf(requiredText(root, "severity"));
            String assignedUnit = requiredText(root, "assignedUnit");
            String recommendedAction = requiredText(root, "recommendedAction");
            String personalityNote = optionalText(root, "personalityNote");

            if (!AssignedUnitMapper.isExpectedUnit(signalType, assignedUnit)) {
                throw new IllegalArgumentException("La unidad asignada no corresponde al tipo de señal");
            }

            return new AiClassificationDto(signalType, severity, assignedUnit, recommendedAction, personalityNote, SignalStatus.RECIBIDA, false);
        } catch (Exception ex) {
            throw new IllegalArgumentException("La IA no devolvió un JSON válido para TropelCare", ex);
        }
    }

    private String extractJson(String text) {
        if (text == null) {
            throw new IllegalArgumentException("Respuesta vacía");
        }
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new IllegalArgumentException("No hay JSON en la respuesta");
        }
        return text.substring(start, end + 1);
    }

    private String requiredText(JsonNode root, String field) {
        String value = optionalText(root, field);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Falta el campo " + field);
        }
        return value.trim();
    }

    private String optionalText(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || node.isNull()) {
            return null;
        }
        return node.asText();
    }
}
