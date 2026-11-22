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
        Entity supplierA = resolve.resolve(new EntityMention("某某实业有限公司", "Material", List.of("供应商A"), null),
                SCOPE, UnitId.generate());
        Entity supplierB = resolve.resolve(new EntityMention("供应商A", "Material", List.of("供应商B"), null),
                SCOPE, UnitId.generate());

        assertEquals(supplierA.id(), supplierB.id());
        assertEquals(1, entityRepository.findAll().size());
        assertTrue(supplierB.matchesAlias("供应商B"));
        assertTrue(supplierB.matchesAlias("某某实业有限公司"));
    }

    @Test
    void distinctEntitiesAreNotMerged() {
        resolve.resolve(new EntityMention("甲供应商", "Material", List.of(), null), SCOPE, UnitId.generate());
        resolve.resolve(new EntityMention("乙供应商", "Material", List.of(), null), SCOPE, UnitId.generate());
        assertEquals(2, entityRepository.findAll().size());
    }

    @Test
    void differentTypeIsNotMergedEvenWithSameName() {
        resolve.resolve(new EntityMention("某某", "Material", List.of(), null), SCOPE, UnitId.generate());
        resolve.resolve(new EntityMention("某某", "Supplier", List.of(), null), SCOPE, UnitId.generate());
        assertEquals(2, entityRepository.findAll().size());
    }
}