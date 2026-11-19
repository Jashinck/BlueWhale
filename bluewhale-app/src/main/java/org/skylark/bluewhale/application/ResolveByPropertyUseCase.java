package org.skylark.bluewhale.application;

import org.skylark.bluewhale.domain.context.Scope;
import org.skylark.bluewhale.domain.context.UnitId;
import org.skylark.bluewhale.domain.port.ReleasePort;
import org.skylark.bluewhale.domain.port.RuleRepository;
import org.skylark.bluewhale.domain.rule.Rule;
import org.skylark.bluewhale.domain.rule.RuleState;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ResolveByPropertyUseCase {

    private final RuleRepository ruleRepository;
    private final ReleasePort releasePort;

    public ResolveByPropertyUseCase(RuleRepository ruleRepository, ReleasePort releasePort) {
        this.ruleRepository = ruleRepository;
        this.releasePort = releasePort;
    }

    public RuleGroup resolve(Set<String> properties, Scope scope) {
        Map<UnitId, Rule> merged = new LinkedHashMap<>();
        for (String property : properties) {
            for (Rule rule : ruleRepository.findByBindsProperty(property)) {
                if (rule.state() == RuleState.ACTIVE) {
                    merged.put(rule.id(), rule);
                }
            }
        }
        return new RuleGroup(releasePort.currentReleaseId(), List.copyOf(merged.values()));
    }
}