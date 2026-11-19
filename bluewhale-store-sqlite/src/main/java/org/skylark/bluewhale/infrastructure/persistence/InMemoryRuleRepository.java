package org.skylark.bluewhale.infrastructure.persistence;

import org.skylark.bluewhale.domain.context.UnitId;
import org.skylark.bluewhale.domain.rule.Rule;
import org.skylark.bluewhale.domain.rule.RuleState;
import org.skylark.bluewhale.domain.port.RuleRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
@ConditionalOnProperty(name = "bluewhale.store.mode", havingValue = "memory", matchIfMissing = true)
public class InMemoryRuleRepository implements RuleRepository {

    private final ConcurrentHashMap<UnitId, Rule> store = new ConcurrentHashMap<>();

    @Override
    public void save(Rule rule) {
        store.put(rule.id(), rule);
    }

    @Override
    public Optional<Rule> findById(UnitId id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Rule> findByBindsProperty(String bindsProperty) {
        return store.values().stream().filter(rule -> rule.bindsProperty().equals(bindsProperty)).toList();
    }

    @Override
    public List<Rule> findActive() {
        return store.values().stream().filter(rule -> rule.state() == RuleState.ACTIVE).toList();
    }
}