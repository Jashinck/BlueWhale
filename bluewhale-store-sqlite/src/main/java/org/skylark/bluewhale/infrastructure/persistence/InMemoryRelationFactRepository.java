package org.skylark.bluewhale.infrastructure.persistence;

import org.skylark.bluewhale.domain.context.UnitId;
import org.skylark.bluewhale.domain.knowledge.RelationFact;
import org.skylark.bluewhale.domain.port.RelationFactRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Repository
@ConditionalOnProperty(name = "bluewhale.store.mode", havingValue = "memory", matchIfMissing = true)
public class InMemoryRelationFactRepository implements RelationFactRepository {

    private final CopyOnWriteArrayList<RelationFact> store = new CopyOnWriteArrayList<>();

    @Override
    public void save(RelationFact fact) {
        store.add(fact);
    }

    @Override
    public List<RelationFact> findByFrom(UnitId fromEntity) {
        return store.stream().filter(fact -> fact.fromEntity().equals(fromEntity)).toList();
    }

    @Override
    public List<RelationFact> findByTo(UnitId toEntity) {
        return store.stream().filter(fact -> fact.toEntity().equals(toEntity)).toList();
    }
}