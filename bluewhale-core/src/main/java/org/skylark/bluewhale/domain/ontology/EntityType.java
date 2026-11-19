package org.skylark.bluewhale.domain.ontology;

import java.util.List;

public record EntityType(String id, String parent, List<String> properties) {

    public EntityType {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("entity type id is required");
        }
        properties = properties == null ? List.of() : List.copyOf(properties);
    }
}