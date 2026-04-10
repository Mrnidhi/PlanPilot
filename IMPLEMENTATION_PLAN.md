# Agentic SOC Workflow Orchestrator — Implementation Plan

## 1. Project Overview

A distributed orchestration platform built in Java that coordinates multiple AI-driven agents to automate complex, multi-step Security Operations Center (SOC) workflows. Uses advanced OOP design patterns, MySQL for state tracking and telemetry, and Python GenAI wrappers for intelligent data interpretation.

> **Interview Narrative:** "I built an orchestration platform that models SOC workflows as directed acyclic graphs of tasks. Each task is executed by a specialized AI agent — one does IOC enrichment, another correlates events, another generates analyst reports. The Java orchestrator manages lifecycle, failover, and concurrency using design patterns like Strategy, Observer, and Command. MySQL stores agent state for crash recovery, and Python wrappers around open-source LLMs handle the unstructured data interpretation."

---

## 2. Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                    Orchestrator Core (Java)                      │
│                                                                  │
│  ┌──────────────┐  ┌──────────────┐  ┌────────────────────────┐ │
│  │  Workflow     │  │  Agent       │  │  State Machine         │ │
│  │  Engine       │  │  Registry    │  │  (per workflow)        │ │
│  │  (DAG exec)   │  │  (Strategy)  │  │  PENDING→RUNNING→DONE │ │
│  └──────┬───────┘  └──────┬───────┘  └───────────┬────────────┘ │
│         │                 │                       │              │
│  ┌──────┴─────────────────┴───────────────────────┴────────┐    │
│  │              Task Executor (Thread Pool)                  │    │
│  │   ┌─────────┐  ┌──────────┐  ┌──────────┐  ┌─────────┐ │    │
│  │   │ IOC     │  │ Event    │  │ Report   │  │ Triage  │ │    │
│  │   │ Enricher│  │Correlator│  │Generator │  │ Agent   │ │    │
│  │   └─────────┘  └──────────┘  └──────────┘  └─────────┘ │    │
│  └──────────────────────────────────────────────────────────┘    │
└───────────────────────────┬─────────────────────────────────────┘
                            │
              ┌─────────────┼─────────────┐
              ▼             ▼             ▼
    ┌──────────────┐ ┌──────────┐ ┌──────────────────┐
    │    MySQL     │ │  GenAI   │ │  External APIs   │
    │  (State &   │ │  Python  │ │  (Threat Intel   │
    │  Telemetry) │ │ Wrappers │ │   Feeds, etc.)   │
    └──────────────┘ └──────────┘ └──────────────────┘
