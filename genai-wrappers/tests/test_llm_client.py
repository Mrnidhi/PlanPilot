"""tests for the llm client and prompt templates"""

import sys
import os
sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..'))

from llm_client import LLMClient
from prompt_templates.incident_summary import INCIDENT_SUMMARY_PROMPT
from prompt_templates.ioc_analysis import IOC_ANALYSIS_PROMPT
from prompt_templates.triage_recommendation import TRIAGE_RECOMMENDATION_PROMPT


class TestLLMClient:
    def test_template_backend(self):
        client = LLMClient(backend="template")
        result = client.generate("test prompt")
        assert result is not None
        assert len(result) > 0

    def test_returns_string(self):
        client = LLMClient(backend="template")
        result = client.generate("what is 2+2")
        assert isinstance(result, str)


class TestPromptTemplates:
    def test_incident_summary_formats(self):
        prompt = INCIDENT_SUMMARY_PROMPT.format(
            source_ip="10.0.0.1",
            dest_ip="45.33.32.156",
            ioc_value="45.33.32.156",
            ioc_type="ip",
            confidence=92,
            event_count=47,
            time_window="2h",
            risk_score=85,
        )
        assert "10.0.0.1" in prompt
        assert "45.33.32.156" in prompt
        assert "47" in prompt

    def test_ioc_analysis_formats(self):
        prompt = IOC_ANALYSIS_PROMPT.format(
            indicator="45.33.32.156",
            indicator_type="ip",
            source_feed="alienvault",
            confidence=92,
            threat_type="c2_server",
        )
        assert "45.33.32.156" in prompt
        assert "c2_server" in prompt

    def test_triage_formats(self):
        prompt = TRIAGE_RECOMMENDATION_PROMPT.format(
            severity="CRITICAL",
            risk_score=90,
            source_ip="192.168.1.100",
            threat_type="ransomware",
            event_count=100,
            duration_hours=4.5,
        )
        assert "CRITICAL" in prompt
        assert "ransomware" in prompt
