package org.skylark.bluewhale.application;

import org.skylark.bluewhale.domain.context.Scope;
import org.skylark.bluewhale.domain.context.UnitId;
import org.skylark.bluewhale.domain.knowledge.Entity;
import org.skylark.bluewhale.domain.knowledge.EntityMention;
import org.skylark.bluewhale.domain.port.ClockPort;
import org.skylark.bluewhale.domain.port.EntityRepository;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class ResolveEntitiesUseCase {

    private final EntityRepository entityRepository;
    private final ClockPort clock;

    public ResolveEntitiesUseCase(EntityRepository entityRepository, ClockPort clock) {
        this.entityRepository = entityRepository;
        this.clock = clock;
    }

    public Entity resolve(EntityMention mention, Scope scope, UnitId sourceUnitId) {
        List<Entity> candidates = entityRepository.findByScopeAndType(scope, mention.entityType());
        for (Entity candidate : candidates) {
            if (matches(candidate, mention)) {
                return mergeAliases(candidate, mention);
            }
        }
        Entity entity = new Entity(UnitId.generate(), scope, mention.entityType(), mention.name(),
                mention.aliases(), sourceUnitId, clock.now());
        entityRepository.save(entity);
        return entity;
    }

    private static boolean matches(Entity candidate, EntityMention mention) {
        if (candidate.matchesAlias(mention.name())) {
            return true;
        }
        return mention.aliases().stream().anyMatch(candidate::matchesAlias);
    }

    private Entity mergeAliases(Entity candidate, EntityMention mention) {
        Set<String> aliases = new LinkedHashSet<>(candidate.aliases());
        aliases.add(mention.name());
        aliases.addAll(mention.aliases());
        aliases.remove(candidate.canonicalName());
        Entity merged = new Entity(candidate.id(), candidate.scope(), candidate.entityType(),
                candidate.canonicalName(), List.copyOf(aliases), candidate.provenanceUnitId(),
                candidate.createdAt());
        entityRepository.save(merged);
        return merged;
    }
}