# P0 子任务详细设计（P0.3–P0.7）

承接 `ONTOLOGY-RULE-ENGINE-DESIGN.md`。P0.1（结构化 TBox + SHACL-lite）、P0.2（ABox 模型 + 仓储）已落地。本文细化剩余模块到可实现粒度。

包根：`org.skylark.bluewhale`。依赖方向：`rule`/`knowledge(ABox)` → `ontology` → `context` 内核。

---

## P0.3 实体抽取 + 跨文档消解

### 模型与端口
```java
// domain/knowledge
record EntityMention(String name, String entityType, List<String> aliases, EvidenceSpan evidenceSpan) {}
// domain/port
interface EntityExtractionPort { List<EntityMention> extractEntities(String sourceText); }
```
`EntityRepository` 增 `List<Entity> findByScopeAndType(Scope, String entityType)`（消解候选集）。

### 用例
```java
// application
ExtractEntitiesUseCase.extract(String sourceText, Scope scope, UnitId sourceUnitId) → List<Entity>
ResolveEntitiesUseCase.resolve(EntityMention mention, Scope scope, UnitId sourceUnitId) → Entity
```
**消解算法**（`ResolveEntitiesUseCase`，确定性优先）：
1. 候选 = `findByScopeAndType(scope, mention.entityType)`。
2. **规范名/别名精确匹配**：候选 `matchesAlias(mention.name)` 命中 → 归并（把 mention.name/aliases 并入候选 aliases，保存），返回候选。
3. **标识属性键匹配**（如统一社会信用代码）：mention 与候选共享某 identifying PropertyValue → 归并。P0 先做精确名/别名，属性键作细化。
4. 无命中 → 新建 Entity（canonicalName=mention.name，aliases=mention.aliases，provenanceUnitId=sourceUnitId）。
5. 歧义（多候选命中）→ 标记待人工复核（P0 暂取首个 + 记录冲突信号，细化接 P3）。
- 抽取适配器 `OpenAICompatEntityExtractionAdapter`（extract 模块，仿 ClaimExtraction）：LLM 返回 `{name, entityType, aliases[], quote}`，quote 定位 evidenceSpan；entityType 须 ∈ TBox（SHACL-lite 校验，非法丢弃）。

### 验收
主文档"主体A=某某科技"与关联文档"主体B=某某科技"归并到同一 Entity；别名集合并。

---

## P0.4 类型化关系抽取

### 模型与端口
```java
record RelationMention(String fromName, String toName, String relationType, EvidenceSpan evidenceSpan) {}
interface RelationExtractionPort { List<RelationMention> extractRelations(String sourceText); }
```
### 用例
```java
ExtractRelationsUseCase.extract(String sourceText, Scope scope, UnitId sourceUnitId) → List<RelationFact>
```
流程：LLM 抽 RelationMention → fromName/toName 经 P0.3 消解为 Entity id → **SHACL-lite 校验** `gate.validateRelation(relationType, fromEntity.entityType, toEntity.entityType)`（domain/range/子类）→ 通过则建 RelationFact（双时态 validFrom=now），拒绝则丢弃 + 信号。
- `OpenAICompatRelationExtractionAdapter`：LLM 返回 `{from, to, relationType, quote}`；relationType ∈ TBox。

### 验收
`REQUEST_HAS_ITEM(Request, Item)` 通过；`REQUEST_HAS_ITEM(Party, Item)` 因 domain 不符被拒。

---

## P0.5 Rule 模型 + 规则页治理 + SpEL 求值器（核心）

### 领域模型（domain/rule）
```java
enum RuleAction { SPECIAL_APPROVAL, RISK_FLAG, BLOCK, INFO }
enum RuleState { DRAFT, ACTIVE, DEPRECATED }
record Rule(UnitId id, String bindsProperty, String conditionExpr, RuleAction action,
            String severity, EvidenceGrade grade, List<String> needs, String version,
            String sourcePage, RuleState state) {}
record RuleResult(UnitId ruleId, boolean triggered, List<String> evidence, String citation) {}
```
`FactSet`：求值输入，propertyId→数值/字符串事实。
```java
public final class FactSet {
    private final Map<String, Object> facts;
    public static FactSet of(Map<String, Object> facts);
    public static FactSet fromPropertyValues(List<PropertyValue> values); // number 类型转 Double
    public Map<String, Object> asMap();
    public boolean containsAll(List<String> keys); // needs 校验
}
```

