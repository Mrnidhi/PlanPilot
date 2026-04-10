package com.soc.orchestrator.agents;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

class TriageAgentTest {

    @Test
    void highConfidenceC2GetsCritical() {
        TriageAgent agent = new TriageAgent();
        Map<String, Object> ctx = Map.of(
            "confidence", 90,
            "correlated_events", 50,
            "threat_type", "c2_server"
        );
        AgentResult result = agent.execute(ctx);

        assertTrue(result.isSuccess());
        assertEquals("CRITICAL", result.getOutputs().get("severity"));
    }

    @Test
    void lowConfidenceGetsLowSeverity() {
        TriageAgent agent = new TriageAgent();
        Map<String, Object> ctx = Map.of(
            "confidence", 10,
            "correlated_events", 1,
            "threat_type", "unknown"
        );
        AgentResult result = agent.execute(ctx);

        assertTrue(result.isSuccess());
        String severity = (String) result.getOutputs().get("severity");
        assertTrue(severity.equals("LOW") || severity.equals("MEDIUM"));
    }

    @Test
    void scoreIsInRange() {
        TriageAgent agent = new TriageAgent();
        Map<String, Object> ctx = Map.of("confidence", 50, "correlated_events", 20, "threat_type", "malware");
        AgentResult result = agent.execute(ctx);

        double score = (double) result.getOutputs().get("risk_score");
        assertTrue(score >= 0 && score <= 100, "score should be 0-100 but was " + score);
    }
}
