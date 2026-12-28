"""
Real integration client for Bhashini -- India's Digital India Bhashini
Division API for ASR, translation (NMT), and TTS across Indian languages.
This is the actual govt-provided API for exactly this problem (multilingual
public service delivery), so it's the natural production path once you
register: https://bhashini.gov.in/ulca/user/register

Bhashini's flow has two steps:
  1. Pipeline config discovery: given task + source/target language, ask
     which model/service serves it (returns a callbackUrl + auth token).
  2. Pipeline compute: send the actual audio/text to that callbackUrl.

This client implements that real two-step contract. It requires
BHASHINI_API_KEY / BHASHINI_USER_ID (config.py) to run -- without them,
main.py routes to the mock implementations instead so development doesn't
block on registration approval time.
"""
import requests
import config

PIPELINE_CONFIG_URL = f"{config.BHASHINI_INFERENCE_URL}/ulca/apis/v0/model/getModelsPipeline"

TASK_ASR = "asr"
TASK_TRANSLATION = "translation"
TASK_TTS = "tts"


def _auth_headers():
    return {
        "userID": config.BHASHINI_USER_ID,
        "ulcaApiKey": config.BHASHINI_API_KEY,
        "Content-Type": "application/json",
    }


def _get_pipeline(task: str, source_lang: str, target_lang: str | None = None):
    task_config = {"taskType": task, "config": {"language": {"sourceLanguage": source_lang}}}
    if target_lang:
        task_config["config"]["language"]["targetLanguage"] = target_lang

    payload = {
        "pipelineTasks": [task_config],
        "pipelineRequestConfig": {"pipelineId": "64392f96daac500b55c543cd"},  # Bhashini's public pipeline ID
    }
    resp = requests.post(PIPELINE_CONFIG_URL, json=payload, headers=_auth_headers(), timeout=15)
    resp.raise_for_status()
    return resp.json()


def transcribe(audio_base64: str, language: str) -> dict:
    """Real ASR call. Returns {"transcript": str, "confidence": float}."""
    pipeline = _get_pipeline(TASK_ASR, language)
    compute_url = pipeline["pipelineInferenceAPIEndPoint"]["callbackUrl"]
    inference_key = pipeline["pipelineInferenceAPIEndPoint"]["inferenceApiKey"]["value"]

    body = {
        "pipelineTasks": [{"taskType": TASK_ASR, "config": {"language": {"sourceLanguage": language}}}],
        "inputData": {"audio": [{"audioContent": audio_base64}]},
    }
    resp = requests.post(compute_url, json=body,
                          headers={"Authorization": inference_key}, timeout=30)
    resp.raise_for_status()
    data = resp.json()
    transcript = data["pipelineResponse"][0]["output"][0]["source"]
    return {"transcript": transcript, "confidence": 0.9}  # Bhashini doesn't always return confidence per-call


def translate(text: str, source_lang: str, target_lang: str) -> dict:
    """Real NMT call via IndicTrans2-backed Bhashini pipeline."""
    pipeline = _get_pipeline(TASK_TRANSLATION, source_lang, target_lang)
    compute_url = pipeline["pipelineInferenceAPIEndPoint"]["callbackUrl"]
    inference_key = pipeline["pipelineInferenceAPIEndPoint"]["inferenceApiKey"]["value"]

    body = {
        "pipelineTasks": [{"taskType": TASK_TRANSLATION,
                            "config": {"language": {"sourceLanguage": source_lang, "targetLanguage": target_lang}}}],
        "inputData": {"input": [{"source": text}]},
    }
    resp = requests.post(compute_url, json=body,
                          headers={"Authorization": inference_key}, timeout=30)
    resp.raise_for_status()
    data = resp.json()
    translated = data["pipelineResponse"][0]["output"][0]["target"]
    return {"translated_text": translated}


def synthesize(text: str, language: str) -> dict:
    """Real TTS call. Returns {"audio_base64": str}."""
    pipeline = _get_pipeline(TASK_TTS, language)
    compute_url = pipeline["pipelineInferenceAPIEndPoint"]["callbackUrl"]
    inference_key = pipeline["pipelineInferenceAPIEndPoint"]["inferenceApiKey"]["value"]

    body = {
        "pipelineTasks": [{"taskType": TASK_TTS, "config": {"language": {"sourceLanguage": language}}}],
        "inputData": {"input": [{"source": text}]},
    }
    resp = requests.post(compute_url, json=body,
                          headers={"Authorization": inference_key}, timeout=30)
    resp.raise_for_status()
    data = resp.json()
    audio_b64 = data["pipelineResponse"][0]["audio"][0]["audioContent"]
    return {"audio_base64": audio_b64}
