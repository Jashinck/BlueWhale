package org.skylark.bluewhale.domain.knowledge;

import org.junit.jupiter.api.Test;
import org.skylark.bluewhale.domain.context.Scope;
import org.skylark.bluewhale.domain.context.UnitId;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ABoxModelTest {

    private static final Instant NOW = Instant.parse("2026-11-19T08:00:00Z");
    private static final Scope SCOPE = Scope.agent("acme", "agent-1");

    @Test
    void entityMatchesCanonicalNameAndAliases() {
        Entity entity = new Entity(UnitId.generate(), SCOPE, "Vehicle", "某某物流有限公司",
                List.of("司机A", "司机B"), null, NOW);
        assertTrue(entity.matchesAlias("某某物流有限公司"));
        assertTrue(entity.matchesAlias("司机A"));
        assertFalse(entity.matchesAlias("无关公司"));
    }

    @Test
    void entityRequiresCanonicalName() {
        assertThrows(IllegalArgumentException.class, () ->
                new Entity(UnitId.generate(), SCOPE, "Vehicle", " ", List.of(), null, NOW));
    }

    @Test
    void sourcePropertyValueRequiresEvidenceSpan() {
        assertThrows(IllegalArgumentException.class, () -> new PropertyValue(UnitId.generate(),
                UnitId.generate(), "cargo_weight", "15000", EvidenceGrade.SOURCE, null, null));
    }

    @Test
    void relationFactIsBiTemporal() {
        RelationFact fact = new RelationFact(UnitId.generate(), UnitId.generate(), UnitId.generate(),
                "MATCHES", NOW.minusSeconds(60), NOW.plusSeconds(60), null, null);
        assertTrue(fact.isEffectiveAt(NOW));
        assertFalse(fact.isEffectiveAt(NOW.plusSeconds(120)));
    }

    @Test
    void relationFactRejectsInvalidTimeRange() {
        assertThrows(IllegalArgumentException.class, () -> new RelationFact(UnitId.generate(),
                UnitId.generate(), UnitId.generate(), "R", NOW, NOW.minusSeconds(60), null, null));
    }
}