TRIAGE_RECOMMENDATION_PROMPT = """Based on the following alert data, provide a triage recommendation.

Alert:
- Severity: {severity}
- Risk Score: {risk_score}/100
- Source: {source_ip}
- Threat Type: {threat_type}
- Event Count: {event_count}
- Duration: {duration_hours} hours

Provide:
1. Priority level (P1-P4)
2. Recommended response team (IR, SOC L1, SOC L2, Threat Intel)
3. Immediate actions (2-3 bullet points)
4. Escalation criteria

Keep under 150 words.
"""
