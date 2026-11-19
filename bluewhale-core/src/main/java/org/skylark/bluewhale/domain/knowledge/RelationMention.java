package org.skylark.bluewhale.domain.knowledge;

public record RelationMention(String fromName, String toName, String relationType, EvidenceSpan evidenceSpan) {

    public RelationMention {
        if (fromName == null || fromName.isBlank()) {
            throw new IllegalArgumentException("relation source name is required");
        }
        if (toName == null || toName.isBlank()) {
            throw new IllegalArgumentException("relation target name is required");
        }
        if (relationType == null || relationType.isBlank()) {
            throw new IllegalArgumentException("relation type is required");
        }
    }
}