package com.soc.orchestrator.agents;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

class IOCEnricherAgentTest {

    @Test
    void enrichesKnownIndicator() {
        IOCEnricherAgent agent = new IOCEnricherAgent();
        Map<String, Object> ctx = Map.of("indicator", "45.33.32.156");
        AgentResult result = agent.execute(ctx);

        assertTrue(result.isSuccess());
        assertEquals(true, result.getOutputs().get("found"));
        assertEquals("c2_server", result.getOutputs().get("threat_type"));
    }

    @Test
    void handlesUnknownIndicator() {
        IOCEnricherAgent agent = new IOCEnricherAgent();
        Map<String, Object> ctx = Map.of("indicator", "8.8.8.8");
        AgentResult result = agent.execute(ctx);

        assertTrue(result.isSuccess());
        assertEquals(false, result.getOutputs().get("found"));
    }

    @Test
    void failsWithoutIndicator() {
        IOCEnricherAgent agent = new IOCEnricherAgent();
        AgentResult result = agent.execute(Map.of());
        assertFalse(result.isSuccess());
    }
}