```

---

## 3. Directory Structure

```
agentic-soc-orchestrator/
├── README.md
├── pom.xml                              # Maven build (Java 17)
├── docker-compose.yml                   # MySQL + app containers
├── orchestrator/                        # Java source
│   └── src/
│       ├── main/java/com/soc/orchestrator/
│       │   ├── OrchestratorApplication.java    # Entry point
│       │   ├── core/
│       │   │   ├── WorkflowEngine.java         # DAG-based workflow execution
│       │   │   ├── TaskExecutor.java           # Thread pool management
│       │   │   ├── WorkflowDefinition.java     # Workflow DAG definition
│       │   │   └── TaskNode.java               # Individual task in DAG
│       │   ├── agents/
│       │   │   ├── Agent.java                  # Agent interface (Strategy)
│       │   │   ├── AgentRegistry.java          # Registry of available agents
│       │   │   ├── IOCEnricherAgent.java       # Threat intel enrichment
│       │   │   ├── EventCorrelatorAgent.java   # Cross-source correlation
│       │   │   ├── ReportGeneratorAgent.java   # GenAI report generation
│       │   │   └── TriageAgent.java            # Automated triage/scoring
│       │   ├── state/
│       │   │   ├── StateMachine.java           # Workflow state transitions
│       │   │   ├── WorkflowState.java          # Enum: PENDING, RUNNING, etc.
│       │   │   └── StateTransition.java        # Valid transition rules
│       │   ├── persistence/
│       │   │   ├── WorkflowRepository.java     # DAO for workflows
│       │   │   ├── AgentTelemetryRepository.java # DAO for telemetry
│       │   │   ├── MySQLConnectionPool.java    # HikariCP connection pool
│       │   │   └── DatabaseMigrator.java       # Flyway migrations
│       │   ├── observers/
│       │   │   ├── WorkflowObserver.java       # Observer interface
│       │   │   ├── TelemetryObserver.java      # Logs agent metrics
│       │   │   └── AlertObserver.java          # Sends alerts on failure
│       │   ├── commands/
│       │   │   ├── Command.java                # Command interface
│       │   │   ├── ExecuteTaskCommand.java     # Runs a single task
│       │   │   ├── RetryTaskCommand.java       # Retries failed task
│       │   │   └── CommandHistory.java         # Undo/audit trail
│       │   ├── config/
│       │   │   ├── AppConfig.java              # Configuration loader
│       │   │   └── WorkflowConfig.java         # Workflow definitions (YAML)
│       │   └── exceptions/
│       │       ├── WorkflowException.java
│       │       ├── AgentTimeoutException.java
│       │       └── StateTransitionException.java
│       ├── main/resources/
│       │   ├── application.yml                 # App configuration
│       │   ├── workflows/
│       │   │   ├── incident_response.yml       # Workflow definition
│       │   │   └── threat_hunt.yml             # Another workflow
│       │   └── db/migration/
│       │       ├── V1__create_tables.sql
│       │       └── V2__add_indexes.sql
│       └── test/java/com/soc/orchestrator/
│           ├── core/
│           │   ├── WorkflowEngineTest.java
│           │   └── TaskExecutorTest.java
│           ├── agents/
│           │   ├── IOCEnricherAgentTest.java
│           │   └── TriageAgentTest.java
│           ├── state/
│           │   └── StateMachineTest.java
│           └── persistence/
│               └── WorkflowRepositoryTest.java
├── genai-wrappers/                      # Python GenAI layer
│   ├── requirements.txt
│   ├── wrapper_server.py                # Flask/FastAPI server
│   ├── llm_client.py                    # LLM abstraction layer
│   ├── prompt_templates/
│   │   ├── incident_summary.py
│   │   ├── ioc_analysis.py
│   │   └── triage_recommendation.py
│   └── tests/
│       ├── test_llm_client.py
│       └── test_prompts.py
└── scripts/
    ├── setup_db.sh
    └── run_orchestrator.sh
```

---

## 4. OOP Design Patterns (KEY RESUME CLAIM)

### 4.1 Strategy Pattern — Agent Abstraction

```java
// agents/Agent.java
public interface Agent {
    String getName();
    AgentCapability getCapability();
    AgentResult execute(TaskContext context) throws AgentException;
    boolean canHandle(TaskType taskType);
    void shutdown();
}

// agents/IOCEnricherAgent.java
public class IOCEnricherAgent implements Agent {
    private final ThreatIntelClient threatIntelClient;
    private final MetricsCollector metrics;
    
    @Override
    public AgentResult execute(TaskContext context) throws AgentException {
        String indicator = context.getInput("indicator");
        IndicatorType type = context.getInput("type", IndicatorType.class);
        
        // Lookup against threat intel feeds
        EnrichmentResult result = threatIntelClient.enrich(indicator, type);
        
        metrics.recordLatency("ioc_enrichment", result.getLatencyMs());
        
        return AgentResult.builder()
            .status(ResultStatus.SUCCESS)
            .output("enrichment", result)
            .output("risk_score", result.getRiskScore())
            .build();
    }
}
```

**Why Strategy here:** Each agent encapsulates a different algorithm/behavior for task execution. The orchestrator works with the `Agent` interface — adding a new agent type requires zero changes to the orchestrator core. This is the Open/Closed Principle in action.

### 4.2 Observer Pattern — Telemetry & Alerting

```java
// observers/WorkflowObserver.java
public interface WorkflowObserver {
    void onWorkflowStarted(WorkflowEvent event);
    void onTaskCompleted(TaskEvent event);
    void onTaskFailed(TaskEvent event);
    void onWorkflowCompleted(WorkflowEvent event);
}

// observers/TelemetryObserver.java
public class TelemetryObserver implements WorkflowObserver {
    private final AgentTelemetryRepository telemetryRepo;
    
    @Override
    public void onTaskCompleted(TaskEvent event) {
        telemetryRepo.recordMetric(AgentTelemetry.builder()
            .agentId(event.getAgentId())
            .taskId(event.getTaskId())
            .executionTimeMs(event.getDurationMs())
            .status("COMPLETED")
            .timestamp(Instant.now())
            .build());
    }
    
