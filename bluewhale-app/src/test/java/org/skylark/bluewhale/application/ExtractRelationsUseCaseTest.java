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
            List.of(new EntityType("Driver", null, List.of()),
                    new EntityType("Cargo", null, List.of()),
                    new EntityType("Vehicle", null, List.of())),
            List.of(new RelationType("MATCHES", "Driver", "Cargo", 1)));

    private InMemoryRelationFactRepository relationRepository;
    private ExtractRelationsUseCase extract;

    @BeforeEach
    void setUp() {
        InMemoryEntityRepository entityRepository = new InMemoryEntityRepository();
        entityRepository.save(new Entity(UnitId.generate(), SCOPE, "Driver", "司机A", List.of(), null, NOW));
        entityRepository.save(new Entity(UnitId.generate(), SCOPE, "Cargo", "货源D", List.of(), null, NOW));
        entityRepository.save(new Entity(UnitId.generate(), SCOPE, "Vehicle", "车辆P", List.of(), null, NOW));
        relationRepository = new InMemoryRelationFactRepository();
        RelationExtractionPort port = text -> List.of(
                new RelationMention("司机A", "货源D", "MATCHES", null),
                new RelationMention("车辆P", "货源D", "MATCHES", null));
        extract = new ExtractRelationsUseCase(port, entityRepository, relationRepository, () -> ONTOLOGY, () -> NOW);
    }

    @Test
    void validRelationCreatedAndDomainMismatchRejected() {
        List<RelationFact> facts = extract.extract("source text", SCOPE, UnitId.generate());
        assertEquals(1, facts.size());
        assertEquals("MATCHES", facts.get(0).relationType());
        assertEquals(1, relationRepository.findByFrom(facts.get(0).fromEntity()).size());
    }
}