package org.skylark.bluewhale.domain.ontology;

import org.junit.jupiter.api.Test;
import org.skylark.bluewhale.domain.knowledge.GateReport;
import org.skylark.bluewhale.domain.knowledge.KnowledgeValidationGate;
import org.skylark.bluewhale.domain.knowledge.ValidationOutcome;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OntologyShaclLiteTest {

    private static OntologySchema schema() {
        return new OntologySchema("1.0",
                List.of(new PropertyDef("cargo_weight", "number", List.of(), false),
                        new PropertyDef("qualification_level", "enum", List.of("qualified", "probation"), true)),
                List.of(new EntityType("Driver", null, List.of("cargo_weight")),
                        new EntityType("StrategicDriver", "Driver", List.of()),
                        new EntityType("Cargo", null, List.of()),
                        new EntityType("Vehicle", null, List.of())),
                List.of(new RelationType("MATCHES", "Driver", "Cargo", 1)));
    }

    @Test
    void subtypeWalksParentChain() {
        OntologySchema schema = schema();
        assertTrue(schema.isSubtypeOf("StrategicDriver", "Driver"));
        assertTrue(schema.isSubtypeOf("Driver", "Driver"));
        assertTrue(!schema.isSubtypeOf("Vehicle", "Driver"));
    }

    @Test
    void relationDomainMustReferenceDefinedEntityType() {
        assertThrows(IllegalArgumentException.class, () -> new OntologySchema("1.0", List.of(),
                List.of(new EntityType("Driver", null, List.of())),
                List.of(new RelationType("R", "Unknown", "Driver", null))));
    }

    @Test
    void entityTypeMustBeDefined() {
        KnowledgeValidationGate gate = new KnowledgeValidationGate(schema());
        assertTrue(gate.validateEntityType("Driver").isAccepted());
        assertEquals(ValidationOutcome.REJECT, gate.validateEntityType("Unknown").outcome());
    }

    @Test
    void relationRespectsDomainAndRangeWithSubtypes() {
        KnowledgeValidationGate gate = new KnowledgeValidationGate(schema());
        assertTrue(gate.validateRelation("MATCHES", "StrategicDriver", "Cargo").isAccepted());
        assertEquals(ValidationOutcome.REJECT,
                gate.validateRelation("MATCHES", "Vehicle", "Cargo").outcome());
        assertEquals(ValidationOutcome.REJECT,
                gate.validateRelation("MATCHES", "Driver", "Vehicle").outcome());
    }

    @Test
    void propertyValueMustMatchTypeAndClosedSet() {
        KnowledgeValidationGate gate = new KnowledgeValidationGate(schema());
        assertTrue(gate.validatePropertyValue("cargo_weight", "15000").isAccepted());
        assertEquals(ValidationOutcome.REJECT, gate.validatePropertyValue("cargo_weight", "abc").outcome());
        assertTrue(gate.validatePropertyValue("qualification_level", "qualified").isAccepted());
        assertEquals(ValidationOutcome.REJECT,
                gate.validatePropertyValue("qualification_level", "unknown").outcome());
    }
}