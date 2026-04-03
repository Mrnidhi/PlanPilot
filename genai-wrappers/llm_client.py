"""
LLM client abstraction -- works with ollama (local), openai, or just
a template fallback. the java orchestrator calls us over REST so it
doesn't need to deal with python ML libraries directly.
"""

import os
import time


class LLMClient:
    def __init__(self, backend="template", model="llama3"):
        self.backend_name = backend
        self.model = model
        self._client = None

        if backend == "openai":
            self._init_openai()
        elif backend == "ollama":
            self._init_ollama()
        # "template" needs no init

    def _init_openai(self):
        try:
            import openai
            self._client = openai.OpenAI(api_key=os.environ.get("OPENAI_API_KEY"))
        except ImportError:
            print("openai not installed, falling back to template")
            self.backend_name = "template"

    def _init_ollama(self):
        # ollama just needs to be running locally
        try:
            import requests
            requests.get("http://localhost:11434/api/tags", timeout=2)
        except Exception:
            print("ollama not running, falling back to template")
            self.backend_name = "template"

    def generate(self, prompt, max_tokens=500, temperature=0.3):
        """try up to 3 times with exponential backoff"""
        for attempt in range(3):
            try:
                if self.backend_name == "openai":
                    return self._gen_openai(prompt, max_tokens, temperature)
                elif self.backend_name == "ollama":
                    return self._gen_ollama(prompt, max_tokens, temperature)
                else:
                    return self._gen_template(prompt)
            except Exception as e:
                if attempt == 2:
                    raise RuntimeError(f"LLM failed after 3 attempts: {e}")
                time.sleep(2 ** attempt)

    def _gen_openai(self, prompt, max_tokens, temp):
        resp = self._client.chat.completions.create(
            model=self.model or "gpt-4o-mini",
            messages=[{"role": "user", "content": prompt}],
            max_tokens=max_tokens,
            temperature=temp,
        )
        return resp.choices[0].message.content.strip()

    def _gen_ollama(self, prompt, max_tokens, temp):
        import requests
        resp = requests.post(
            "http://localhost:11434/api/generate",
            json={"model": self.model, "prompt": prompt, "stream": False},
            timeout=60,
        )
        return resp.json().get("response", "")

    def _gen_template(self, prompt):
        # just echo back a structured response for testing
        return f"[Template] Processed prompt ({len(prompt)} chars). Use a real LLM backend for production output."
