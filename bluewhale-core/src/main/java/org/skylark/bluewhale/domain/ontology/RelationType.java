package org.skylark.bluewhale.domain.ontology;

public record RelationType(String id, String domain, String range, Integer maxCardinality) {

    public RelationType {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("relation type id is required");
        }
        if (maxCardinality != null && maxCardinality < 0) {
            throw new IllegalArgumentException("max cardinality must not be negative");
        }
    }
}