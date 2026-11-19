package org.skylark.bluewhale.domain.port;

import org.skylark.bluewhale.domain.context.UnitId;
import org.skylark.bluewhale.domain.rule.Rule;

import java.util.List;
import java.util.Optional;

public interface RuleRepository {

    void save(Rule rule);

    Optional<Rule> findById(UnitId id);

    List<Rule> findByBindsProperty(String bindsProperty);

    List<Rule> findActive();
}