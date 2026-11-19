package org.skylark.bluewhale.infrastructure;

import org.skylark.bluewhale.domain.port.RuleEvaluator;
import org.skylark.bluewhale.domain.rule.FactSet;
import org.skylark.bluewhale.domain.rule.Rule;
import org.skylark.bluewhale.domain.rule.RuleResult;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.SimpleEvaluationContext;

import java.util.List;

public class SpelRuleEvaluator implements RuleEvaluator {

    private final ExpressionParser parser = new SpelExpressionParser();

    @Override
    public RuleResult evaluate(Rule rule, FactSet facts) {
        List<String> missing = facts.missing(rule.needs());
        if (!missing.isEmpty()) {
            return new RuleResult(rule.id(), false, List.of("missing facts: " + missing), rule.sourcePage());
        }
        try {
            SimpleEvaluationContext context = SimpleEvaluationContext.forReadOnlyDataBinding().build();
            facts.asMap().forEach(context::setVariable);
            Boolean triggered = parser.parseExpression(rule.conditionExpr()).getValue(context, Boolean.class);
            boolean fired = Boolean.TRUE.equals(triggered);
            List<String> evidence = fired
                    ? facts.asMap().entrySet().stream().map(entry -> entry.getKey() + "=" + entry.getValue()).toList()
                    : List.of();
            return new RuleResult(rule.id(), fired, evidence, rule.sourcePage());
        } catch (RuntimeException e) {
            return new RuleResult(rule.id(), false, List.of("evaluation error: " + e.getMessage()), rule.sourcePage());
        }
    }
}