### 求值器（D3：SpEL 沙箱）
```java
interface RuleEvaluator { RuleResult evaluate(Rule rule, FactSet facts); }
// infrastructure/SpelRuleEvaluator
```
机制：
- `SimpleEvaluationContext.forReadOnlyDataBinding().build()`（禁类型引用/构造/反射，只读）。
- 每个 fact 设为 SpEL 变量：`context.setVariable("claim_amount", 15000.0)`。
- **conditionExpr 用 SpEL 变量语法**：`#claim_amount > 2 * #baseline_amount`。
- `parser.parseExpression(conditionExpr).getValue(context, Boolean.class)`。
- needs 不全 → `RuleResult(triggered=false, evidence=["missing facts: ..."])`（待核实，不误判）。
- 求值异常 → triggered=false + 记录原因（不抛断流程）。
- triggered → evidence=命中事实快照，citation=`sourcePage`（规则页溯源）。

### 仓储与治理
```java
interface RuleRepository { void save(Rule); Optional<Rule> findById(UnitId);
                           List<Rule> findByBindsProperty(String); List<Rule> findActive(); }
```
- 规则页 Wiki 真源 frontmatter：`bindsProperty / grade / needs / condition / action / severity`；经 ChangeRequest 治理编译成 Rule（复用 P1 wiki/compile 路径，P0 先支持直接 save + 治理接线作细化）。
- `EvaluateRulesUseCase.evaluate(List<Rule> rules, FactSet facts) → List<RuleResult>`（仅触发项可筛）。

### 验收
`#claim_amount > 2 * #baseline_amount`，facts{15000, 6000} → triggered；{10000, 6000} → 不触发；缺 baseline_amount → 待核实不触发。

---

## P0.6 by=PROPERTY_SET 取规则组

```java
// application
ResolveByPropertyUseCase.resolve(Set<String> properties, Scope scope) → RuleGroup
record RuleGroup(String releaseId, List<Rule> rules) {}
```
- `RuleRepository.findByBindsProperty` 对每个 property 取规则，合并去重，仅 ACTIVE。
- **绕意图门控与融合**（确定性取规则）；带 releaseId（ReleasePort）。
- REST：`POST /api/knowledge/rules/by-property`。

### 验收
props={claim_amount} → 返回 amount_cap 规则；无关属性 → 空。

---

## P0.7 端到端：申报金额审批 + 回归门

流程：
```
抽取 PropertyValue(claim_amount=15000, baseline_amount=6000, entity=Request)
  → FactSet.fromPropertyValues
  → ResolveByPropertyUseCase({claim_amount, baseline_amount}) → amount_cap 规则
  → EvaluateRulesUseCase → triggered(SPECIAL_APPROVAL)
  → 审批项清单（citation=amount_cap.md + 事实证据）
```
回归用例（进 RegressionUseCase 缺陷集）：
- `{claim_amount:15000, baseline_amount:6000}` → 审批触发。
- `{claim_amount:10000, baseline_amount:6000}` → 不触发。
REST：`POST /api/knowledge/evaluate`（body: facts + scope）→ 触发规则清单。

---

## 表增量（SQLite，均带 provenance/evidence）

```sql
CREATE TABLE bw_entity (id TEXT PRIMARY KEY, tenant TEXT, scope_path TEXT,
  entity_type TEXT, canonical_name TEXT, aliases TEXT, provenance_unit_id TEXT, created_at TIMESTAMP);
CREATE TABLE bw_property_value (id TEXT PRIMARY KEY, entity_id TEXT, property_id TEXT,
  value TEXT, grade TEXT, evidence_source TEXT, span_start INTEGER, span_end INTEGER, source_unit_id TEXT);
CREATE TABLE bw_relation_fact (id TEXT PRIMARY KEY, from_entity TEXT, to_entity TEXT,
  relation_type TEXT, valid_from TIMESTAMP, valid_to TIMESTAMP, evidence_source TEXT,
  span_start INTEGER, span_end INTEGER, source_unit_id TEXT);
CREATE TABLE bw_rule (id TEXT PRIMARY KEY, binds_property TEXT, condition_expr TEXT,
  action TEXT, severity TEXT, grade TEXT, needs TEXT, version TEXT, source_page TEXT, state TEXT);
```
P0 先内存仓储（与现有模式一致），JDBC 适配列入持久化 TODO。

## 编码顺序与测试
P0.5（rule+SpEL，独立可测）→ P0.6（by-property）→ P0.3（实体消解）→ P0.4（关系）→ P0.7（端到端+回归）。每步全量 `clean test` 绿；SpEL/消解/SHACL-lite/端到端各有单测。