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
                List.of(new PropertyDef("deposit_amount", "number", List.of(), false),
                        new PropertyDef("deposit_refund_condition", "enum", List.of("normal", "breach"), true)),
                List.of(new EntityType("Contract", null, List.of("deposit_amount")),
                        new EntityType("LegalContract", "Contract", List.of()),
                        new EntityType("Deposit", null, List.of()),
                        new EntityType("Party", null, List.of())),
                List.of(new RelationType("LEASE_HAS_DEPOSIT", "Contract", "Deposit", 1)));
    }

    @Test
    void subtypeWalksParentChain() {
        OntologySchema schema = schema();
        assertTrue(schema.isSubtypeOf("LegalContract", "Contract"));
        assertTrue(schema.isSubtypeOf("Contract", "Contract"));
        assertTrue(!schema.isSubtypeOf("Party", "Contract"));
    }

    @Test
    void relationDomainMustReferenceDefinedEntityType() {
        assertThrows(IllegalArgumentException.class, () -> new OntologySchema("1.0", List.of(),
                List.of(new EntityType("Contract", null, List.of())),
                List.of(new RelationType("R", "Unknown", "Contract", null))));
    }

    @Test
    void entityTypeMustBeDefined() {
        KnowledgeValidationGate gate = new KnowledgeValidationGate(schema());
        assertTrue(gate.validateEntityType("Contract").isAccepted());
        assertEquals(ValidationOutcome.REJECT, gate.validateEntityType("Unknown").outcome());
    }

    @Test
    void relationRespectsDomainAndRangeWithSubtypes() {
        KnowledgeValidationGate gate = new KnowledgeValidationGate(schema());
        assertTrue(gate.validateRelation("LEASE_HAS_DEPOSIT", "LegalContract", "Deposit").isAccepted());
        assertEquals(ValidationOutcome.REJECT,
                gate.validateRelation("LEASE_HAS_DEPOSIT", "Party", "Deposit").outcome());
        assertEquals(ValidationOutcome.REJECT,
                gate.validateRelation("LEASE_HAS_DEPOSIT", "Contract", "Party").outcome());
    }

    @Test
    void propertyValueMustMatchTypeAndClosedSet() {
        KnowledgeValidationGate gate = new KnowledgeValidationGate(schema());
        assertTrue(gate.validatePropertyValue("deposit_amount", "15000").isAccepted());
        assertEquals(ValidationOutcome.REJECT, gate.validatePropertyValue("deposit_amount", "abc").outcome());
        assertTrue(gate.validatePropertyValue("deposit_refund_condition", "normal").isAccepted());
        assertEquals(ValidationOutcome.REJECT,
                gate.validatePropertyValue("deposit_refund_condition", "unknown").outcome());
    }
}