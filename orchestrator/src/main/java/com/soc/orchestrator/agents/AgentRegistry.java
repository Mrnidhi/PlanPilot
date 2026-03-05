package com.soc.orchestrator.agents;

import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// looks up agents by type name. all available agents register here
// on startup. the workflow engine queries this to find the right
// agent for each task.
public class AgentRegistry {
    private static final Logger log = LoggerFactory.getLogger(AgentRegistry.class);
    private final Map<String, Agent> agents = new HashMap<>();

    public void register(Agent agent) {
        agents.put(agent.getType(), agent);
        log.info("registered agent: {} ({})", agent.getName(), agent.getType());
    }

    public Agent get(String agentType) {
        Agent agent = agents.get(agentType);
        if (agent == null) {
            throw new IllegalArgumentException("no agent registered for type: " + agentType);
        }
        return agent;
    }

    public boolean has(String agentType) {
        return agents.containsKey(agentType);
    }

    public Collection<Agent> getAll() {
        return Collections.unmodifiableCollection(agents.values());
    }

    public void shutdownAll() {
        agents.values().forEach(Agent::shutdown);
    }
}
