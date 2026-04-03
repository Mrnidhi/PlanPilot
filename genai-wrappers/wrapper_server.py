"""
REST wrapper that the java orchestrator calls via HTTP.
provides endpoints for generating summaries, analyzing IOCs,
and generating triage recommendations.
"""

from flask import Flask, request, jsonify
from llm_client import LLMClient
from prompt_templates.incident_summary import INCIDENT_SUMMARY_PROMPT
from prompt_templates.ioc_analysis import IOC_ANALYSIS_PROMPT
from prompt_templates.triage_recommendation import TRIAGE_RECOMMENDATION_PROMPT

import os

app = Flask(__name__)
llm = LLMClient(backend=os.environ.get("LLM_BACKEND", "template"))


@app.route("/api/health", methods=["GET"])
def health():
    return jsonify({"status": "ok", "backend": llm.backend_name})


@app.route("/api/summarize", methods=["POST"])
def summarize():
    data = request.json
    prompt = INCIDENT_SUMMARY_PROMPT.format(
        source_ip=data.get("source_ip", "unknown"),
        dest_ip=data.get("dest_ip", "unknown"),
        ioc_value=data.get("ioc_value", "unknown"),
        ioc_type=data.get("ioc_type", "unknown"),
        confidence=data.get("confidence", 0),
        event_count=data.get("event_count", 0),
        time_window=data.get("time_window", "unknown"),
        risk_score=data.get("risk_score", 0),
    )
    try:
        summary = llm.generate(prompt, max_tokens=300, temperature=0.3)
        return jsonify({"summary": summary, "status": "ok"})
    except Exception as e:
        return jsonify({"summary": None, "status": "error", "error": str(e)}), 500


@app.route("/api/analyze-ioc", methods=["POST"])
def analyze_ioc():
    data = request.json
    prompt = IOC_ANALYSIS_PROMPT.format(
        indicator=data.get("indicator", "unknown"),
        indicator_type=data.get("indicator_type", "unknown"),
        source_feed=data.get("source_feed", "unknown"),
        confidence=data.get("confidence", 0),
        threat_type=data.get("threat_type", "unknown"),
    )
    try:
        analysis = llm.generate(prompt, max_tokens=300, temperature=0.3)
        return jsonify({"analysis": analysis, "status": "ok"})
    except Exception as e:
        return jsonify({"analysis": None, "status": "error", "error": str(e)}), 500


@app.route("/api/triage", methods=["POST"])
def triage():
    data = request.json
    prompt = TRIAGE_RECOMMENDATION_PROMPT.format(
        severity=data.get("severity", "MEDIUM"),
        risk_score=data.get("risk_score", 0),
        source_ip=data.get("source_ip", "unknown"),
        threat_type=data.get("threat_type", "unknown"),
        event_count=data.get("event_count", 0),
        duration_hours=data.get("duration_hours", 0),
    )
    try:
        rec = llm.generate(prompt, max_tokens=200, temperature=0.3)
        return jsonify({"recommendation": rec, "status": "ok"})
    except Exception as e:
        return jsonify({"recommendation": None, "status": "error", "error": str(e)}), 500


if __name__ == "__main__":
    port = int(os.environ.get("PORT", 5000))
    app.run(host="0.0.0.0", port=port, debug=True)
