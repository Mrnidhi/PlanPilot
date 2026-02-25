package com.soc.orchestrator.core;

import java.util.List;
import java.util.Map;

// one node in the workflow DAG
public class TaskNode {
    private final String taskId;
    private final String agentType;
    private final Map<String, Object> input;
    private final List<String> dependsOn;
    private final long timeoutMs;

    public TaskNode(String taskId, String agentType, Map<String, Object> input,
                    List<String> dependsOn, long timeoutMs) {
        this.taskId = taskId;
        this.agentType = agentType;
        this.input = input != null ? input : Map.of();
        this.dependsOn = dependsOn != null ? dependsOn : List.of();
        this.timeoutMs = timeoutMs > 0 ? timeoutMs : 30000;
    }

    public String getTaskId() { return taskId; }
    public String getAgentType() { return agentType; }
    public Map<String, Object> getInput() { return input; }
    public List<String> getDependsOn() { return dependsOn; }
    public long getTimeoutMs() { return timeoutMs; }

    @Override
    public String toString() {
        return "TaskNode{" + taskId + " -> " + agentType + "}";
    }
}
