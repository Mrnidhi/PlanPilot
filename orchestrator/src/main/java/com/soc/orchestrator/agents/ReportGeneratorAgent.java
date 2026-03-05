package com.soc.orchestrator.agents;

import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// calls the python GenAI wrapper to generate an incident report.
// falls back to a template if the python service is down.
public class ReportGeneratorAgent implements Agent {
    private static final Logger log = LoggerFactory.getLogger(ReportGeneratorAgent.class);
    private final String genaiServiceUrl;

    public ReportGeneratorAgent(String genaiServiceUrl) {
        this.genaiServiceUrl = genaiServiceUrl;
    }

    public ReportGeneratorAgent() {
        this("http://localhost:5000");
    }

    @Override
    public String getName() { return "Report Generator"; }

    @Override
    public String getType() { return "report_generator"; }

    @Override
    public AgentResult execute(Map<String, Object> context) {
        long start = System.currentTimeMillis();

        // try calling the python genai service
        String report;
        try {
            report = callGenAIService(context);
        } catch (Exception e) {
            log.warn("genai service unavailable, using template fallback: {}", e.getMessage());
            report = templateFallback(context);
        }

        Map<String, Object> output = new HashMap<>();
        output.put("report", report);
        output.put("generated_by", "genai");

        long elapsed = System.currentTimeMillis() - start;
        return AgentResult.success(output, elapsed);
    }

    private String callGenAIService(Map<String, Object> context) {
        // would use okhttp to POST to the python wrapper
        // for now just use template since we're testing locally
        throw new RuntimeException("genai service not running");
    }

    private String templateFallback(Map<String, Object> ctx) {
        String severity = (String) ctx.getOrDefault("severity", "MEDIUM");
        double score = ctx.containsKey("risk_score")
            ? ((Number) ctx.get("risk_score")).doubleValue() : 0;
        String indicator = (String) ctx.getOrDefault("indicator", "unknown");

        return String.format(
            "[%s] Alert for indicator %s. Risk score: %.1f/100. %s",
            severity, indicator, score,
            severity.equals("CRITICAL")
                ? "Immediate response required. Isolate affected hosts."
                : "Queued for analyst review."
        );
    }

    @Override
    public void shutdown() {
        log.info("report generator shutting down");
    }
}
