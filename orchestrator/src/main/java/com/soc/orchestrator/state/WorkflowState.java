package com.soc.orchestrator.state;

// valid workflow states
public enum WorkflowState {
    PENDING,
    VALIDATING,
    RUNNING,
    PAUSED,
    FAILED,
    RETRYING,
    COMPLETED,
    CANCELLED;

    public boolean isTerminal() {
        return this == COMPLETED || this == CANCELLED;
    }
}
