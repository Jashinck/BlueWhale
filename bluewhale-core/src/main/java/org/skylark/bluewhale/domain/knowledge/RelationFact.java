package org.skylark.bluewhale.domain.knowledge;

import org.skylark.bluewhale.domain.context.UnitId;

import java.time.Instant;
import java.util.Objects;

public record RelationFact(
        UnitId id,
        UnitId fromEntity,
        UnitId toEntity,
        String relationType,
        Instant validFrom,
        Instant validTo,
        EvidenceSpan evidence,
        UnitId sourceUnitId
) {

    public RelationFact {
        Objects.requireNonNull(id, "relation fact id is required");
        Objects.requireNonNull(fromEntity, "relation source entity is required");
        Objects.requireNonNull(toEntity, "relation target entity is required");
        Objects.requireNonNull(validFrom, "relation validFrom is required");
        if (relationType == null || relationType.isBlank()) {
            throw new IllegalArgumentException("relation type is required");
        }
        if (validTo != null && validTo.isBefore(validFrom)) {
            throw new IllegalArgumentException("relation validTo must not be before validFrom");
        }
    }

    public boolean isEffectiveAt(Instant now) {
        return !validFrom.isAfter(now) && (validTo == null || validTo.isAfter(now));
    }
}