package com.soc.orchestrator.commands;

import com.soc.orchestrator.agents.AgentResult;

public class CommandResult {
    private final boolean success;
    private final String message;
    private final AgentResult agentResult;

    public CommandResult(boolean success, String message, AgentResult agentResult) {
        this.success = success;
        this.message = message;
        this.agentResult = agentResult;
    }

    public static CommandResult from(AgentResult result) {
        return new CommandResult(result.isSuccess(), result.toString(), result);
    }

    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }
    public AgentResult getAgentResult() { return agentResult; }
}
