package org.skylark.bluewhale.domain.port;

import org.skylark.bluewhale.domain.knowledge.RelationMention;

import java.util.List;

public interface RelationExtractionPort {

    List<RelationMention> extractRelations(String sourceText);
}