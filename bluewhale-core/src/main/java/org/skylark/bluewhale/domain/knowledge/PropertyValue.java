package org.skylark.bluewhale.domain.knowledge;

import org.skylark.bluewhale.domain.context.UnitId;

import java.util.Objects;

public record PropertyValue(
        UnitId id,
        UnitId entityId,
        String propertyId,
        String value,
        EvidenceGrade grade,
        EvidenceSpan evidenceSpan,
        UnitId sourceUnitId
) {

    public PropertyValue {
        Objects.requireNonNull(id, "property value id is required");
        Objects.requireNonNull(entityId, "property value entity is required");
        Objects.requireNonNull(grade, "property value grade is required");
        if (propertyId == null || propertyId.isBlank()) {
            throw new IllegalArgumentException("property id is required");
        }
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("property value is required");
        }
        if (grade.isEvidenceSpanRequired() && evidenceSpan == null) {
            throw new IllegalArgumentException("grade " + grade + " requires an evidence span");
        }
    }
}