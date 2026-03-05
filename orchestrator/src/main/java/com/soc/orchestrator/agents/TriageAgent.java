package com.soc.orchestrator.agents;

import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// assigns a risk score based on multiple signals.
// simpler version of the python threat_scorer -- this one runs
// inside the java orchestrator for quick inline scoring.
public class TriageAgent implements Agent {
    private static final Logger log = LoggerFactory.getLogger(TriageAgent.class);

    @Override
    public String getName() { return "Triage Agent"; }

    @Override
    public String getType() { return "triage"; }

    @Override
    public AgentResult execute(Map<String, Object> context) {
        long start = System.currentTimeMillis();

        int confidence = toInt(context.getOrDefault("confidence", 50));
        int eventCount = toInt(context.getOrDefault("correlated_events", 1));
        String threatType = (String) context.getOrDefault("threat_type", "unknown");

        // weighted score: confidence matters most, then event count
        double score = confidence * 0.4
            + Math.min(eventCount, 100) * 0.3
            + threatTypeFactor(threatType) * 30;

        score = Math.min(100, Math.max(0, score));

        String severity;
        if (score >= 75) severity = "CRITICAL";
        else if (score >= 50) severity = "HIGH";
        else if (score >= 25) severity = "MEDIUM";
        else severity = "LOW";

        log.info("triage: score={}, severity={}", String.format("%.1f", score), severity);

        Map<String, Object> output = new HashMap<>();
        output.put("risk_score", score);
        output.put("severity", severity);
        output.put("recommendation", severity.equals("CRITICAL")
            ? "immediate isolation and forensic analysis"
            : "queue for analyst review");

        long elapsed = System.currentTimeMillis() - start;
        return AgentResult.success(output, elapsed);
    }

    private double threatTypeFactor(String type) {
        return switch (type) {
            case "c2_server", "ransomware" -> 1.0;
            case "botnet", "apt" -> 0.8;
            case "malware" -> 0.6;
            case "phishing" -> 0.4;
            default -> 0.3;
        };
    }

    private int toInt(Object val) {
        if (val instanceof Number) return ((Number) val).intValue();
        try { return Integer.parseInt(val.toString()); }
        catch (NumberFormatException e) { return 0; }
    }

    @Override
    public void shutdown() {
        log.info("triage agent shutting down");
    }
}
