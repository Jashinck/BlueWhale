package org.skylark.bluewhale.domain.knowledge;

import org.skylark.bluewhale.domain.context.Scope;
import org.skylark.bluewhale.domain.context.UnitId;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

public record Entity(
        UnitId id,
        Scope scope,
        String entityType,
        String canonicalName,
        List<String> aliases,
        UnitId provenanceUnitId,
        Instant createdAt
) {

    public Entity {
        Objects.requireNonNull(id, "entity id is required");
        Objects.requireNonNull(scope, "entity scope is required");
        Objects.requireNonNull(createdAt, "entity createdAt is required");
        if (entityType == null || entityType.isBlank()) {
            throw new IllegalArgumentException("entity type is required");
        }
        if (canonicalName == null || canonicalName.isBlank()) {
            throw new IllegalArgumentException("entity canonical name is required");
        }
        aliases = aliases == null ? List.of() : List.copyOf(aliases);
    }

    public boolean matchesAlias(String name) {
        return canonicalName.equals(name) || aliases.contains(name);
    }
}