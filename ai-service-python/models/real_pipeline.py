"""
Real offline speech/LLM pipeline. Only imported/used if the heavy deps in
requirements.txt (whisper, transformers, torch, TTS) are installed AND
AI_MODE allows it -- see main.py's provider selection. Kept in a separate
module so importing this file never breaks a lightweight demo run.

Model choices, per the design doc:
  ASR  -> OpenAI Whisper (small/medium) or AI4Bharat IndicWhisper
  MT   -> AI4Bharat IndicTrans2
  TTS  -> AI4Bharat Indic-TTS / Coqui TTS
  Form extraction & announcement phrasing -> a small local LLM (quantized
  Llama-3-8B / Gemma-2), prompted as a strict JSON extractor (Phase 5).
"""
import base64
import io
import json

_whisper_model = None
_indictrans_model = None
_indictrans_tokenizer = None


def _load_whisper():
    global _whisper_model
    if _whisper_model is None:
        import whisper
        # "base" is the practical choice for a CPU-only laptop -- noticeably faster
        # than "small"/"medium" with only a modest accuracy trade-off. Swap to
        # "small" or "medium" if you have a GPU or don't mind slower responses.
        _whisper_model = whisper.load_model("base")
    return _whisper_model


def transcribe(audio_base64: str, language: str) -> dict:
    import tempfile
    import os
    import whisper as whisper_module

    model = _load_whisper()
    audio_bytes = base64.b64decode(audio_base64)

    # Browsers (MediaRecorder) produce WebM/Opus, not plain WAV -- write to a temp
    # file and use Whisper's own loader, which shells out to ffmpeg and handles
    # WebM/MP3/OGG/etc reliably. Requires ffmpeg installed and on PATH.
    with tempfile.NamedTemporaryFile(suffix=".webm", delete=False) as tmp:
        tmp.write(audio_bytes)
        tmp_path = tmp.name

    try:
        audio_array = whisper_module.load_audio(tmp_path)
        domain_prompt = "BCG, OPV, Penta, vaccine, immunization, dose, Mission Indradhanush" if language == "en" else None
        result = model.transcribe(audio_array,language=language,task="transcribe", initial_prompt=domain_prompt)
    finally:
        os.unlink(tmp_path)
    # Whisper doesn't give a single scalar confidence; approximate from segment avg_logprob
    segments = result.get("segments", [])
    if segments:
        avg_logprob = sum(s.get("avg_logprob", -1.0) for s in segments) / len(segments)
        confidence = max(0.0, min(1.0, 1 + avg_logprob))  # rough heuristic mapping
    else:
        confidence = 0.5
    return {"transcript": result["text"].strip(), "confidence": round(confidence, 2)}


def _load_indictrans2():
    global _indictrans_model, _indictrans_tokenizer
    if _indictrans_model is None:
        from transformers import AutoModelForSeq2SeqLM, AutoTokenizer
        model_name = "ai4bharat/indictrans2-indic-en-1B"  # swap to en-indic variant for the reverse direction
        _indictrans_tokenizer = AutoTokenizer.from_pretrained(model_name, trust_remote_code=True)
        _indictrans_model = AutoModelForSeq2SeqLM.from_pretrained(model_name, trust_remote_code=True)
    return _indictrans_model, _indictrans_tokenizer


def translate(text: str, source_lang: str, target_lang: str) -> dict:
    model, tokenizer = _load_indictrans2()
    inputs = tokenizer(text, return_tensors="pt", padding=True, truncation=True)
    outputs = model.generate(**inputs, max_length=256, num_beams=5)
    translated = tokenizer.batch_decode(outputs, skip_special_tokens=True)[0]
    return {"translated_text": translated}


def synthesize(text: str, language: str) -> dict:
    from TTS.api import TTS
    tts = TTS(model_name=f"tts_models/{language}/fairseq/vits")
    wav_bytes_io = io.BytesIO()
    tts.tts_to_file(text=text, file_path="/tmp/_tts_out.wav")
    with open("/tmp/_tts_out.wav", "rb") as f:
        audio_bytes = f.read()
    return {"audio_base64": base64.b64encode(audio_bytes).decode("utf-8")}


def extract_form_fields(text: str, schema: dict) -> dict:
    """
    Strict-JSON extraction prompt against a local quantized LLM (Phase 5.1).
    Requires a local LLM runtime (e.g. llama.cpp via llama-cpp-python) pointed
    at config.LOCAL_LLM_MODEL_PATH. Output is ALWAYS re-validated against the
    schema server-side in Java before persistence -- this function's output
    is never trusted blindly (Phase 5.2 / Phase 9).
    """
    from llama_cpp import Llama
    import config

    llm = Llama(model_path=config.LOCAL_LLM_MODEL_PATH, n_ctx=2048, verbose=False)
    prompt = (
        "Extract structured data from this beneficiary statement.\n"
        f"Return ONLY valid JSON matching this schema: {json.dumps(schema)}\n"
        f'Statement: "{text}"\n'
        "JSON:"
    )
    result = llm(prompt, max_tokens=300, temperature=0.1, stop=["\n\n"])
    raw = result["choices"][0]["text"].strip()
    try:
        fields = json.loads(raw)
    except json.JSONDecodeError:
        fields = {}  # extraction failure -> empty result, employee fills manually
    # Confidence isn't natively returned by the LLM; a production build should
    # derive it from token logprobs or a second self-consistency pass.
    confidence = {k: 0.7 for k in fields}
    return {"fields": fields, "confidence": confidence}
