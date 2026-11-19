package org.skylark.bluewhale.domain.rule;

import org.skylark.bluewhale.domain.context.UnitId;

import java.util.List;

public record RuleResult(UnitId ruleId, boolean triggered, List<String> evidence, String citation) {

    public RuleResult {
        evidence = evidence == null ? List.of() : List.copyOf(evidence);
    }
}