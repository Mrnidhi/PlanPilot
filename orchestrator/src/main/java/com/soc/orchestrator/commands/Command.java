package com.soc.orchestrator.commands;

// command pattern -- encapsulates task execution as an object
// so we get an audit trail of what was attempted, and can
// implement undo/rollback for multi-step workflows.
public interface Command {
    CommandResult execute();
    void undo();
    String getDescription();
}
