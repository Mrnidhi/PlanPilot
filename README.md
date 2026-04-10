# Agentic SOC Workflow Orchestrator

A distributed orchestration platform that coordinates AI-driven agents to automate SOC (Security Operations Center) workflows. Written in Java 17 with Python GenAI wrappers.

## How it works

SOC workflows are modeled as DAGs (directed acyclic graphs) of tasks. Each task is handled by a specialized agent — one does IOC enrichment, another correlates events, another generates reports. The orchestrator manages execution order, parallelism, failover, and telemetry.

```
Alert comes in
    │
    ▼
IOC Enricher ──→ Event Correlator ──→ Triage Agent ──→ Report Generator
(lookup IP)      (find patterns)      (score risk)     (GenAI summary)
```

Tasks in the same DAG layer run in parallel. The engine uses Kahn's algorithm for topological sort, which also catches cycles.

## Design patterns

**Strategy** — each agent implements the `Agent` interface. adding a new agent type means zero changes to the engine. this is the core extensibility mechanism.

**Observer** — the engine fires lifecycle events (task started, completed, failed). observers react independently. `TelemetryObserver` logs metrics, `AlertObserver` sends failure notifications. adding a slack notifier is just another observer.

**Command** — task executions are wrapped in `Command` objects for audit trail and undo/rollback. `CommandHistory` maintains the execution log.

**State Machine** — workflows go through `PENDING → VALIDATING → RUNNING → COMPLETED` with strict transition rules. invalid transitions throw immediately. terminal states (COMPLETED, CANCELLED) can't be left.

## Project structure

```
orchestrator/                    Java 17 + Maven
├── src/main/java/.../
│   ├── core/                   WorkflowEngine, TaskExecutor, TaskNode
│   ├── agents/                 Agent interface, IOCEnricher, Correlator, Triage, ReportGen
│   ├── state/                  StateMachine, WorkflowState enum
│   ├── persistence/            WorkflowRepository, MySQLConnectionPool
│   ├── observers/              TelemetryObserver, AlertObserver
│   ├── commands/               Command, ExecuteTaskCommand, CommandHistory
│   └── exceptions/             StateTransition, Timeout, Workflow exceptions
├── src/main/resources/
│   ├── workflows/              YAML workflow definitions
│   └── db/migration/           MySQL DDL
└── src/test/java/              JUnit 5 tests

genai-wrappers/                  Python Flask
├── wrapper_server.py           REST API for GenAI
├── llm_client.py               Ollama / OpenAI / template abstraction
├── prompt_templates/           SOC-specific prompt templates
└── tests/                      pytest tests
```

## Running it

### Build and run (Java)

```bash
cd orchestrator
mvn clean compile
mvn exec:java -Dexec.mainClass="com.soc.orchestrator.OrchestratorApplication"
```

### Run tests

```bash
# java
cd orchestrator && mvn test

# python
cd genai-wrappers && python -m pytest tests/ -v
```

### Docker

```bash
docker-compose up -d   # starts mysql + genai wrapper
```

## MySQL persistence

Four tables:
- **workflows** — workflow instances with state tracking
- **workflow_tasks** — individual tasks within a workflow
- **agent_telemetry** — execution metrics per agent
- **workflow_checkpoints** — crash recovery snapshots

Failover: on startup, the orchestrator queries for workflows stuck in RUNNING state that haven't been updated in 5+ minutes. those get moved to RETRYING and resumed from their last checkpoint.

## GenAI integration

The Python wrapper runs as a separate Flask service. The Java orchestrator calls it over REST. Three endpoints:

- `POST /api/summarize` — generate incident summary
- `POST /api/analyze-ioc` — analyze an IOC with context
- `POST /api/triage` — generate triage recommendation

Falls back to template-based output if the LLM backend is unavailable.

## Tech

- Java 17 with Maven
- MySQL 8.0 (InnoDB, HikariCP connection pool)
- Python 3 + Flask for GenAI REST wrapper
- JUnit 5 + Mockito for Java tests
- pytest for Python tests
