package org.skylark.bluewhale.application;

import org.skylark.bluewhale.domain.port.RuleEvaluator;
import org.skylark.bluewhale.domain.rule.FactSet;
import org.skylark.bluewhale.domain.rule.Rule;
import org.skylark.bluewhale.domain.rule.RuleResult;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EvaluateRulesUseCase {

    private final RuleEvaluator evaluator;

    public EvaluateRulesUseCase(RuleEvaluator evaluator) {
        this.evaluator = evaluator;
    }

    public List<RuleResult> evaluate(List<Rule> rules, FactSet facts) {
        return rules.stream().map(rule -> evaluator.evaluate(rule, facts)).toList();
    }

    public List<RuleResult> evaluateTriggered(List<Rule> rules, FactSet facts) {
        return evaluate(rules, facts).stream().filter(RuleResult::triggered).toList();
    }
}