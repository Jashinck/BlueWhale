# BlueWhale 本体知识工程与规则引擎设计（P0）

本文把"实体 / 属性 / 关系 / 规则"四产物与规则引擎落地到 BlueWhale，是 `KNOWLEDGE-CONSTRUCTION-DESIGN.md`（构建自动化）与 `KNOWLEDGE-CLOSED-LOOP-DESIGN.md`（萃取闭环）之后的**语义推理层**设计。
适配场景：物流 / 司货双端撮合（示例：司机准入与超载撮合审批）。核心区分：**本体 = TBox（概念/关系/约束），≠ RAG 知识库**；RAG 负责文档检索，本体负责统一语义、可审计推理、跨文档对齐。

> 现状锚点：`domain/ontology`（`OntologySchema`/`PropertyDef`，YAML 启动校验）、`binds_property` 硬门、`KnowledgeValidationGate`、`UnitEdge`（双时态）、`ContextUnit`、`KnowledgeWorkflowEngine`、P3 萃取闭环已落地。
> 缺口：无实体模型、无类型化关系实例、无规则模型与规则引擎、`entityTypes/relationTypes` 为扁平字符串、`by=PROPERTY_SET` 未实现。

---

## 0. 范式定位与决策记录

**范式A + SHACL-lite**：本体约束下沉到 Schema + 业务规则 + Prompt 上下文工程（范式A），借范式B 的"约束校验"层做确定性校验门（SHACL-lite），**不引入 OWL 推理机**。复杂多阶推理交给规则引擎 + 图遍历。

| # | 决策点 | 建议 | 理由 |
|---|---|---|---|
| D1 | 范式 | 范式A + SHACL-lite | 工程友好、性能可控、与 LLM 编排融合；拿约束校验收益避推理机代价 |
| D2 | ABox 实例层归属 | **独立分层**（Entity/PropertyValue/RelationFact），provenance 回链 ContextUnit | ContextUnit 是文档级，事实是实体级，粒度分离；支撑跨文档消解与规则求值 |
| D3 | 规则引擎选型 | **SpEL 起步**（SimpleEvaluationContext 只读沙箱）→ 需链式再上 easy-rules | 零新增依赖、Spring 原生；规则经治理非用户输入，沙箱可控 |
| D4 | 规则与本体边界 | TBox 声明约束概念 + binds_property；可执行条件在规则引擎 | 本体稳定、规则迭代，互不污染 |
| D5 | 关系载体 | 实体关系用 `bw_relation_fact`；单元血缘/关联仍用 `bw_unit_edge` | 实体级 vs 单元级，语义不同 |
| D6 | 本体演进 | LLM 归纳候选 → PROPOSED 人裁决 → ontologyVersion + SHADOW | 范式A 也需演进，不靠推理机 |

两条铁律继承：Wiki(md) 真源、一切写入经 ChangeRequest（规则页亦然）。

---

## 1. 四产物领域模型

### 1.1 属性 Property（已最强，补实例）
- TBox：`PropertyDef(id, type, values[], bindsRequired)` 已有。
- ABox：新增 `PropertyValue(entityId, propertyId, value, grade, evidenceSpan, sourceUnitId)`——属性值实例，带证据等级与原文定位。

### 1.2 实体 Entity（新建，ABox 核心）
```java
record Entity(UnitId id, Scope scope, String entityType, String canonicalName,
              List<String> aliases, UnitId provenanceUnitId, Instant createdAt) {}
```
- 规范实体 + 别名归并；`entityType` 受 TBox 约束。
- **跨文档对齐 = 实体消解/共指**：主文档与关联文档中的"司机A/司机B/某公司"归并到同一规范实体。消解策略：别名匹配 + 属性键（如统一社会信用代码）+ 嵌入相似 + 人审兜底。

### 1.3 关系 Relation（类型化实例）
```java
record RelationFact(UnitId id, UnitId fromEntity, UnitId toEntity, String relationType,
                    Instant validFrom, Instant validTo, EvidenceSpan evidence, UnitId sourceUnitId) {}
```
- TBox 的 `RelationType` 增 **domain/range/cardinality** 约束；实例须满足（SHACL-lite 校验）。
- 双时态（validFrom/validTo），与 `UnitEdge` 一致的时间旅行能力。

