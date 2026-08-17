package com.tuckersoft.tropelcare.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class GitHubModelsClientImpl implements GitHubModelsClient {
    private static final String SYSTEM_PROMPT = """
            Eres el sistema de clasificación de señales del TropelCare Signal Engine, desarrollado por Tuckersoft.
            Recibes señales emitidas por criaturas digitales llamadas Tropeles y debes clasificarlas.
            Responde ÚNICAMENTE con este JSON en una sola línea, sin texto adicional, sin markdown:
            {\"signalType\":\"<TIPO>\",\"severity\":\"<GRAVEDAD>\",\"assignedUnit\":\"<UNIDAD>\",\"recommendedAction\":\"<acción breve>\",\"personalityNote\":\"<máximo 2 oraciones divertidas en español sobre el estado emocional del Tropel>\"}

            Tipos válidos: HAMBRE, ABANDONO, MUTACION, FUGA, CONFLICTO, REPRODUCCION_MASIVA, SENAL_CORRUPTA
            Gravedades válidas: LEVE, MODERADO, GRAVE, CRITICO
            Unidades válidas: Laboratorio de Nutricion, Unidad de Bienestar, Division Genetica, Equipo de Contencion, Consejo de Mediacion, Control Demografico, Archivo de Senales

            Reglas:
            - HAMBRE → Laboratorio de Nutricion: escasez de nutrientes, intento de morder objetos digitales.
            - ABANDONO → Unidad de Bienestar: angustia por falta de interacción, silencio prolongado.
            - MUTACION → Division Genetica: cambios físicos, brillo anómalo, glitch corporal, duplicación.
            - FUGA → Equipo de Contencion: intento de abandonar el sector, zonas prohibidas.
            - CONFLICTO → Consejo de Mediacion: pelea entre Tropeles, invasión de territorio.
            - REPRODUCCION_MASIVA → Control Demografico: reproducción no planificada, clonación accidental.
            - SENAL_CORRUPTA → Archivo de Senales: señal ininteligible, estática, datos corruptos.

            Gravedades:
            - LEVE: sin riesgo inmediato para el Tropel o el sector.
            - MODERADO: requiere atención, pero no es urgente.
            - GRAVE: afecta al Tropel o al sector de forma importante.
            - CRITICO: riesgo de mutación irreversible, fuga masiva o colapso del sector.
            """;

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String token;
    private final String modelsUrl;
    private final String modelId;

    public GitHubModelsClientImpl(
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper,
            @Value("${github.token}") String token,
            @Value("${github.models.url}") String modelsUrl,
            @Value("${github.models.model-id}") String modelId
    ) {
        this.restClient = restClientBuilder.build();
        this.objectMapper = objectMapper;
        this.token = token;
        this.modelsUrl = modelsUrl;
        this.modelId = modelId;
    }

    @Override
    public String classify(String rawContent) {
        if (token == null || token.isBlank()) {
            throw new IllegalStateException("GITHUB_TOKEN no está configurado");
        }

        Map<String, Object> body = Map.of(
                "model", modelId,
                "temperature", 0.1,
                "messages", List.of(
                        Map.of("role", "system", "content", SYSTEM_PROMPT),
                        Map.of("role", "user", "content", rawContent)
                )
        );

        String responseBody = restClient.post()
                .uri(chatCompletionsUrl())
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + token)
                .body(body)
                .retrieve()
                .body(String.class);

        try {
            JsonNode root = objectMapper.readTree(responseBody);
            return root.path("choices").path(0).path("message").path("content").asText();
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo leer la respuesta de GitHub Models", ex);
        }
    }

    private String chatCompletionsUrl() {
        String normalized = modelsUrl.endsWith("/") ? modelsUrl.substring(0, modelsUrl.length() - 1) : modelsUrl;
        if (normalized.endsWith("/chat/completions")) {
            return normalized;
        }
        return normalized + "/chat/completions";
    }
}
