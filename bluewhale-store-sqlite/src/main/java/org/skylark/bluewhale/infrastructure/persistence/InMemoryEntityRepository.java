package org.skylark.bluewhale.infrastructure.persistence;

import org.skylark.bluewhale.domain.context.Scope;
import org.skylark.bluewhale.domain.context.UnitId;
import org.skylark.bluewhale.domain.knowledge.Entity;
import org.skylark.bluewhale.domain.port.EntityRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
@ConditionalOnProperty(name = "bluewhale.store.mode", havingValue = "memory", matchIfMissing = true)
public class InMemoryEntityRepository implements EntityRepository {

    private final ConcurrentHashMap<UnitId, Entity> store = new ConcurrentHashMap<>();

    @Override
    public void save(Entity entity) {
        store.put(entity.id(), entity);
    }

    @Override
    public Optional<Entity> findById(UnitId id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Entity> findByScope(Scope scope) {
        return store.values().stream().filter(entity -> scope.canSee(entity.scope())).toList();
    }

    @Override
    public List<Entity> findByScopeAndType(Scope scope, String entityType) {
        return store.values().stream()
                .filter(entity -> scope.canSee(entity.scope()) && entity.entityType().equals(entityType))
                .toList();
    }

    @Override
    public List<Entity> findAll() {
        return List.copyOf(store.values());
    }
}