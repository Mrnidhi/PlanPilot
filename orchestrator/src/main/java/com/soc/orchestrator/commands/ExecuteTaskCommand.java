package com.soc.orchestrator.commands;

import com.soc.orchestrator.agents.Agent;
import com.soc.orchestrator.agents.AgentResult;
import java.util.Map;

// wraps a single task execution as a command object.
// this lets us track every execution in CommandHistory
// and roll back if needed.
public class ExecuteTaskCommand implements Command {
    private final String taskId;
    private final Agent agent;
    private final Map<String, Object> context;
    private AgentResult result;

    public ExecuteTaskCommand(String taskId, Agent agent, Map<String, Object> context) {
        this.taskId = taskId;
        this.agent = agent;
        this.context = context;
    }

    @Override
    public CommandResult execute() {
        this.result = agent.execute(context);
        return CommandResult.from(result);
    }

    @Override
    public void undo() {
        // compensating action: in a real system this might
        // revert a ticket status, recall a notification, etc.
        // for now just log that we rolled back
        System.out.println("rolling back task: " + taskId);
    }

    @Override
    public String getDescription() {
        String status = result != null ? result.getStatus().toString() : "PENDING";
        return "ExecuteTask{" + taskId + " via " + agent.getName() + " -> " + status + "}";
    }
}
