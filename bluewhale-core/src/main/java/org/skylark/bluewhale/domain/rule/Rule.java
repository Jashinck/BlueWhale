package org.skylark.bluewhale.domain.rule;

import org.skylark.bluewhale.domain.context.UnitId;
import org.skylark.bluewhale.domain.knowledge.EvidenceGrade;

import java.util.List;
import java.util.Objects;

public record Rule(
        UnitId id,
        String bindsProperty,
        String conditionExpr,
        RuleAction action,
        String severity,
        EvidenceGrade grade,
        List<String> needs,
        String version,
        String sourcePage,
        RuleState state
) {

    public Rule {
        Objects.requireNonNull(id, "rule id is required");
        Objects.requireNonNull(action, "rule action is required");
        Objects.requireNonNull(grade, "rule grade is required");
        Objects.requireNonNull(state, "rule state is required");
        if (bindsProperty == null || bindsProperty.isBlank()) {
            throw new IllegalArgumentException("rule bindsProperty is required");
        }
        if (conditionExpr == null || conditionExpr.isBlank()) {
            throw new IllegalArgumentException("rule condition expression is required");
        }
        needs = needs == null ? List.of() : List.copyOf(needs);
    }
}