    @Override
    public void onTaskFailed(TaskEvent event) {
        telemetryRepo.recordMetric(AgentTelemetry.builder()
            .agentId(event.getAgentId())
            .taskId(event.getTaskId())
            .errorMessage(event.getError().getMessage())
            .status("FAILED")
            .timestamp(Instant.now())
            .build());
    }
}
```

**Why Observer here:** Decouples the workflow engine from telemetry/alerting. The engine fires events; observers react independently. Adding a new observer (e.g., Slack notifications) requires no engine changes.

### 4.3 Command Pattern — Task Execution & Audit

```java
// commands/Command.java
public interface Command {
    CommandResult execute();
    void undo();
    String getDescription();
}

// commands/ExecuteTaskCommand.java
public class ExecuteTaskCommand implements Command {
    private final Agent agent;
    private final TaskContext context;
    private AgentResult result;
    
    @Override
    public CommandResult execute() {
        this.result = agent.execute(context);
        return CommandResult.from(result);
    }
    
    @Override
    public void undo() {
        // Compensating action: mark task as rolled back
        // Useful for multi-step workflows where later steps fail
    }
}

// commands/CommandHistory.java — Audit trail
public class CommandHistory {
    private final Deque<Command> history = new ArrayDeque<>();
    
    public void push(Command cmd) { history.push(cmd); }
    public Command pop() { return history.pop(); }
    public List<Command> getAuditTrail() {
        return Collections.unmodifiableList(new ArrayList<>(history));
    }
}
```

**Why Command here:** Encapsulates task execution as objects, enabling undo/rollback (compensating transactions in distributed workflows), audit trails, and retry logic. Critical for SOC automation where you need to track every action taken.

### 4.4 State Machine — Workflow Lifecycle

```java
// state/WorkflowState.java
public enum WorkflowState {
    PENDING,
    VALIDATING,
    RUNNING,
    PAUSED,
    FAILED,
    RETRYING,
    COMPLETED,
    CANCELLED
}

// state/StateMachine.java
public class StateMachine {
    private static final Map<WorkflowState, Set<WorkflowState>> VALID_TRANSITIONS = Map.of(
        PENDING,    Set.of(VALIDATING, CANCELLED),
        VALIDATING, Set.of(RUNNING, FAILED),
        RUNNING,    Set.of(PAUSED, FAILED, COMPLETED),
        PAUSED,     Set.of(RUNNING, CANCELLED),
        FAILED,     Set.of(RETRYING, CANCELLED),
        RETRYING,   Set.of(RUNNING, FAILED, CANCELLED),
        COMPLETED,  Set.of(),  // Terminal state
        CANCELLED,  Set.of()   // Terminal state
    );
    
