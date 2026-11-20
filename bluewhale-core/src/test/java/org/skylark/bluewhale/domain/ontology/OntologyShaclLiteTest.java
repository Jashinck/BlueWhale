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
                List.of(new PropertyDef("claim_amount", "number", List.of(), false),
                        new PropertyDef("claim_status", "enum", List.of("normal", "breach"), true)),
                List.of(new EntityType("Request", null, List.of("claim_amount")),
                        new EntityType("LegalRequest", "Request", List.of()),
                        new EntityType("Item", null, List.of()),
                        new EntityType("Party", null, List.of())),
                List.of(new RelationType("REQUEST_HAS_ITEM", "Request", "Item", 1)));
    }

    @Test
    void subtypeWalksParentChain() {
        OntologySchema schema = schema();
        assertTrue(schema.isSubtypeOf("LegalRequest", "Request"));
        assertTrue(schema.isSubtypeOf("Request", "Request"));
        assertTrue(!schema.isSubtypeOf("Party", "Request"));
    }

    @Test
    void relationDomainMustReferenceDefinedEntityType() {
        assertThrows(IllegalArgumentException.class, () -> new OntologySchema("1.0", List.of(),
                List.of(new EntityType("Request", null, List.of())),
                List.of(new RelationType("R", "Unknown", "Request", null))));
    }

    @Test
    void entityTypeMustBeDefined() {
        KnowledgeValidationGate gate = new KnowledgeValidationGate(schema());
        assertTrue(gate.validateEntityType("Request").isAccepted());
        assertEquals(ValidationOutcome.REJECT, gate.validateEntityType("Unknown").outcome());
    }

    @Test
    void relationRespectsDomainAndRangeWithSubtypes() {
        KnowledgeValidationGate gate = new KnowledgeValidationGate(schema());
        assertTrue(gate.validateRelation("REQUEST_HAS_ITEM", "LegalRequest", "Item").isAccepted());
        assertEquals(ValidationOutcome.REJECT,
                gate.validateRelation("REQUEST_HAS_ITEM", "Party", "Item").outcome());
        assertEquals(ValidationOutcome.REJECT,
                gate.validateRelation("REQUEST_HAS_ITEM", "Request", "Party").outcome());
    }

    @Test
    void propertyValueMustMatchTypeAndClosedSet() {
        KnowledgeValidationGate gate = new KnowledgeValidationGate(schema());
        assertTrue(gate.validatePropertyValue("claim_amount", "15000").isAccepted());
        assertEquals(ValidationOutcome.REJECT, gate.validatePropertyValue("claim_amount", "abc").outcome());
        assertTrue(gate.validatePropertyValue("claim_status", "normal").isAccepted());
        assertEquals(ValidationOutcome.REJECT,
                gate.validatePropertyValue("claim_status", "unknown").outcome());
    }
}