package com.soc.orchestrator.exceptions;

public class AgentTimeoutException extends WorkflowException {
    private final String agentId;
    private final long timeoutMs;

    public AgentTimeoutException(String agentId, long timeoutMs) {
        super("agent " + agentId + " timed out after " + timeoutMs + "ms");
        this.agentId = agentId;
        this.timeoutMs = timeoutMs;
    }

    public String getAgentId() { return agentId; }
    public long getTimeoutMs() { return timeoutMs; }
}
