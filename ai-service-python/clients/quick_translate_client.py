"""
Interim real-translation provider -- no registration or API key needed.

Uses the `deep-translator` library, which calls Google Translate's public
web endpoint directly. This is NOT an official, rate-limit-guaranteed API
(that's what Bhashini is for, and Bhashini should be swapped in once
approved -- see config.py, it takes priority automatically once
BHASHINI_API_KEY/USER_ID are set). This exists purely so the project has
real, working translation while waiting on Bhashini's registration approval,
rather than the system defaulting to a "not implemented" mock.

Language codes: deep-translator uses standard ISO codes (hi, bn, en, etc.)
which match what this project already uses throughout (see dashboard.ejs
language dropdown), so no code mapping is needed.
"""
from deep_translator import GoogleTranslator


def translate(text: str, source_lang: str, target_lang: str) -> dict:
    if not text or not text.strip():
        return {"translated_text": ""}
    try:
        result = GoogleTranslator(source=source_lang, target=target_lang).translate(text)
        return {"translated_text": result}
    except Exception as e:
        # Fail visibly rather than silently -- better for demo debugging than
        # a swallowed exception that just returns the original text unchanged.
        return {"translated_text": f"[translation failed: {e}]"}
