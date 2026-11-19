package org.skylark.bluewhale.infrastructure.embedding;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import org.skylark.bluewhale.domain.knowledge.EntityMention;
import org.skylark.bluewhale.domain.knowledge.EvidenceSpan;
import org.skylark.bluewhale.domain.port.EntityExtractionPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
public class OpenAICompatEntityExtractionAdapter implements EntityExtractionPort {

    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String model;

    public OpenAICompatEntityExtractionAdapter(
            @Value("${bluewhale.extract.base-url:https://api.openai.com/v1}") String baseUrl,
            @Value("${bluewhale.extract.api-key:}") String apiKey,
            @Value("${bluewhale.extract.model:gpt-4o-mini}") String model,
            ObjectMapper objectMapper) {
        this.webClient = WebClient.builder().baseUrl(baseUrl).build();
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public List<EntityMention> extractEntities(String sourceText) {
        if (apiKey == null || apiKey.isBlank()) {
            return List.of();
        }
        try {
            ObjectNode body = objectMapper.createObjectNode();
            body.put("model", model);
            ArrayNode messages = body.putArray("messages");
            ObjectNode system = messages.addObject();
            system.put("role", "system");
            system.put("content", "Extract named entities from the source. Return ONLY a JSON array. "
                    + "Each element: {\"name\":\"<canonical name>\",\"entityType\":\"<type>\","
                    + "\"aliases\":[<other names>],\"quote\":\"<verbatim substring>\"}.");
            ObjectNode user = messages.addObject();
            user.put("role", "user");
            user.put("content", sourceText);
            String response = webClient.post().uri("/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .bodyValue(body.toString()).retrieve().bodyToMono(String.class).block();
            String content = objectMapper.readTree(response).at("/choices/0/message/content").asText();
            return parse(content, sourceText);
        } catch (Exception e) {
            log.warn("Entity extraction failed: {}", e.getMessage());
            return List.of();
        }
    }

    List<EntityMention> parse(String content, String sourceText) {
        try {
            JsonNode array = objectMapper.readTree(stripFences(content));
            List<EntityMention> mentions = new ArrayList<>();
            for (JsonNode node : array) {
                String name = node.path("name").asText(null);
                String type = node.path("entityType").asText(null);
                if (name == null || type == null) {
                    continue;
                }
                List<String> aliases = new ArrayList<>();
                node.path("aliases").forEach(alias -> aliases.add(alias.asText()));
                String quote = node.path("quote").asText(null);
                EvidenceSpan span = null;
                if (quote != null) {
                    int start = sourceText.indexOf(quote);
                    if (start >= 0) {
                        span = new EvidenceSpan("source", start, start + quote.length());
                    }
                }
                mentions.add(new EntityMention(name, type, aliases, span));
            }
            return mentions;
        } catch (Exception e) {
            log.warn("Cannot parse entity extraction: {}", e.getMessage());
            return List.of();
        }
    }

    private static String stripFences(String content) {
        String trimmed = content.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            int lastFence = trimmed.lastIndexOf("```");
            if (firstNewline > 0 && lastFence > firstNewline) {
                return trimmed.substring(firstNewline + 1, lastFence).trim();
            }
        }
        return trimmed;
    }
}