package com.soc.orchestrator.agents;

import java.util.Map;

// strategy pattern -- each agent type implements this interface
// the engine doesn't care which agent runs a task, just that it
// conforms to execute(). makes it trivial to add new agent types.
public interface Agent {
    String getName();
    String getType();
    AgentResult execute(Map<String, Object> context);
    void shutdown();
}
