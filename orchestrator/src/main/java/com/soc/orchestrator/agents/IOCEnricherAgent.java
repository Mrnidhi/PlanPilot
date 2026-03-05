package com.soc.orchestrator.agents;

import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// looks up indicators against threat intel feeds.
// in a real setup this would call out to virustotal, abuseipdb, etc.
// for now it uses a local mock dataset so we can test the pipeline.
public class IOCEnricherAgent implements Agent {
    private static final Logger log = LoggerFactory.getLogger(IOCEnricherAgent.class);

    // mock threat intel -- in prod this would be an external API
    private static final Map<String, Map<String, Object>> KNOWN_IOCS = Map.of(
        "45.33.32.156", Map.of("threat_type", "c2_server", "confidence", 92, "feed", "alienvault"),
        "185.220.101.1", Map.of("threat_type", "tor_exit", "confidence", 85, "feed", "abuseipdb"),
        "91.219.236.222", Map.of("threat_type", "botnet", "confidence", 78, "feed", "threatfox")
    );

    @Override
    public String getName() { return "IOC Enricher"; }

    @Override
    public String getType() { return "ioc_enricher"; }

    @Override
    public AgentResult execute(Map<String, Object> context) {
        long start = System.currentTimeMillis();

        String indicator = (String) context.get("indicator");
        if (indicator == null) {
            return AgentResult.failed("missing 'indicator' in context", 0);
        }

        log.info("enriching indicator: {}", indicator);

        Map<String, Object> output = new HashMap<>();
        if (KNOWN_IOCS.containsKey(indicator)) {
            Map<String, Object> match = KNOWN_IOCS.get(indicator);
            output.put("found", true);
            output.put("threat_type", match.get("threat_type"));
            output.put("confidence", match.get("confidence"));
            output.put("source_feed", match.get("feed"));
            output.put("indicator", indicator);
        } else {
            output.put("found", false);
            output.put("indicator", indicator);
        }

        long elapsed = System.currentTimeMillis() - start;
        return AgentResult.success(output, elapsed);
    }

    @Override
    public void shutdown() {
        log.info("ioc enricher shutting down");
    }
}
