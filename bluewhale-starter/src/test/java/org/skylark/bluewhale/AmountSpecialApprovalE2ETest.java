package org.skylark.bluewhale;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.skylark.bluewhale.application.EvaluateKnowledgeUseCase;
import org.skylark.bluewhale.application.EvaluateRulesUseCase;
import org.skylark.bluewhale.application.ResolveByPropertyUseCase;
import org.skylark.bluewhale.domain.context.Scope;
import org.skylark.bluewhale.domain.context.UnitId;
import org.skylark.bluewhale.domain.knowledge.EvidenceGrade;
import org.skylark.bluewhale.domain.rule.FactSet;
import org.skylark.bluewhale.domain.rule.Rule;
import org.skylark.bluewhale.domain.rule.RuleAction;
import org.skylark.bluewhale.domain.rule.RuleResult;
import org.skylark.bluewhale.domain.rule.RuleState;
import org.skylark.bluewhale.infrastructure.SpelRuleEvaluator;
import org.skylark.bluewhale.infrastructure.persistence.InMemoryRuleRepository;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AmountSpecialApprovalE2ETest {

    private static final Scope SCOPE = Scope.of("acme", "ws-1", null, null, null, null);
    private static final Set<String> PROPS = Set.of("claim_amount", "baseline_amount");

    private EvaluateKnowledgeUseCase evaluateKnowledge;

    @BeforeEach
    void setUp() {
        InMemoryRuleRepository ruleRepository = new InMemoryRuleRepository();
        ruleRepository.save(new Rule(UnitId.generate(), "claim_amount",
                "#claim_amount > 2 * #baseline_amount", RuleAction.SPECIAL_APPROVAL, "HIGH",
                EvidenceGrade.SOURCE, List.of("claim_amount", "baseline_amount"), "v1",
                "amount_cap.md", RuleState.ACTIVE));
        SpelRuleEvaluator evaluator = new SpelRuleEvaluator();
        EvaluateRulesUseCase evaluateRules = new EvaluateRulesUseCase(evaluator);
        ResolveByPropertyUseCase resolveByProperty = new ResolveByPropertyUseCase(ruleRepository, () -> "rel-1");
        evaluateKnowledge = new EvaluateKnowledgeUseCase(resolveByProperty, evaluateRules);
    }

    @Test
    void amountOverTwoTimesBaselineTriggersSpecialApproval() {
        List<RuleResult> triggered = evaluateKnowledge.evaluate(
                FactSet.of(Map.of("claim_amount", 15000.0, "baseline_amount", 6000.0)), PROPS, SCOPE);
        assertEquals(1, triggered.size());
        assertTrue(triggered.get(0).triggered());
        assertEquals("amount_cap.md", triggered.get(0).citation());
    }

    @Test
    void amountWithinCapDoesNotTrigger() {
        List<RuleResult> triggered = evaluateKnowledge.evaluate(
                FactSet.of(Map.of("claim_amount", 10000.0, "baseline_amount", 6000.0)), PROPS, SCOPE);
        assertTrue(triggered.isEmpty());
    }
}