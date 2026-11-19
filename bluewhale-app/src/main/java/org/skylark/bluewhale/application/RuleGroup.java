package org.skylark.bluewhale.application;

import org.skylark.bluewhale.domain.rule.Rule;

import java.util.List;

public record RuleGroup(String releaseId, List<Rule> rules) {

    public RuleGroup {
        rules = rules == null ? List.of() : List.copyOf(rules);
    }
}