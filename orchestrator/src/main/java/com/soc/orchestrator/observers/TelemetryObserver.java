package com.soc.orchestrator.observers;

import com.soc.orchestrator.agents.AgentResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// logs execution metrics for each task. in a real deployment
// this would also write to the mysql agent_telemetry table.
public class TelemetryObserver implements WorkflowObserver {
    private static final Logger log = LoggerFactory.getLogger(TelemetryObserver.class);

    @Override
    public void onWorkflowStarted(String name) {
        log.info("[TELEMETRY] workflow started: {}", name);
    }

    @Override
    public void onTaskCompleted(String taskId, AgentResult result) {
        log.info("[TELEMETRY] task={} status=SUCCESS executionMs={}", taskId, result.getExecutionMs());
    }

    @Override
    public void onTaskFailed(String taskId, String error) {
        log.warn("[TELEMETRY] task={} status=FAILED error={}", taskId, error);
    }

    @Override
    public void onWorkflowCompleted(String name) {
        log.info("[TELEMETRY] workflow completed: {}", name);
    }
}
