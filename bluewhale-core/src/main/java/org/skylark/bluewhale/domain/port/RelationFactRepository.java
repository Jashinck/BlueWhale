package org.skylark.bluewhale.domain.port;

import org.skylark.bluewhale.domain.context.UnitId;
import org.skylark.bluewhale.domain.knowledge.RelationFact;

import java.util.List;

public interface RelationFactRepository {

    void save(RelationFact fact);

    List<RelationFact> findByFrom(UnitId fromEntity);

    List<RelationFact> findByTo(UnitId toEntity);
}