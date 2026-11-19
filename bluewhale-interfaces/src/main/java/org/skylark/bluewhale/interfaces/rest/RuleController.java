package org.skylark.bluewhale.interfaces.rest;

import org.skylark.bluewhale.application.EvaluateKnowledgeUseCase;
import org.skylark.bluewhale.application.ResolveByPropertyUseCase;
import org.skylark.bluewhale.application.RuleGroup;
import org.skylark.bluewhale.domain.context.Scope;
import org.skylark.bluewhale.domain.rule.FactSet;
import org.skylark.bluewhale.domain.rule.Rule;
import org.skylark.bluewhale.domain.rule.RuleResult;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/knowledge")
public class RuleController {

    private final ResolveByPropertyUseCase resolveByProperty;
    private final EvaluateKnowledgeUseCase evaluateKnowledge;

    public RuleController(ResolveByPropertyUseCase resolveByProperty,
                          EvaluateKnowledgeUseCase evaluateKnowledge) {
        this.resolveByProperty = resolveByProperty;
        this.evaluateKnowledge = evaluateKnowledge;
    }

    @PostMapping("/rules/by-property")
    public ResponseEntity<RuleGroupResponse> byProperty(@RequestBody ByPropertyRequest request) {
        RuleGroup group = resolveByProperty.resolve(request.properties(), scope(request));
        return ResponseEntity.ok(new RuleGroupResponse(group.releaseId(),
                group.rules().stream().map(RuleController::toView).toList()));
    }

    @PostMapping("/evaluate")
    public ResponseEntity<List<RuleResultView>> evaluate(@RequestBody EvaluateRequest request) {
        List<RuleResult> results = evaluateKnowledge.evaluate(
                FactSet.of(request.facts()), request.properties(), scope(request));
        return ResponseEntity.ok(results.stream()
                .map(result -> new RuleResultView(result.ruleId().toString(), result.triggered(),
                        result.evidence(), result.citation()))
                .toList());
    }

    private static Scope scope(ByPropertyRequest request) {
        return Scope.of(request.tenant(), request.workspace(), request.project(),
                request.agentId(), request.userId(), request.sessionId());
    }

    private static Scope scope(EvaluateRequest request) {
        return Scope.of(request.tenant(), request.workspace(), request.project(),
                request.agentId(), request.userId(), request.sessionId());
    }

    private static RuleView toView(Rule rule) {
        return new RuleView(rule.id().toString(), rule.bindsProperty(), rule.conditionExpr(),
                rule.action().name(), rule.severity(), rule.sourcePage());
    }

    public record ByPropertyRequest(Set<String> properties, String tenant, String workspace,
                                    String project, String agentId, String userId, String sessionId) {
    }

    public record EvaluateRequest(Map<String, Object> facts, Set<String> properties, String tenant,
                                  String workspace, String project, String agentId, String userId,
                                  String sessionId) {
    }

    public record RuleGroupResponse(String releaseId, List<RuleView> rules) {
    }

    public record RuleView(String id, String bindsProperty, String conditionExpr, String action,
                           String severity, String sourcePage) {
    }

    public record RuleResultView(String ruleId, boolean triggered, List<String> evidence, String citation) {
    }
}