### 1.4 规则 Rule（新建，最大空白）
```java
record Rule(UnitId id, String bindsProperty, String conditionExpr, RuleAction action,
            String severity, EvidenceGrade grade, List<String> needs, String version,
            String sourcePage, RuleState state) {}
enum RuleAction { SPECIAL_APPROVAL, RISK_FLAG, BLOCK, INFO }   // 审批/风险/红线/提示
```
- `bindsProperty` 衔接 TBox；`conditionExpr` 是可执行谓词（如 `cargo_weight > 2 * vehicle_capacity`）。
- `needs` 声明判定所需事实（对接 `requiredFacts`/待核实契约）；`grade` 区分源文/专家（专家级规则不得自动改写）。
- 规则页存 Wiki 真源，经 ChangeRequest 治理，编译成 Rule。

---

## 2. TBox 本体层扩展（SHACL-lite）

`OntologySchema` 从扁平字符串升级为结构化：
```java
record EntityType(String id, String parent, List<String> properties) {}        // 子类层级
record RelationType(String id, String domain, String range, int maxCardinality) {} // domain/range/基数
// PropertyDef 已有
```
**SHACL-lite 校验门**（扩展 `KnowledgeValidationGate`，确定性、无推理机）：
- 属性闭集（已有）+ 属性值类型校验。
- 实体类型 ∈ TBox；关系实例满足 domain/range/基数。
- 同属性同维度多口径冲突（已有）。
- 违反 → 拒绝/降级/QUARANTINED，不静默入库。

本体演进：LLM 归纳候选类型/关系 → `PROPOSED` 队列人裁决 → `ontologyVersion` 写 provenance → SHADOW 重抽战役（继承总体设计 §14.8）。

---

## 3. ABox 实例层（D2：独立分层）

```
ContextUnit（文档级知识单元，Wiki 编译产物）
   │ provenance / sourceHash
   ▼
ABox 事实层（实体级）
   ├── Entity（规范实体 + 别名）
   ├── PropertyValue（实体属性值 + grade + evidenceSpan）
   └── RelationFact（实体间类型化关系，双时态）
   │
   ▼ FactSet（一次任务的事实集合）
规则引擎求值
```
- ABox 独立仓储，每条事实回链 `sourceUnitId` + `evidenceSpan`（可溯源到原文）。
- `FactSet` = 某 scope/任务下抽取出的属性值集合，是规则求值的输入。
- 与 ContextUnit 互补：ContextUnit 供 RAG 召回，ABox 供规则求值与跨文档对齐。

---

## 4. 规则引擎

### 4.1 求值分档（对接判定式/检索式/生成式）
| 档 | 机制 | 例 |
|---|---|---|
| 判定式 | **代码确定性求值** conditionExpr over FactSet | `cargo_weight > 2*vehicle_capacity` → 审批 |
| 检索式 | `by=PROPERTY_SET` 取规则组，LLM 组内选条 + 代码门校验 | 口径解释类 |
| 生成式 | LLM 报告成文 | 审查报告 |

**判定式是核心**：行业"reading vs calculating"的 calculating——聚合/阈值/换算由代码算，不让 LLM 数数。

### 4.2 轻量求值器（D3：SpEL 起步）
```java
interface RuleEvaluator {
    RuleResult evaluate(Rule rule, FactSet facts);
}
record RuleResult(boolean triggered, List<String> evidence, String citation) {}
```
- SpEL `SimpleEvaluationContext`（只读、禁类型引用/反射）对 FactSet 求值 conditionExpr。
- 规则经治理（非用户输入），沙箱可控；触发 → 证据（命中事实 + 规则页 citation）→ 可审计。
- 升级路径：审批需多条件链式/冲突消解 → easy-rules（轻）→ Drools（重，慎用）。

### 4.3 按属性取规则组（by=PROPERTY_SET）
- `resolve(by=PROPERTY_SET, props, asOf?)`：按属性集确定性取规则组切片，绕意图门控与融合。
- 规则 `bindsProperty` 建索引；返回带版本（releaseId+contentHash）的规则组。
- 这是 P2 绑版本与本设计的交汇点。

