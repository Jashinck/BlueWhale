package org.skylark.bluewhale.infrastructure;

import org.junit.jupiter.api.Test;
import org.skylark.bluewhale.domain.ontology.OntologySchema;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class YamlOntologyAdapterTest {

    private static final String YAML = """
            ontologyVersion: "1.0"
            properties:
              - id: qualification_level
                type: enum
                values: [qualified, probation, suspended]
                bindsRequired: true
            entityTypes:
              - id: Supplier
              - id: Product
            relationTypes:
              - id: SUPPLIES
                domain: Supplier
                range: Product
            """;

    @Test
    void parsesYamlIntoSchema() {
        OntologySchema schema = YamlOntologyAdapter.parse(
                new ByteArrayInputStream(YAML.getBytes(StandardCharsets.UTF_8)));
        assertEquals("1.0", schema.version());
        assertTrue(schema.hasProperty("qualification_level"));
        assertTrue(schema.isAllowedValue("qualification_level", "probation"));
        assertEquals(1, schema.requiredBindProperties().size());
    }

    @Test
    void loadsDefaultResource() {
        OntologySchema schema = new YamlOntologyAdapter("ontology/default.yaml").load();
        assertTrue(schema.hasProperty("qualification_level"));
        assertTrue(schema.hasProperty("min_credit_score"));
    }

    @Test
    void missingResourceFailsFast() {
        assertThrows(IllegalStateException.class, () -> new YamlOntologyAdapter("ontology/absent.yaml"));
    }

    @Test
    void duplicatePropertyFailsFast() {
        String bad = """
                ontologyVersion: "1.0"
                properties:
                  - id: qualification_level
                    type: enum
                    values: [qualified]
                    bindsRequired: true
                  - id: qualification_level
                    type: string
                """;
        assertThrows(IllegalArgumentException.class, () -> YamlOntologyAdapter.parse(
                new ByteArrayInputStream(bad.getBytes(StandardCharsets.UTF_8))));
    }
}