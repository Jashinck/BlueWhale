package org.skylark.bluewhale.application;

import org.skylark.bluewhale.domain.context.Scope;
import org.skylark.bluewhale.domain.rule.FactSet;
import org.skylark.bluewhale.domain.rule.RuleResult;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
public class EvaluateKnowledgeUseCase {

    private final ResolveByPropertyUseCase resolveByProperty;
    private final EvaluateRulesUseCase evaluateRules;

    public EvaluateKnowledgeUseCase(ResolveByPropertyUseCase resolveByProperty,
                                    EvaluateRulesUseCase evaluateRules) {
        this.resolveByProperty = resolveByProperty;
        this.evaluateRules = evaluateRules;
    }

    public List<RuleResult> evaluate(FactSet facts, Set<String> properties, Scope scope) {
        RuleGroup group = resolveByProperty.resolve(properties, scope);
        return evaluateRules.evaluateTriggered(group.rules(), facts);
    }
}