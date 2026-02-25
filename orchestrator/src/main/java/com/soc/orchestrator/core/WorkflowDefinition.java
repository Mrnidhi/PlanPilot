package com.soc.orchestrator.core;

import java.util.*;

// a workflow is basically a DAG of TaskNodes
public class WorkflowDefinition {
    private final String name;
    private final String description;
    private final List<TaskNode> tasks;

    public WorkflowDefinition(String name, String description, List<TaskNode> tasks) {
        this.name = name;
        this.description = description;
        this.tasks = tasks;
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public List<TaskNode> getTasks() { return tasks; }

    public TaskNode getTask(String taskId) {
        return tasks.stream()
            .filter(t -> t.getTaskId().equals(taskId))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("no task: " + taskId));
    }
}
