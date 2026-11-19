package org.skylark.bluewhale.infrastructure.embedding;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import org.skylark.bluewhale.domain.knowledge.EvidenceSpan;
import org.skylark.bluewhale.domain.knowledge.RelationMention;
import org.skylark.bluewhale.domain.port.RelationExtractionPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
public class OpenAICompatRelationExtractionAdapter implements RelationExtractionPort {

    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String model;

    public OpenAICompatRelationExtractionAdapter(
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
    public List<RelationMention> extractRelations(String sourceText) {
        if (apiKey == null || apiKey.isBlank()) {
            return List.of();
        }
        try {
            ObjectNode body = objectMapper.createObjectNode();
            body.put("model", model);
            ArrayNode messages = body.putArray("messages");
            ObjectNode system = messages.addObject();
            system.put("role", "system");
            system.put("content", "Extract relations between named entities. Return ONLY a JSON array. "
                    + "Each element: {\"from\":\"<entity name>\",\"to\":\"<entity name>\","
                    + "\"relationType\":\"<type>\",\"quote\":\"<verbatim substring>\"}.");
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
            log.warn("Relation extraction failed: {}", e.getMessage());
            return List.of();
        }
    }

    List<RelationMention> parse(String content, String sourceText) {
        try {
            JsonNode array = objectMapper.readTree(stripFences(content));
            List<RelationMention> mentions = new ArrayList<>();
            for (JsonNode node : array) {
                String from = node.path("from").asText(null);
                String to = node.path("to").asText(null);
                String type = node.path("relationType").asText(null);
                if (from == null || to == null || type == null) {
                    continue;
                }
                String quote = node.path("quote").asText(null);
                EvidenceSpan span = null;
                if (quote != null) {
                    int start = sourceText.indexOf(quote);
                    if (start >= 0) {
                        span = new EvidenceSpan("source", start, start + quote.length());
                    }
                }
                mentions.add(new RelationMention(from, to, type, span));
            }
            return mentions;
        } catch (Exception e) {
            log.warn("Cannot parse relation extraction: {}", e.getMessage());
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