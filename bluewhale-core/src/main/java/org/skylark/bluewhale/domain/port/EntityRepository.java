package org.skylark.bluewhale.domain.port;

import org.skylark.bluewhale.domain.context.Scope;
import org.skylark.bluewhale.domain.context.UnitId;
import org.skylark.bluewhale.domain.knowledge.Entity;

import java.util.List;
import java.util.Optional;

public interface EntityRepository {

    void save(Entity entity);

    Optional<Entity> findById(UnitId id);

    List<Entity> findByScope(Scope scope);

    List<Entity> findByScopeAndType(Scope scope, String entityType);

    List<Entity> findAll();
}