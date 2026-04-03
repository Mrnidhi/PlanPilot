INCIDENT_SUMMARY_PROMPT = """You are a senior SOC analyst. Given the following structured threat data,
write a concise incident summary for the security team.

Threat Data:
- Source IP: {source_ip}
- Destination: {dest_ip}
- Matched IOC: {ioc_value} (Type: {ioc_type}, Confidence: {confidence}%)
- Correlated Events: {event_count} events over {time_window}
- Risk Score: {risk_score}/100

Requirements:
- 3-5 sentences maximum
- Include recommended immediate actions
- Specify the threat category
- Use professional SOC terminology

Summary:
"""
