package com.soc.orchestrator;

import com.soc.orchestrator.agents.*;
import com.soc.orchestrator.core.*;
import com.soc.orchestrator.observers.*;

import java.util.*;

// demo entry point -- sets up agents, defines a workflow, and runs it
public class OrchestratorApplication {

    public static void main(String[] args) {
        System.out.println("=== SOC Workflow Orchestrator ===\n");

        // set up the agent registry
        AgentRegistry registry = new AgentRegistry();
        registry.register(new IOCEnricherAgent());
        registry.register(new EventCorrelatorAgent());
        registry.register(new TriageAgent());
        registry.register(new ReportGeneratorAgent());

        // set up the engine
        TaskExecutor executor = new TaskExecutor(8);
        WorkflowEngine engine = new WorkflowEngine(executor, registry);
        engine.addObserver(new TelemetryObserver());
        engine.addObserver(new AlertObserver());

        // define the incident response workflow as a DAG
        WorkflowDefinition workflow = new WorkflowDefinition(
            "incident_response",
            "automated incident triage and reporting",
            List.of(
                new TaskNode("enrich_ioc", "ioc_enricher",
                    Map.of("indicator", "45.33.32.156"), List.of(), 10000),

                new TaskNode("correlate", "event_correlator",
                    Map.of("time_window", "24h"), List.of("enrich_ioc"), 10000),

                new TaskNode("triage", "triage",
                    Map.of(), List.of("enrich_ioc", "correlate"), 10000),

                new TaskNode("report", "report_generator",
                    Map.of(), List.of("triage"), 10000)
            )
        );

        // run it
        try {
            Map<String, AgentResult> results = engine.execute(workflow);

            System.out.println("\n=== Results ===");
            for (var entry : results.entrySet()) {
                System.out.printf("  %s: %s -> %s%n",
                    entry.getKey(),
                    entry.getValue().getStatus(),
                    entry.getValue().getOutputs());
            }
        } catch (Exception e) {
            System.err.println("workflow failed: " + e.getMessage());
        } finally {
            executor.shutdown();
            registry.shutdownAll();
        }
    }
}
