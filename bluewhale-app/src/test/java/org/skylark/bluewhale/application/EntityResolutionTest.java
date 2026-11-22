package org.skylark.bluewhale.application;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.skylark.bluewhale.domain.context.Scope;
import org.skylark.bluewhale.domain.context.UnitId;
import org.skylark.bluewhale.domain.knowledge.Entity;
import org.skylark.bluewhale.domain.knowledge.EntityMention;
import org.skylark.bluewhale.infrastructure.persistence.InMemoryEntityRepository;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntityResolutionTest {

    private static final Instant NOW = Instant.parse("2026-11-20T08:00:00Z");
    private static final Scope SCOPE = Scope.of("acme", "ws-1", null, null, null, null);

    private InMemoryEntityRepository entityRepository;
    private ResolveEntitiesUseCase resolve;

    @BeforeEach
    void setUp() {
        entityRepository = new InMemoryEntityRepository();
        resolve = new ResolveEntitiesUseCase(entityRepository, () -> NOW);
    }

    @Test
    void crossDocumentMentionsResolveToSameEntity() {
        Entity supplierA = resolve.resolve(new EntityMention("某某物流有限公司", "Vehicle", List.of("司机A"), null),
                SCOPE, UnitId.generate());
        Entity supplierB = resolve.resolve(new EntityMention("司机A", "Vehicle", List.of("司机B"), null),
                SCOPE, UnitId.generate());

        assertEquals(supplierA.id(), supplierB.id());
        assertEquals(1, entityRepository.findAll().size());
        assertTrue(supplierB.matchesAlias("司机B"));
        assertTrue(supplierB.matchesAlias("某某物流有限公司"));
    }

    @Test
    void distinctEntitiesAreNotMerged() {
        resolve.resolve(new EntityMention("甲司机", "Vehicle", List.of(), null), SCOPE, UnitId.generate());
        resolve.resolve(new EntityMention("乙司机", "Vehicle", List.of(), null), SCOPE, UnitId.generate());
        assertEquals(2, entityRepository.findAll().size());
    }

    @Test
    void differentTypeIsNotMergedEvenWithSameName() {
        resolve.resolve(new EntityMention("某某", "Vehicle", List.of(), null), SCOPE, UnitId.generate());
        resolve.resolve(new EntityMention("某某", "Driver", List.of(), null), SCOPE, UnitId.generate());
        assertEquals(2, entityRepository.findAll().size());
    }
}