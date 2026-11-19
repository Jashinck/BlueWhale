package org.skylark.bluewhale.domain.port;

import org.skylark.bluewhale.domain.knowledge.EntityMention;

import java.util.List;

public interface EntityExtractionPort {

    List<EntityMention> extractEntities(String sourceText);
}