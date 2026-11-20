package org.skylark.bluewhale.infrastructure;

import org.junit.jupiter.api.Test;
import org.skylark.bluewhale.domain.context.UnitId;
import org.skylark.bluewhale.domain.knowledge.EvidenceGrade;
import org.skylark.bluewhale.domain.rule.FactSet;
import org.skylark.bluewhale.domain.rule.Rule;
import org.skylark.bluewhale.domain.rule.RuleAction;
import org.skylark.bluewhale.domain.rule.RuleResult;
import org.skylark.bluewhale.domain.rule.RuleState;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpelRuleEvaluatorTest {

    private final SpelRuleEvaluator evaluator = new SpelRuleEvaluator();

    private static Rule amountRule() {
        return new Rule(UnitId.generate(), "claim_amount", "#claim_amount > 2 * #baseline_amount",
                RuleAction.SPECIAL_APPROVAL, "HIGH", EvidenceGrade.SOURCE,
                List.of("claim_amount", "baseline_amount"), "v1", "amount_cap.md", RuleState.ACTIVE);
    }

    @Test
    void triggersWhenDepositExceedsTwoMonthsRent() {
        RuleResult result = evaluator.evaluate(amountRule(),
                FactSet.of(Map.of("claim_amount", 15000.0, "baseline_amount", 6000.0)));
        assertTrue(result.triggered());
        assertFalse(result.evidence().isEmpty());
    }

    @Test
    void doesNotTriggerWithinCap() {
        RuleResult result = evaluator.evaluate(amountRule(),
                FactSet.of(Map.of("claim_amount", 10000.0, "baseline_amount", 6000.0)));
        assertFalse(result.triggered());
    }

    @Test
    void missingRequiredFactIsNotTriggered() {
        RuleResult result = evaluator.evaluate(amountRule(),
                FactSet.of(Map.of("claim_amount", 15000.0)));
        assertFalse(result.triggered());
        assertTrue(result.evidence().get(0).contains("missing facts"));
    }

    @Test
    void invalidExpressionDoesNotThrow() {
        Rule bad = new Rule(UnitId.generate(), "p", "#nope ???", RuleAction.INFO, "LOW",
                EvidenceGrade.SOURCE, List.of(), "v1", "bad.md", RuleState.ACTIVE);
        RuleResult result = evaluator.evaluate(bad, FactSet.of(Map.of()));
        assertFalse(result.triggered());
    }
}