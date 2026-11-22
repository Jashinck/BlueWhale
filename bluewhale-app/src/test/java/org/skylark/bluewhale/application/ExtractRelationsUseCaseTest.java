package org.skylark.bluewhale.application;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.skylark.bluewhale.domain.context.Scope;
import org.skylark.bluewhale.domain.context.UnitId;
import org.skylark.bluewhale.domain.knowledge.Entity;
import org.skylark.bluewhale.domain.knowledge.RelationFact;
import org.skylark.bluewhale.domain.knowledge.RelationMention;
import org.skylark.bluewhale.domain.ontology.EntityType;
import org.skylark.bluewhale.domain.ontology.OntologySchema;
import org.skylark.bluewhale.domain.ontology.RelationType;
import org.skylark.bluewhale.domain.port.RelationExtractionPort;
import org.skylark.bluewhale.infrastructure.persistence.InMemoryEntityRepository;
import org.skylark.bluewhale.infrastructure.persistence.InMemoryRelationFactRepository;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExtractRelationsUseCaseTest {

    private static final Instant NOW = Instant.parse("2026-11-20T08:00:00Z");
    private static final Scope SCOPE = Scope.of("acme", "ws-1", null, null, null, null);
    private static final OntologySchema ONTOLOGY = new OntologySchema("1.0", List.of(),
            List.of(new EntityType("Supplier", null, List.of()),
                    new EntityType("Product", null, List.of()),
                    new EntityType("Material", null, List.of())),
            List.of(new RelationType("SUPPLIES", "Supplier", "Product", 1)));

    private InMemoryRelationFactRepository relationRepository;
    private ExtractRelationsUseCase extract;

    @BeforeEach
    void setUp() {
        InMemoryEntityRepository entityRepository = new InMemoryEntityRepository();
        entityRepository.save(new Entity(UnitId.generate(), SCOPE, "Supplier", "供应商A", List.of(), null, NOW));
        entityRepository.save(new Entity(UnitId.generate(), SCOPE, "Product", "商品D", List.of(), null, NOW));
        entityRepository.save(new Entity(UnitId.generate(), SCOPE, "Material", "供应商P", List.of(), null, NOW));
        relationRepository = new InMemoryRelationFactRepository();
        RelationExtractionPort port = text -> List.of(
                new RelationMention("供应商A", "商品D", "SUPPLIES", null),
                new RelationMention("供应商P", "商品D", "SUPPLIES", null));
        extract = new ExtractRelationsUseCase(port, entityRepository, relationRepository, () -> ONTOLOGY, () -> NOW);
    }

    @Test
    void validRelationCreatedAndDomainMismatchRejected() {
        List<RelationFact> facts = extract.extract("source text", SCOPE, UnitId.generate());
        assertEquals(1, facts.size());
        assertEquals("SUPPLIES", facts.get(0).relationType());
        assertEquals(1, relationRepository.findByFrom(facts.get(0).fromEntity()).size());
    }
}