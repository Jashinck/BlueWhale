package org.skylark.bluewhale.domain.port;

import org.skylark.bluewhale.domain.rule.FactSet;
import org.skylark.bluewhale.domain.rule.Rule;
import org.skylark.bluewhale.domain.rule.RuleResult;

public interface RuleEvaluator {

    RuleResult evaluate(Rule rule, FactSet facts);
}