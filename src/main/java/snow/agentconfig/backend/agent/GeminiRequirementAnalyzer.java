package snow.agentconfig.backend.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import snow.agentconfig.backend.agent.dto.RequirementAnalysis;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class GeminiRequirementAnalyzer implements RequirementAnalyzer {

    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;

    public GeminiRequirementAnalyzer(WebClient webClient,
                                     ObjectMapper objectMapper,
                                     @Value("${gemini.api.key}") String apiKey) {
        this.webClient = webClient.mutate().baseUrl("https://generativelanguage.googleapis.com").build();
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
    }

    @Override
    public RequirementAnalysis analyze(String requirement) {
        try {
            Map<String, Object> requestBody = buildGeminiRequest(requirement);
            
            String responseJson = null;
            int maxRetries = 3;
            long backoffMs = 2000;

            for (int i = 0; i <= maxRetries; i++) {
                try {
                    responseJson = webClient.post()
                            .uri(uriBuilder -> uriBuilder
                                    .path("/v1beta/models/gemini-3.6-flash:generateContent")
                                    .queryParam("key", apiKey)
                                    .build())
                            .contentType(MediaType.APPLICATION_JSON)
                            .bodyValue(requestBody)
                            .retrieve()
                            .bodyToMono(String.class)
                            .block();
                    break;
                } catch (Exception e) {
                    if (e.getMessage() != null && e.getMessage().contains("429") && i < maxRetries) {
                        try {
                            Thread.sleep(backoffMs);
                            backoffMs *= 2;
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            throw new RuntimeException("Interrupted during retry backoff", ie);
                        }
                    } else {
                        throw e;
                    }
                }
            }

            JsonNode root = objectMapper.readTree(responseJson);
            JsonNode candidates = root.path("candidates");
            if (candidates.isArray() && candidates.size() > 0) {
                JsonNode parts = candidates.get(0).path("content").path("parts");
                if (parts.isArray() && parts.size() > 0) {
                    String jsonContent = parts.get(0).path("text").asText();
                    if (jsonContent.startsWith("```json")) {
                        jsonContent = jsonContent.substring(7);
                        if (jsonContent.endsWith("```")) {
                            jsonContent = jsonContent.substring(0, jsonContent.length() - 3);
                        } else if (jsonContent.endsWith("```\n")) {
                            jsonContent = jsonContent.substring(0, jsonContent.length() - 4);
                        }
                    } else if (jsonContent.startsWith("```")) {
                        jsonContent = jsonContent.substring(3);
                        if (jsonContent.endsWith("```")) {
                            jsonContent = jsonContent.substring(0, jsonContent.length() - 3);
                        }
                    }
                    return objectMapper.readValue(jsonContent, RequirementAnalysis.class);
                }
            }
            throw new RuntimeException("Unexpected response format from Gemini API");
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Failed to analyze requirement with Gemini: " + e.getMessage(), e);
        }
    }

    private Map<String, Object> buildGeminiRequest(String requirement) {
        String systemPrompt = "You are a ServiceNow configuration requirement analyst. " +
                "Your job is to interpret the user's requested BUSINESS OUTCOME. " +
                "Do not invent ServiceNow implementation details. " +
                "Do not invent table names, sys_ids, roles, plugins, fields, or relationships. " +
                "Classify the likely ServiceNow domain (CSM, ITSM, SECURITY, PLATFORM, or UNKNOWN). " +
                "Identify ambiguity. If information is missing, explicitly report it in ambiguities and set intent to UNKNOWN. " +
                "Return only the required structured output in strictly valid JSON format. " +
                "The backend will perform ServiceNow discovery separately. " +
                "Extract all identifiable business entities from the requirement. " +
                "For every identifiable user/person, populate entities.user. " +
                "For every identifiable organization/account/company, populate entities.organization. " +
                "For every group, populate entities.group. " +
                "For every application, populate entities.application. " +
                "For every table, populate entities.table. " +
                "For generic business concepts (like 'cases' or 'incidents' when not explicitly called a table), populate entities.businessObject. " +
                "Do not invent entities. " +
                "Only extract entities explicitly present or unambiguously implied by the requirement. " +
                "Do not resolve entities to ServiceNow sys_ids. " +
                "Do not invent ServiceNow configuration.";

        Map<String, Object> systemInstruction = new HashMap<>();
        systemInstruction.put("parts", List.of(Map.of("text", systemPrompt)));

        Map<String, Object> content = new HashMap<>();
        content.put("parts", List.of(Map.of("text", "Requirement: " + requirement)));

        Map<String, Object> schema = new HashMap<>();
        schema.put("type", "OBJECT");
        
        Map<String, Object> properties = new HashMap<>();
        properties.put("domain", Map.of("type", "STRING", "description", "CSM, ITSM, SECURITY, PLATFORM, or UNKNOWN"));
        properties.put("intent", Map.of("type", "STRING", "description", "Normalized intent string, or UNKNOWN if ambiguous"));
        properties.put("goal", Map.of("type", "STRING", "description", "Human-readable normalized goal"));
        
        // Build entity schema explicitly
        Map<String, Object> entityObjectDef = Map.of("type", "OBJECT", "properties", Map.of("name", Map.of("type", "STRING")));
        Map<String, Object> entitiesProps = new HashMap<>();
        entitiesProps.put("user", entityObjectDef);
        entitiesProps.put("organization", entityObjectDef);
        entitiesProps.put("group", entityObjectDef);
        entitiesProps.put("application", entityObjectDef);
        entitiesProps.put("table", entityObjectDef);
        entitiesProps.put("businessObject", entityObjectDef);

        Map<String, Object> entitiesType = new HashMap<>();
        entitiesType.put("type", "OBJECT");
        entitiesType.put("properties", entitiesProps);
        properties.put("entities", entitiesType);
        
        Map<String, Object> outcomeProps = new HashMap<>();
        outcomeProps.put("capability", Map.of("type", "STRING"));
        outcomeProps.put("target", Map.of("type", "STRING"));
        outcomeProps.put("actor", Map.of("type", "STRING"));
        outcomeProps.put("actingOnBehalfOf", Map.of("type", "STRING"));
        properties.put("desiredOutcome", Map.of("type", "OBJECT", "properties", outcomeProps));
        
        properties.put("ambiguities", Map.of("type", "ARRAY", "items", Map.of("type", "STRING")));
        
        schema.put("properties", properties);
        schema.put("required", List.of("domain", "intent", "goal"));

        Map<String, Object> generationConfig = new HashMap<>();
        generationConfig.put("response_mime_type", "application/json");
        generationConfig.put("response_schema", schema);
        generationConfig.put("temperature", 0.0);

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("system_instruction", systemInstruction);
        requestBody.put("contents", List.of(content));
        requestBody.put("generationConfig", generationConfig);
        
        return requestBody;
    }
}