---

## 5. 编排与闭环（接现有引擎）

构建工作流（`KnowledgeWorkflowEngine` 扩展节点）：
```
源 → 抽取(claim+实体+属性值+关系) → 实体消解(跨文档对齐) → SHACL-lite 校验
   → ABox 入库 → 规则求值(判定式) → 审批/风险清单 → 报告(生成式) → 溯源
```
- 规则迭代走 P3 闭环：误判/漏判审批 → 信号 → 归因 → 修订规则页（ChangeRequest）→ 回归门 → 发布。
- 评测中台：审批项召回精度 + 本体冲突 + 漏判率，competency questions 围绕"审批触发/红线"。

---

## 6. 模块 / 包 / 端口 / 表 增量

| 层 | 增量 |
|---|---|
| `domain/knowledge` | Entity · RelationFact · PropertyValue（ABox） |
| `domain/rule` | Rule · RuleAction · RuleState · RuleResult · FactSet |
| `domain/ontology` | EntityType · RelationType（结构化）；OntologySchema 扩展 |
| `domain/port` | EntityRepository · RelationFactRepository · PropertyValueRepository · RuleRepository |
| `application` | ExtractEntitiesUseCase · ResolveEntitiesUseCase(消解) · EvaluateRulesUseCase · ResolveByPropertyUseCase |
| `infrastructure` | SpelRuleEvaluator · JDBC/内存 ABox/Rule 仓储 |
| 表 | `bw_entity` · `bw_property_value` · `bw_relation_fact` · `bw_rule`（均带 provenance/evidence/双时态） |

依赖方向：rule/knowledge(ABox)→ ontology → context 内核；ArchUnit 内核自洽规则延续。

---

## 7. 端到端验证实例：物流超载撮合审批

场景：司货撮合时，货源重量超过车辆额定载重 2 倍（严重超载）需特批。TBox 实体 `Driver`/`Cargo`/`Vehicle`，关系 `MATCHES`(Driver→Cargo)、`ASSIGNED_VEHICLE`(Cargo→Vehicle)；属性 `cargo_weight`(number)、`vehicle_capacity`(number)；规则页 `overload_cap.md`：
```yaml
bindsProperty: cargo_weight
grade: SOURCE
needs: [cargo_weight, vehicle_capacity]
condition: cargo_weight > 2 * vehicle_capacity
action: SPECIAL_APPROVAL
```
流程：从货源/车辆文档抽取 `cargo_weight=15000, vehicle_capacity=6000` → FactSet → 判定式求值 `15000 > 12000` → **触发特批** → 审批项清单（citation 回链 overload_cap.md + 原文 span）→ 跨文档对齐核验额定载重。
回归用例：`cargo_weight=15000,vehicle_capacity=6000 → 特批`、`cargo_weight=10000,vehicle_capacity=6000 → 不触发`，固化进回归门。

---

## 8. P0 分期（子任务）

| # | 任务 | 验收 |
|---|---|---|
| P0.1 | TBox 结构化（EntityType/RelationType + domain/range）+ SHACL-lite 校验门 | 约束违反被拦截 |
| P0.2 | ABox 模型 + 仓储（Entity/PropertyValue/RelationFact） | 事实可溯源、双时态 |
| P0.3 | 实体抽取 + 跨文档消解 | 主文档/关联文档同主体归并 |
| P0.4 | 类型化关系抽取 | 关系满足 domain/range |
| P0.5 | Rule 模型 + 规则页治理 + SpEL 求值器 | 判定式确定性求值 + 证据 |
| P0.6 | by=PROPERTY_SET 取规则组 | 按属性确定性取规则 |
| P0.7 | 端到端：超载撮合审批用例 + 回归门 | 审批触发/不触发各一条回归 |

---

## 9. 决策确认（2026-11-19）

D2（ABox 独立分层）、D3（SpEL 起步）已确认按建议执行；其余继承既定决策。按 P0.1→P0.7 实施。