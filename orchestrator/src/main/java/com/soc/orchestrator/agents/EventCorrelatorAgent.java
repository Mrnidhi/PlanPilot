package com.soc.orchestrator.agents;

import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// takes enriched IOC data and correlates it with recent event patterns.
// in the real world this would query the data lake, but here we
// simulate the correlation logic directly.
public class EventCorrelatorAgent implements Agent {
    private static final Logger log = LoggerFactory.getLogger(EventCorrelatorAgent.class);

    @Override
    public String getName() { return "Event Correlator"; }

    @Override
    public String getType() { return "event_correlator"; }

    @Override
    public AgentResult execute(Map<String, Object> context) {
        long start = System.currentTimeMillis();

        String indicator = (String) context.getOrDefault("indicator", "unknown");
        String timeWindow = (String) context.getOrDefault("time_window", "24h");

        log.info("correlating events for {} within {}", indicator, timeWindow);

        // simulate finding some correlated events
        Map<String, Object> output = new HashMap<>();
        output.put("indicator", indicator);
        output.put("time_window", timeWindow);
        output.put("correlated_events", new Random().nextInt(50) + 1);
        output.put("unique_sources", new Random().nextInt(10) + 1);
        output.put("pattern", "repeated_outbound");

        long elapsed = System.currentTimeMillis() - start;
        return AgentResult.success(output, elapsed);
    }

    @Override
    public void shutdown() {
        log.info("event correlator shutting down");
    }
}
