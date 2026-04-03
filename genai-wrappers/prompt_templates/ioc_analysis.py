IOC_ANALYSIS_PROMPT = """Analyze the following Indicator of Compromise (IOC) and provide context.

IOC Details:
- Indicator: {indicator}
- Type: {indicator_type}
- Source Feed: {source_feed}
- Confidence: {confidence}%
- Threat Type: {threat_type}

Provide:
1. What this indicator suggests about the threat
2. Potential attack vector
3. Recommended defensive actions
4. Related IOCs to look for

Keep it under 200 words.
"""
