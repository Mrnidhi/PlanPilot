package com.soc.orchestrator.commands;

import java.util.*;

// keeps a stack of executed commands for audit trail.
// can also undo commands in reverse order if a later step fails.
public class CommandHistory {
    private final Deque<Command> history = new ArrayDeque<>();

    public void push(Command cmd) { history.push(cmd); }

    public Command pop() { return history.pop(); }

    public void undoLast() {
        if (!history.isEmpty()) {
            history.pop().undo();
        }
    }

    public void undoAll() {
        while (!history.isEmpty()) {
            history.pop().undo();
        }
    }

    public List<String> getAuditTrail() {
        List<String> trail = new ArrayList<>();
        for (Command cmd : history) {
            trail.add(cmd.getDescription());
        }
        return trail;
    }

    public int size() { return history.size(); }
}
