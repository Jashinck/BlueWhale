# BlueWhale 架构理解（C4 / Graphviz）

## 目的与受众
为企业级 Agent 上下文工程提供证据-backed 的架构视图：全局容器图 + 各模块组件图。受众：架构/研发/运维评审，以及技术博客读者。

## 范围与视图
- `global.dot` / DSL `Containers`：六层容器视图（消费→协议→编排→core→适配→外部）。
- `core.dot` / DSL `CoreComponents`：ContextUnit 聚合 + facets + 子域 + 端口 + 不变量。
- `app.dot` / DSL `AppComponents`：编排器 + 写入/读取/闭环用例 + ChangeRequest 闸门。
- `knowledge.dot`：源→Wiki 真源管线 + 本体/规则语义契约。
- `retrieval.dot`：resolve 七步 + 三路索引 + ContextBundle。
- `support.dot`：extract/store/index/interfaces+client 可插拔外围。

## 证据（source of truth = 代码）
- 模块与依赖方向：根 `pom.xml` `<modules>`；ArchUnit `ArchitectureTest`（domain 零框架、依赖收敛 core）。
- core 聚合/facets/状态机/时间轴：`bluewhale-core/.../domain/context/ContextUnit.java`、`Lifecycle.java`、`UnitState.java`。
- 用例与编排器：`bluewhale-app/.../application/*`、`orchestration/KnowledgeWorkflowEngine.java`。
- 管线/本体/规则：`domain/knowledge/*`、`domain/ontology/*`、`domain/rule/*`、`CompileWikiUseCase`。
- 读路径：`ResolveContextUseCase`（七步）、`index-adapter`。
- 适配：`store-sqlite`、`index-adapter`、`extract`、`interfaces`、`client`。

## 假设与局限
- 视图为当前代码态（非目标态）；JDBC 持久化对 signal/attribution/regression/workflow 尚为内存实现（标注为待补）。
- 进化闭环（晋升/降权/冷启动）见 `evolution.png`/`loop.png`（概念图，非 C4）。
- DSL 为可维护源；PNG/SVG 为派生产物，勿手改派生图。

## 阅读顺序
global → core → app → knowledge → retrieval → support → evolution/loop。

## 再生
见 `README.md`：DOT 经 @hpcc-js/wasm(graphviz) 渲染 SVG，再 headless chromium 截图 PNG；DSL 可用 Qoder Structurizr 查看器打开。