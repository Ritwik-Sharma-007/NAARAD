"""
Central config for the AI microservice.

MOCK_MODE controls whether real models/APIs are used or lightweight
deterministic stand-ins. Default is auto-detect: if no API keys / model
weights are configured, the service falls back to mock so the rest of the
system (Java backend, Node frontend, sync, eligibility) can be built and
demoed without needing GPU hardware or live credentials.
"""
import os
from dotenv import load_dotenv

load_dotenv()

# ---- Bhashini (Govt of India's National Language Translation Mission API) ----
# Register at https://bhashini.gov.in to get these. Real endpoint/pipeline IDs
# vary by task (ASR/MT/TTS) and are returned by Bhashini's /pipeline/config
# discovery call at runtime -- see clients/bhashini_client.py for the real flow.
BHASHINI_API_KEY = os.getenv("BHASHINI_API_KEY", "")
BHASHINI_USER_ID = os.getenv("BHASHINI_USER_ID", "")
BHASHINI_INFERENCE_URL = os.getenv("BHASHINI_INFERENCE_URL", "https://meity-auth.ulcacontrib.org")

# ---- Optional local/offline LLM for form extraction & announcement phrasing ----
LOCAL_LLM_MODEL_PATH = os.getenv("LOCAL_LLM_MODEL_PATH", "")   # e.g. path to a GGUF quantized model
OPENAI_API_KEY = os.getenv("OPENAI_API_KEY", "")                # optional, if using a hosted LLM instead

# ---- Mode ----
# "auto"  -> use real integrations if keys/models are present, else mock
# "mock"  -> always mock (fast, deterministic, good for demo rehearsal)
# "real"  -> always attempt real calls (fails loudly if not configured)
AI_MODE = os.getenv("AI_MODE", "auto")

# ---- ASR override ----
# Real speech-to-text (Whisper) can be switched on independently of AI_MODE,
# so you get real transcription without also needing the much heavier
# IndicTrans2 translation model or a TTS model installed. Set to "true" once
# you've installed the whisper dependencies (see requirements.txt).
WHISPER_ENABLED = os.getenv("WHISPER_ENABLED", "false").lower() == "true"

# ---- Translation override (interim, no registration needed) ----
# Uses a free public translation endpoint (via the deep-translator library)
# so real translation works immediately, without waiting on Bhashini API
# approval. Swap to Bhashini later by just setting BHASHINI_API_KEY/USER_ID --
# no code change needed, Bhashini takes priority automatically once configured.
QUICK_TRANSLATE_ENABLED = os.getenv("QUICK_TRANSLATE_ENABLED", "false").lower() == "true"

def bhashini_configured() -> bool:
    return bool(BHASHINI_API_KEY and BHASHINI_USER_ID)

def use_mock() -> bool:
    if AI_MODE == "mock":
        return True
    if AI_MODE == "real":
        return False
    return not bhashini_configured()  # auto mode
