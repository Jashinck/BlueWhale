workspace "BlueWhale" "Enterprise context engineering: knowledge x memory evolution loop" {

    model {
        user = person "Agent / Consumer" "Langur, Skylark, 3rd-party agents, admin console"

        bluewhale = softwareSystem "BlueWhale" "Context engineering framework (DDD + hexagonal)" {
            interfaces = container "interfaces" "REST + MCP + admin API" "Spring Web"
            app = container "app" "use-case orchestration + embedded workflow engine" "Spring" {
                ingest = component "Ingest/Capture" "build write path"
                resolve = component "Resolve" "7-step supply path"
                loop = component "Feedback/Distill/Govern" "evolution loop"
                engine = component "KnowledgeWorkflowEngine" "human-review breakpoint"
            }
            core = container "core" "domain kernel, zero framework" "Java" {
                cu = component "ContextUnit" "aggregate + facets + 12-state lifecycle"
                subs = component "subdomains" "knowledge/ontology/memory/graph/governance/feedback/lifecycle"
                ports = component "ports" "dependency inversion"
            }
            store = container "store-sqlite" "persistence, txn + optimistic lock" "SQLite"
            index = container "index-adapter" "3-way retrieval" "dense/FTS5/graph"
            extract = container "extract" "LLM adapters" "OpenAI-compat"
            client = container "client" "thin SDK, no Spring" "Java"
        }

        sqlite = softwareSystem "SQLite + FTS5" "metadata/events/lineage" "external"
        vector = softwareSystem "vector index" "dense retrieval" "external"
        llm = softwareSystem "LLM matrix" "extract/embed/distill" "external"
        wiki = softwareSystem "Git Wiki" "source of truth (md)" "external"

        user -> interfaces "resolve/capture/feedback"
        interfaces -> app "dispatch"
        app -> core "use cases"
        core -> store "persist"
        core -> index "retrieve"
        core -> extract "extract"
        store -> sqlite
        index -> vector
        extract -> llm
        app -> wiki "WikiPatch"
        client -> interfaces "SDK"
    }

    views {
        systemContext bluewhale "Context" {
            include *
            autolayout lr
        }
        container bluewhale "Containers" {
            include *
            autolayout tb
        }
        component core "CoreComponents" {
            include *
            autolayout tb
        }
        component app "AppComponents" {
            include *
            autolayout tb
        }
        theme default
    }
}