"""
Deterministic mock implementations of the speech/LLM pipeline.

WHY THIS EXISTS: real offline ASR/MT/TTS (Whisper + IndicTrans2 + Coqui TTS)
needs multi-GB model downloads and ideally a GPU -- not realistic to assume
for every dev machine or judge's laptop. This module lets the entire system
(Java backend, Node frontend, sync, eligibility engine) be built, tested, and
demoed correctly end-to-end. Swap in real_pipeline.py's functions (same
signatures) once models are downloaded on the target field device.
"""
import base64
import random

# A tiny canned phrase bank per language, keyed loosely by common demo scenarios.
# In a real demo you would instead route to real_pipeline.transcribe() once
# Whisper/IndicTrans2 are installed locally (see real_pipeline.py).
_DEMO_TRANSCRIPTS = {
    "hi": "मेरे बच्चे को आज टीका लग गया है, कोई परेशानी नहीं हुई।",
    "bn": "আমার শিশুকে আজ টিকা দেওয়া হয়েছে, কোনো সমস্যা হয়নি।",
    "default": "The child was vaccinated today with no complications.",
}

_TRANSLATIONS_TO_EN = {
    "मेरे बच्चे को आज टीका लग गया है, कोई परेशानी नहीं हुई।":
        "My child was vaccinated today, there were no problems.",
    "আমার শিশুকে আজ টিকা দেওয়া হয়েছে, কোনো সমস্যা হয়নি।":
        "My child was vaccinated today, there were no problems.",
}


def transcribe(audio_base64: str, language: str) -> dict:
    """Mock ASR. In real use this would decode audio_base64 and run Whisper/IndicWhisper."""
    transcript = _DEMO_TRANSCRIPTS.get(language, _DEMO_TRANSCRIPTS["default"])
    return {"transcript": transcript, "confidence": round(random.uniform(0.82, 0.97), 2)}


def translate(text: str, source_lang: str, target_lang: str) -> dict:
    """Mock MT. Real use would call IndicTrans2 (see real_pipeline.py)."""
    if target_lang == "en":
        translated = _TRANSLATIONS_TO_EN.get(text, f"[translated to en]: {text}")
    else:
        translated = f"[translated to {target_lang}]: {text}"
    return {"translated_text": translated}


def synthesize(text: str, language: str) -> dict:
    """Mock TTS. Returns a tiny silent WAV as base64 so the audio pipeline is exercised end-to-end."""
    silent_wav_header = (
        b"RIFF$\x00\x00\x00WAVEfmt \x10\x00\x00\x00\x01\x00\x01\x00"
        b"\x44\xac\x00\x00\x88X\x01\x00\x02\x00\x10\x00data\x00\x00\x00\x00"
    )
    return {"audio_base64": base64.b64encode(silent_wav_header).decode("utf-8"), "text": text}


def extract_form_fields(text: str, schema: dict) -> dict:
    """
    Mock structured extraction. Real use would prompt a local LLM (Llama-3-8B /
    Gemma quantized, or a hosted model) with the schema + text and parse JSON
    back -- see real_pipeline.extract_form_fields() for that prompt template.
    This mock does simple keyword-based field filling so the extraction ->
    validation -> employee-review UI flow (Phase 5) can be built and tested now.
    """
    fields = {}
    confidence = {}
    text_lower = text.lower()

    for field in schema.get("fields", []):
        key = field["key"]
        if field["type"] == "select" and "vaccine_name" in key:
            for option in field.get("options", []):
                if option.lower() in text_lower:
                    fields[key] = option
                    confidence[key] = 0.88
                    break
        elif field["type"] == "voice_text":
            fields[key] = text
            confidence[key] = 0.95
        elif field["type"] == "number" and "dose" in key:
            fields[key] = 1
            confidence[key] = 0.5  # low confidence -- not actually extracted, flagged for review
        # date fields intentionally left blank -- low-confidence guesses on dates are
        # exactly the kind of field that should go to employee review, not be auto-filled

    return {"fields": fields, "confidence": confidence}


def phrase_scheme_announcement(message_template: str, beneficiary_name: str) -> str:
    return message_template.replace("{beneficiary_name}", beneficiary_name)
