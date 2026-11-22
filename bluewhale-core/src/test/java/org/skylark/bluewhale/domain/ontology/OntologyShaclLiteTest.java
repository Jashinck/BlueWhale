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
                List.of(new PropertyDef("unit_price", "number", List.of(), false),
                        new PropertyDef("qualification_level", "enum", List.of("qualified", "probation"), true)),
                List.of(new EntityType("Supplier", null, List.of("unit_price")),
                        new EntityType("StrategicSupplier", "Supplier", List.of()),
                        new EntityType("Product", null, List.of()),
                        new EntityType("Material", null, List.of())),
                List.of(new RelationType("SUPPLIES", "Supplier", "Product", 1)));
    }

    @Test
    void subtypeWalksParentChain() {
        OntologySchema schema = schema();
        assertTrue(schema.isSubtypeOf("StrategicSupplier", "Supplier"));
        assertTrue(schema.isSubtypeOf("Supplier", "Supplier"));
        assertTrue(!schema.isSubtypeOf("Material", "Supplier"));
    }

    @Test
    void relationDomainMustReferenceDefinedEntityType() {
        assertThrows(IllegalArgumentException.class, () -> new OntologySchema("1.0", List.of(),
                List.of(new EntityType("Supplier", null, List.of())),
                List.of(new RelationType("R", "Unknown", "Supplier", null))));
    }

    @Test
    void entityTypeMustBeDefined() {
        KnowledgeValidationGate gate = new KnowledgeValidationGate(schema());
        assertTrue(gate.validateEntityType("Supplier").isAccepted());
        assertEquals(ValidationOutcome.REJECT, gate.validateEntityType("Unknown").outcome());
    }

    @Test
    void relationRespectsDomainAndRangeWithSubtypes() {
        KnowledgeValidationGate gate = new KnowledgeValidationGate(schema());
        assertTrue(gate.validateRelation("SUPPLIES", "StrategicSupplier", "Product").isAccepted());
        assertEquals(ValidationOutcome.REJECT,
                gate.validateRelation("SUPPLIES", "Material", "Product").outcome());
        assertEquals(ValidationOutcome.REJECT,
                gate.validateRelation("SUPPLIES", "Supplier", "Material").outcome());
    }

    @Test
    void propertyValueMustMatchTypeAndClosedSet() {
        KnowledgeValidationGate gate = new KnowledgeValidationGate(schema());
        assertTrue(gate.validatePropertyValue("unit_price", "15000").isAccepted());
        assertEquals(ValidationOutcome.REJECT, gate.validatePropertyValue("unit_price", "abc").outcome());
        assertTrue(gate.validatePropertyValue("qualification_level", "qualified").isAccepted());
        assertEquals(ValidationOutcome.REJECT,
                gate.validatePropertyValue("qualification_level", "unknown").outcome());
    }
}