package org.skylark.bluewhale.domain.knowledge;

import java.util.List;

public record EntityMention(String name, String entityType, List<String> aliases, EvidenceSpan evidenceSpan) {

    public EntityMention {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("entity mention name is required");
        }
        if (entityType == null || entityType.isBlank()) {
            throw new IllegalArgumentException("entity mention type is required");
        }
        aliases = aliases == null ? List.of() : List.copyOf(aliases);
    }
}