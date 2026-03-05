package com.soc.orchestrator.agents;

import java.util.Map;
import java.util.HashMap;

// wraps the output of an agent's execution
public class AgentResult {
    public enum Status { SUCCESS, FAILED, TIMEOUT }

    private final Status status;
    private final Map<String, Object> outputs;
    private final long executionMs;
    private final String errorMessage;

    private AgentResult(Status status, Map<String, Object> outputs, long executionMs, String errorMessage) {
        this.status = status;
        this.outputs = outputs;
        this.executionMs = executionMs;
        this.errorMessage = errorMessage;
    }

    public static AgentResult success(Map<String, Object> outputs, long ms) {
        return new AgentResult(Status.SUCCESS, outputs, ms, null);
    }

    public static AgentResult failed(String error, long ms) {
        return new AgentResult(Status.FAILED, Map.of(), ms, error);
    }

    public static AgentResult timeout(String agentName, long ms) {
        return new AgentResult(Status.TIMEOUT, Map.of(), ms, agentName + " timed out");
    }

    public Status getStatus() { return status; }
    public Map<String, Object> getOutputs() { return outputs; }
    public long getExecutionMs() { return executionMs; }
    public String getErrorMessage() { return errorMessage; }
    public boolean isSuccess() { return status == Status.SUCCESS; }

    @Override
    public String toString() {
        return "AgentResult{status=" + status + ", executionMs=" + executionMs + "}";
    }
}