    public void transition(WorkflowState from, WorkflowState to) {
        if (!VALID_TRANSITIONS.get(from).contains(to)) {
            throw new StateTransitionException(
                "Invalid transition: " + from + " → " + to);
        }
    }
}
```

**Anti-pattern avoided:** Using string comparisons for state instead of enums, or allowing arbitrary state transitions without validation.

---

## 5. MySQL Schema (KEY RESUME CLAIM: Centralized Telemetry & Failover)

### 5.1 Core Tables

```sql
-- Workflow definitions and instances
CREATE TABLE workflows (
    workflow_id     VARCHAR(36) PRIMARY KEY,
    workflow_name   VARCHAR(100) NOT NULL,
    definition_yaml TEXT NOT NULL,
    current_state   ENUM('PENDING','VALIDATING','RUNNING','PAUSED',
                         'FAILED','RETRYING','COMPLETED','CANCELLED') NOT NULL,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    completed_at    TIMESTAMP NULL,
    retry_count     INT DEFAULT 0,
    max_retries     INT DEFAULT 3,
    error_message   TEXT NULL,
    INDEX idx_state (current_state),
    INDEX idx_created (created_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Individual tasks within a workflow
CREATE TABLE workflow_tasks (
    task_id         VARCHAR(36) PRIMARY KEY,
    workflow_id     VARCHAR(36) NOT NULL,
    task_name       VARCHAR(100) NOT NULL,
    agent_type      VARCHAR(50) NOT NULL,
    task_state      ENUM('PENDING','RUNNING','COMPLETED','FAILED','SKIPPED') NOT NULL,
    input_data      JSON,
    output_data     JSON,
    started_at      TIMESTAMP NULL,
    completed_at    TIMESTAMP NULL,
    execution_ms    BIGINT NULL,
    error_message   TEXT NULL,
    depends_on      JSON,    -- Array of task_ids this depends on
    FOREIGN KEY (workflow_id) REFERENCES workflows(workflow_id)
        ON DELETE CASCADE,
    INDEX idx_workflow_state (workflow_id, task_state),
    INDEX idx_agent_type (agent_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Agent telemetry and metrics
CREATE TABLE agent_telemetry (
    telemetry_id    BIGINT AUTO_INCREMENT PRIMARY KEY,
    agent_id        VARCHAR(50) NOT NULL,
    task_id         VARCHAR(36),
    metric_type     VARCHAR(50) NOT NULL,  -- 'execution_time', 'memory_usage', etc.
    metric_value    DOUBLE NOT NULL,
    metadata        JSON,
    recorded_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (task_id) REFERENCES workflow_tasks(task_id)
        ON DELETE SET NULL,
    INDEX idx_agent_time (agent_id, recorded_at DESC),
    INDEX idx_metric_type (metric_type, recorded_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Workflow checkpoints for failover recovery
CREATE TABLE workflow_checkpoints (
    checkpoint_id   BIGINT AUTO_INCREMENT PRIMARY KEY,
    workflow_id     VARCHAR(36) NOT NULL,
    checkpoint_data JSON NOT NULL,
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (workflow_id) REFERENCES workflows(workflow_id)
        ON DELETE CASCADE,
    INDEX idx_workflow_checkpoint (workflow_id, created_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
```

### 5.2 Failover Recovery (Interview Critical)

```java
// persistence/WorkflowRepository.java
public class WorkflowRepository {
    
    /**
     * On startup, recover any workflows that were RUNNING when the system crashed.
     * These are moved to RETRYING state and re-executed from their last checkpoint.
     */
    public List<Workflow> recoverCrashedWorkflows() {
        String sql = """
            SELECT w.*, wc.checkpoint_data
            FROM workflows w
            LEFT JOIN workflow_checkpoints wc ON w.workflow_id = wc.workflow_id
                AND wc.created_at = (
                    SELECT MAX(created_at) FROM workflow_checkpoints
                    WHERE workflow_id = w.workflow_id
                )
            WHERE w.current_state = 'RUNNING'
            AND w.updated_at < NOW() - INTERVAL 5 MINUTE
            """;
        // Mark as RETRYING and resume from checkpoint
    }
    
    /**
     * Checkpoint: save current workflow state for crash recovery.
     * Called after each successful task completion.
     */
    public void saveCheckpoint(String workflowId, WorkflowSnapshot snapshot) {
        // Uses transaction to atomically:
        // 1. Update workflow state
        // 2. Insert checkpoint record
        // This ensures we never have a state update without a checkpoint
    }
}
```

**Interview depth:**
- "On startup, the orchestrator queries for workflows stuck in RUNNING state that haven't been updated in 5+ minutes — these are crash victims."
- "Each checkpoint captures which tasks completed, their outputs, and the current DAG position. Recovery replays only incomplete tasks."
- "We use MySQL transactions (InnoDB) to atomically update state + checkpoint together. If the system crashes between these, the checkpoint is missing, so recovery starts from the previous checkpoint — at-least-once semantics."

### 5.3 Anti-Patterns Avoided

| Anti-Pattern | Why It's Wrong | Our Approach |
|---|---|---|
| No connection pooling | Connection per query = overhead | HikariCP with min=5, max=20 |
| Storing state in application memory only | Lost on crash | MySQL-persisted state machine + checkpoints |
| No indexes on frequently queried columns | Full table scans | Indexes on state, workflow_id, agent_id, timestamps |
| Using MyISAM engine | No transactions, no crash recovery | InnoDB for ACID + row-level locking |
| N+1 query problem (loading tasks per workflow) | N extra queries | JOIN workflows + tasks in single query |
| Not using prepared statements | SQL injection vulnerability + no query caching | `PreparedStatement` always |
| Polling for state changes | Wastes CPU/DB resources | Observer pattern triggers DB writes only on events |

---

## 6. Workflow Engine (DAG Execution)

### 6.1 DAG-Based Workflow Definition

```yaml
# resources/workflows/incident_response.yml
name: incident_response
description: Automated incident response workflow
tasks:
  - id: extract_iocs
    agent: IOCEnricherAgent
    input:
      source: "${trigger.alert_data}"
    
  - id: correlate_events
    agent: EventCorrelatorAgent
    depends_on: [extract_iocs]
    input:
      iocs: "${extract_iocs.output.enrichment}"
      time_window: "24h"
    
  - id: score_threat
    agent: TriageAgent
    depends_on: [correlate_events]
    input:
      correlation: "${correlate_events.output}"
    
  - id: generate_report
    agent: ReportGeneratorAgent
    depends_on: [score_threat]
    input:
      threat_data: "${score_threat.output}"
      template: "incident_report"
```

### 6.2 WorkflowEngine Core Logic

```java
// core/WorkflowEngine.java
public class WorkflowEngine {
    private final TaskExecutor executor;
    private final AgentRegistry agentRegistry;
    private final StateMachine stateMachine;
    private final List<WorkflowObserver> observers;
    private final WorkflowRepository repository;
    
    public WorkflowResult execute(WorkflowDefinition definition) {
        // 1. Validate DAG (no cycles, all agents available)
        validateDAG(definition);
        
        // 2. Topological sort to determine execution order
        List<List<TaskNode>> executionLayers = topologicalSort(definition);
        
        // 3. Execute layer by layer (tasks in same layer run in parallel)
        for (List<TaskNode> layer : executionLayers) {
            List<Future<AgentResult>> futures = new ArrayList<>();
            for (TaskNode task : layer) {
                Agent agent = agentRegistry.getAgent(task.getAgentType());
                futures.add(executor.submit(task, agent));
            }
            
            // Wait for all tasks in this layer to complete
            for (Future<AgentResult> future : futures) {
                AgentResult result = future.get(task.getTimeoutMs(), MILLISECONDS);
                // Store result, update state, checkpoint
            }
        }
    }
    
    /**
     * Topological sort using Kahn's algorithm.
     * Returns layers — tasks in the same layer have no dependencies
     * on each other and can execute in parallel.
     */
    private List<List<TaskNode>> topologicalSort(WorkflowDefinition def) {
        // BFS-based Kahn's algorithm
        // Also validates: throws exception if cycle detected
    }
}
```

**Interview depth:**
- "I use Kahn's algorithm for topological sort because it naturally groups tasks into parallelizable layers and detects cycles as a side effect."
- "Each layer's tasks are submitted to a thread pool concurrently. We wait for the entire layer to complete before starting the next — this respects the dependency DAG while maximizing parallelism."

---

## 7. Python GenAI Wrappers (KEY RESUME CLAIM)

### 7.1 LLM Client Abstraction

```python
# genai-wrappers/llm_client.py
class LLMClient:
    """
    Abstraction layer over multiple LLM backends.
    Supports: Ollama (local), OpenAI API, HuggingFace Inference.
    """
    
    def __init__(self, backend="ollama", model="llama3"):
        self.backend = self._init_backend(backend, model)
    
    def generate(self, prompt: str, max_tokens: int = 500,
                 temperature: float = 0.3) -> str:
        """Generate text with structured error handling and retry."""
        for attempt in range(3):
            try:
                return self.backend.generate(prompt, max_tokens, temperature)
            except (TimeoutError, ConnectionError) as e:
                if attempt == 2:
                    raise LLMUnavailableError(f"LLM failed after 3 attempts: {e}")
                time.sleep(2 ** attempt)  # Exponential backoff
```

### 7.2 Prompt Templates

```python
# genai-wrappers/prompt_templates/incident_summary.py
INCIDENT_SUMMARY_PROMPT = """
You are a senior SOC analyst. Given the following structured threat data,
write a concise incident summary for the security team.

Threat Data:
- Source IP: {source_ip}
- Destination: {dest_ip}
- Matched IOC: {ioc_value} (Type: {ioc_type}, Confidence: {confidence}%)
- Correlated Events: {event_count} events over {time_window}
- Risk Score: {risk_score}/100

Requirements:
- 3-5 sentences maximum
- Include recommended immediate actions
- Specify the threat category
- Use professional SOC terminology

Summary:
"""
```

### 7.3 Flask/FastAPI Wrapper Server

```python
# genai-wrappers/wrapper_server.py
"""
REST API that the Java orchestrator calls via HTTP.
Endpoints:
  POST /api/summarize    - Generate incident summary
  POST /api/analyze-ioc  - Analyze an IOC with context
  POST /api/triage       - Generate triage recommendation
  GET  /api/health       - Health check
"""
```

**Interview depth:**
- "The Python wrapper runs as a separate service. Java orchestrator calls it via REST. This decouples the GenAI dependency from the core orchestration logic."
- "We use low temperature (0.3) for summaries because we want deterministic, factual output — not creative writing."
- "Prompt engineering: we inject structured data into templates rather than sending raw logs to the LLM. This reduces token usage and improves output quality."

---

## 8. Thread Pool & Concurrency Design

```java
// core/TaskExecutor.java
public class TaskExecutor {
    private final ExecutorService threadPool;
    
    public TaskExecutor(int poolSize) {
        this.threadPool = new ThreadPoolExecutor(
            poolSize / 2,          // Core pool size
            poolSize,              // Max pool size
            60L, TimeUnit.SECONDS, // Keep-alive for idle threads
            new LinkedBlockingQueue<>(100),  // Bounded queue
            new ThreadPoolExecutor.CallerRunsPolicy()  // Backpressure
        );
    }
}
```

**Anti-pattern avoided:** `Executors.newCachedThreadPool()` — unbounded thread creation under load can exhaust system resources. We use bounded pool + bounded queue + CallerRunsPolicy for backpressure.

---

## 9. Implementation Order

| Phase | Days | Tasks |
|-------|------|-------|
| Foundation | 1-3 | Maven project, MySQL schema, HikariCP, domain models |
| Core Engine | 4-7 | WorkflowEngine, DAG topo sort, TaskExecutor, StateMachine |
| Agents | 8-10 | Agent interface, IOCEnricher, EventCorrelator, Triage |
| Persistence | 11-12 | WorkflowRepository, checkpoints, failover recovery |
| Observers | 13 | TelemetryObserver, AlertObserver, CommandHistory |
| GenAI | 14-16 | Python wrapper server, LLM client, prompt templates |
| Integration | 17-18 | Java↔Python REST integration, end-to-end workflow |
| Testing | 19-20 | Unit tests, integration tests, failover simulation |
| Polish | 21 | README, architecture diagrams, demo workflow |

---

## 10. Interview Q&A

**Q: Why Java for the orchestrator?**
A: "Strong type system catches errors at compile time — critical for workflow correctness. Excellent concurrency primitives (ExecutorService, CompletableFuture). Mature ecosystem for database access (HikariCP, JDBC). OOP patterns like Strategy and Observer are natural in Java."

**Q: Walk me through the failover mechanism.**
A: "After each task completes, we atomically save a checkpoint (task outputs + DAG position) to MySQL in the same transaction as the state update. On crash recovery, we query for RUNNING workflows not updated in 5+ minutes, load their last checkpoint, and resume from where they left off. Already-completed tasks are skipped."

**Q: Why separate Python wrappers instead of Java-native LLM calls?**
A: "Python's ML/AI ecosystem is vastly superior — LangChain, transformers, Ollama bindings all have first-class Python support. Running it as a separate service also means we can scale, deploy, and update the GenAI layer independently of the orchestrator."

**Q: How do you handle agent timeouts?**
A: "Each task has a configurable timeout. The executor uses `Future.get(timeout, MILLISECONDS)`. On timeout, the task is marked FAILED, the Observer fires a failure event, and the workflow transitions to FAILED or RETRYING based on retry policy. The Command pattern ensures we have an audit trail of what was attempted."

**Q: What design patterns did you use and why?**
A: "Strategy for agents (plug in new agent types without changing engine), Observer for telemetry (decouple monitoring from execution), Command for task execution (audit trail + undo), State Machine for workflow lifecycle (prevent invalid transitions). Each pattern solves a specific extensibility or reliability problem."

**Q: How do you prevent SQL injection?**
A: "All database access uses `PreparedStatement` with parameterized queries. We never concatenate user input into SQL strings. The DAO layer (Repository classes) encapsulates all SQL — no raw queries in business logic."

---

## 11. Git Strategy

1. `Initial Maven project structure and MySQL schema`
2. `Add domain models: Workflow, Task, Agent interfaces`
3. `Implement StateMachine with valid transition rules`
4. `Add WorkflowEngine with DAG topological sort`
5. `Implement IOCEnricherAgent and EventCorrelatorAgent`
6. `Add MySQL persistence layer with HikariCP`
7. `Implement checkpoint-based failover recovery`
8. `Add Observer pattern for telemetry and alerting`
9. `Add Command pattern for task execution audit trail`
10. `Build Python GenAI wrapper service`
11. `Integrate Java orchestrator with Python GenAI via REST`
12. `Add comprehensive test suite`
13. `Polish README with architecture diagrams and demo`
