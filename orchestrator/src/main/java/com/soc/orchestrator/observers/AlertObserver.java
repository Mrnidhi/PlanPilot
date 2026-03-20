package com.soc.orchestrator.observers;

import com.soc.orchestrator.agents.AgentResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// fires alerts when tasks fail. in prod this would send to
// pagerduty/slack/email. for now just logs at error level.
public class AlertObserver implements WorkflowObserver {
    private static final Logger log = LoggerFactory.getLogger(AlertObserver.class);

    @Override
    public void onWorkflowStarted(String name) {}

    @Override
    public void onTaskCompleted(String taskId, AgentResult result) {}

    @Override
    public void onTaskFailed(String taskId, String error) {
        log.error("[ALERT] task {} failed: {} -- would notify on-call here", taskId, error);
    }

    @Override
    public void onWorkflowCompleted(String name) {}
}
