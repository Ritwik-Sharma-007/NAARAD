"""
AI microservice (Phases 4, 5, 6). Called by the Java backend over localhost.

Provider selection is centralized here:
  - config.use_mock() == True  -> models/mock_pipeline (no downloads, no keys needed)
  - Bhashini configured        -> clients/bhashini_client (real govt API, needs registration)
  - AI_MODE=real + local model -> models/real_pipeline (Whisper + IndicTrans2 + local LLM, offline)

Run:  uvicorn main:app --host 0.0.0.0 --port 8000
"""
from fastapi import FastAPI
from pydantic import BaseModel
from typing import Optional, Dict, Any

import config
from models import mock_pipeline

app = FastAPI(title="FieldAssist AI Service", version="1.0.0")


def _provider():
    """Returns the module to use for ASR/MT/TTS calls this request."""
    if config.use_mock():
        return mock_pipeline
    if config.bhashini_configured():
        from clients import bhashini_client
        return bhashini_client
    from models import real_pipeline
    return real_pipeline


def _translate(text: str, source_lang: str, target_lang: str) -> dict:
    """
    Centralized translation routing, checked in priority order:
      1. Bhashini, if configured -- the real government API, always wins once available.
      2. Quick-translate override, if enabled -- free interim provider, no registration needed.
      3. Whatever _provider() would otherwise return (mock, or offline pipeline in AI_MODE=real).
    """
    if config.bhashini_configured():
        from clients import bhashini_client
        return bhashini_client.translate(text, source_lang, target_lang)
    if config.QUICK_TRANSLATE_ENABLED:
        from clients import quick_translate_client
        return quick_translate_client.translate(text, source_lang, target_lang)
    provider = _provider()
    return provider.translate(text, source_lang, target_lang)


# ---------------------------------------------------------------- schemas ----
class AsrRequest(BaseModel):
    audio_base64: str
    language: str


class TranslateRequest(BaseModel):
    text: str
    source_lang: str
    target_lang: str


class TtsRequest(BaseModel):
    text: str
    language: str


class ExtractFormRequest(BaseModel):
    text: str
    schema: str  # JSON string of the service's form_schema_json (Phase 3.2)


class AnnounceRequest(BaseModel):
    message_template: str
    beneficiary_name: str
    target_lang: str


# --------------------------------------------------------------- endpoints ----
@app.get("/health")
def health():
    return {
        "status": "ok",
        "mode": "mock" if config.use_mock() else "live",
        "whisper_enabled": config.WHISPER_ENABLED,
        "quick_translate_enabled": config.QUICK_TRANSLATE_ENABLED,
        "bhashini_configured": config.bhashini_configured(),
    }


@app.post("/asr")
def asr(req: AsrRequest):
    """
    Phase 4: speech -> native-language transcript.

    ASR can run on real Whisper independently of the overall AI_MODE setting
    (see config.WHISPER_ENABLED) -- this lets you demo real transcription
    without also needing the much heavier IndicTrans2/TTS models installed.
    """
    if config.WHISPER_ENABLED:
        from models import real_pipeline
        return real_pipeline.transcribe(req.audio_base64, req.language)
    provider = _provider()
    return provider.transcribe(req.audio_base64, req.language)


@app.post("/translate")
def translate(req: TranslateRequest):
    """Phase 4: native-language transcript -> employee-language text."""
    return _translate(req.text, req.source_lang, req.target_lang)


@app.post("/tts")
def tts(req: TtsRequest):
    """Phase 4 (STS mode only): text -> spoken audio."""
    provider = _provider()
    return provider.synthesize(req.text, req.language)


@app.post("/extract-form")
def extract_form(req: ExtractFormRequest):
    """Phase 5: translated text -> structured form fields, with per-field confidence."""
    import json
    schema_dict = json.loads(req.schema)
    if config.use_mock():
        return mock_pipeline.extract_form_fields(req.text, schema_dict)
    from models import real_pipeline
    return real_pipeline.extract_form_fields(req.text, schema_dict)


@app.post("/scheme-announcement")
def scheme_announcement(req: AnnounceRequest):
    """
    Phase 6 (announcement leg ONLY). Eligibility itself was already decided
    by the Java EligibilityEngine before this is ever called -- this endpoint
    just phrases the pre-approved message and translates/speaks it.
    """
    phrased_en = mock_pipeline.phrase_scheme_announcement(req.message_template, req.beneficiary_name)
    translated = _translate(phrased_en, "en", req.target_lang)
    provider = _provider()
    audio = provider.synthesize(translated["translated_text"], req.target_lang)
    return {
        "text": translated["translated_text"],
        "audio_base64": audio["audio_base64"],
    }
