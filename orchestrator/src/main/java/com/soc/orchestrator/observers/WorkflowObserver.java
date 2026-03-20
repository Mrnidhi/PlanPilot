package com.soc.orchestrator.observers;

import com.soc.orchestrator.agents.AgentResult;

// observer pattern -- engine fires these events, observers react.
// adding slack notifications or a dashboard feed just means
// writing another observer, no engine changes needed.
public interface WorkflowObserver {
    void onWorkflowStarted(String workflowName);
    void onTaskCompleted(String taskId, AgentResult result);
    void onTaskFailed(String taskId, String error);
    void onWorkflowCompleted(String workflowName);
}
