package com.soc.orchestrator.core;

import com.soc.orchestrator.agents.*;
import com.soc.orchestrator.exceptions.WorkflowException;
import com.soc.orchestrator.observers.TelemetryObserver;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

class WorkflowEngineTest {

    private AgentRegistry registry;
    private TaskExecutor executor;
    private WorkflowEngine engine;

    @BeforeEach
    void setup() {
        registry = new AgentRegistry();
        registry.register(new IOCEnricherAgent());
        registry.register(new EventCorrelatorAgent());
        registry.register(new TriageAgent());
        registry.register(new ReportGeneratorAgent());

        executor = new TaskExecutor(4);
        engine = new WorkflowEngine(executor, registry);
        engine.addObserver(new TelemetryObserver());
    }

    @Test
    void executesLinearWorkflow() {
        WorkflowDefinition workflow = new WorkflowDefinition(
            "test_linear", "linear 3-step workflow",
            List.of(
                new TaskNode("step1", "ioc_enricher",
                    Map.of("indicator", "45.33.32.156"), List.of(), 5000),
                new TaskNode("step2", "event_correlator",
                    Map.of(), List.of("step1"), 5000),
                new TaskNode("step3", "triage",
                    Map.of(), List.of("step2"), 5000)
            )
        );

        Map<String, AgentResult> results = engine.execute(workflow);
        assertEquals(3, results.size());
        assertTrue(results.get("step1").isSuccess());
        assertTrue(results.get("step2").isSuccess());
        assertTrue(results.get("step3").isSuccess());
    }

    @Test
    void executesParallelTasks() {
        // step1 and step2 have no deps, should run in parallel
        WorkflowDefinition workflow = new WorkflowDefinition(
            "test_parallel", "two parallel tasks then join",
            List.of(
                new TaskNode("enrichA", "ioc_enricher",
                    Map.of("indicator", "45.33.32.156"), List.of(), 5000),
                new TaskNode("enrichB", "ioc_enricher",
                    Map.of("indicator", "185.220.101.1"), List.of(), 5000),
                new TaskNode("correlate", "event_correlator",
                    Map.of(), List.of("enrichA", "enrichB"), 5000)
            )
        );

        Map<String, AgentResult> results = engine.execute(workflow);
        assertEquals(3, results.size());
        assertTrue(results.values().stream().allMatch(AgentResult::isSuccess));
    }

    @Test
    void failsOnMissingAgent() {
        WorkflowDefinition workflow = new WorkflowDefinition(
            "test_missing", "uses a nonexistent agent",
            List.of(
                new TaskNode("bad_task", "doesnt_exist",
                    Map.of(), List.of(), 5000)
            )
        );

        assertThrows(WorkflowException.class, () -> engine.execute(workflow));
    }

    @Test
    void singleTaskWorkflow() {
        WorkflowDefinition workflow = new WorkflowDefinition(
            "test_single", "just one task",
            List.of(
                new TaskNode("only", "triage",
                    Map.of("confidence", 80, "correlated_events", 10, "threat_type", "c2_server"),
                    List.of(), 5000)
            )
        );

        Map<String, AgentResult> results = engine.execute(workflow);
        assertEquals(1, results.size());
        assertTrue(results.get("only").isSuccess());

        // check that triage actually scored it
        Map<String, Object> outputs = results.get("only").getOutputs();
        assertTrue(outputs.containsKey("risk_score"));
        assertTrue(outputs.containsKey("severity"));
    }
}
