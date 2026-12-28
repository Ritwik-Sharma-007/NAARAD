let mediaRecorder;
let audioChunks = [];
let recording = false;
let audioContext;
let analyser;
let visualizerAnimId;

const micBtn = document.getElementById('micBtn');
const micStatus = document.getElementById('micStatus');
const transcriptBox = document.getElementById('transcriptBox');
const nativeTranscriptEl = document.getElementById('nativeTranscript');
const translatedTextEl = document.getElementById('translatedText');
const visualizer = document.getElementById('micVisualizer');

function getSelectedNativeLang() 
{ 
  return 'en'; 
}

function initVisualizer(stream) {
  if (!visualizer) return;
  audioContext = new (window.AudioContext || window.webkitAudioContext)();
  analyser = audioContext.createAnalyser();
  analyser.fftSize = 64;
  const source = audioContext.createMediaStreamSource(stream);
  source.connect(analyser);
  const bars = visualizer.querySelectorAll('.mic-bar');
  const data = new Uint8Array(analyser.frequencyBinCount);

  function draw() {
    analyser.getByteFrequencyData(data);
    bars.forEach((bar, i) => {
      const val = data[i] || 0;
      bar.style.height = `${Math.max(4, (val / 255) * 36)}px`;
    });
    visualizerAnimId = requestAnimationFrame(draw);
  }
  visualizer.classList.add('active');
  draw();
}

function stopVisualizer() {
  if (visualizerAnimId) cancelAnimationFrame(visualizerAnimId);
  if (audioContext) { audioContext.close(); audioContext = null; }
  if (visualizer) {
    visualizer.classList.remove('active');
    visualizer.querySelectorAll('.mic-bar').forEach((b) => { b.style.height = '8px'; });
  }
}

if (micBtn) {
  micBtn.addEventListener('click', async () => {
    if (!recording) {
      try {
        const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
        mediaRecorder = new MediaRecorder(stream);
        audioChunks = [];
        mediaRecorder.ondataavailable = (e) => audioChunks.push(e.data);
        mediaRecorder.onstop = handleRecordingStop;
        mediaRecorder.start();
        recording = true;
        micBtn.innerHTML = '<span class="pulse-dot"></span> Stop Recording';
        micBtn.classList.add('recording');
        micStatus.innerHTML = '<span class="spinner"></span> Recording — speak now';
        initVisualizer(stream);
      } catch (err) {
        micStatus.textContent = 'Microphone access denied or unavailable.';
      }
    } else {
      mediaRecorder.stop();
      recording = false;
      micBtn.innerHTML = '🎤 Start Recording';
      micBtn.classList.remove('recording');
      micStatus.innerHTML = '<span class="spinner"></span> Processing audio stream...';
      stopVisualizer();
    }
  });
}

function blobToBase64(blob) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onloadend = () => resolve(reader.result.split(',')[1]);
    reader.onerror = reject;
    reader.readAsDataURL(blob);
  });
}

async function handleRecordingStop() {
  micStatus.innerHTML = '<span class="spinner"></span> Transcribing &amp; translating via neural pipeline...';
  if (transcriptBox) transcriptBox.style.display = 'none';

  const audioBlob = new Blob(audioChunks, { type: 'audio/webm' });
  const audioBase64 = await blobToBase64(audioBlob);
  const nativeLang = getSelectedNativeLang();

  const resp = await fetch('/service/voice-fill', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ audioBase64, nativeLang, employeeLang: 'en' }),
  });

  if (!resp.ok) {
    micStatus.textContent = 'Processing failed — verify AI service is online.';
    return;
  }

  const data = await resp.json();
  if (nativeTranscriptEl) nativeTranscriptEl.textContent = data.nativeTranscript || '(no transcript)';
  if (translatedTextEl) translatedTextEl.textContent = data.translatedText || '(no translation)';
  if (transcriptBox) {
    transcriptBox.style.display = 'block';
    transcriptBox.setAttribute('data-reveal', '');
    requestAnimationFrame(() => transcriptBox.classList.add('revealed'));
  }

  micStatus.textContent = '✓ Extraction complete — review fields below before submit.';
  applyExtractedFields(data.fields || {}, data.confidence || {});
}

function applyExtractedFields(fields, confidence) {
  Object.entries(fields).forEach(([key, value]) => {
    const el = document.querySelector(`[data-field][name="${key}"]`);
    if (el) {
      el.value = value;
      el.closest('.form-field')?.classList.add('field-filled');
    }
  });
  document.querySelectorAll('[data-confidence-for]').forEach((dot) => {
    const key = dot.getAttribute('data-confidence-for');
    const score = confidence[key];
    if (score === undefined) { dot.className = 'confidence-dot'; return; }
    dot.className = 'confidence-dot ' + (score >= 0.75 ? 'confidence-high' : 'confidence-low');
    dot.title = score >= 0.75 ? 'High confidence' : 'Low confidence — verify manually';
  });
}

const serviceForm = document.getElementById('serviceForm');
if (serviceForm) {
  serviceForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const formEl = e.target;
    const data = {};
    formEl.querySelectorAll('[data-field]').forEach((el) => { data[el.name] = el.value; });

    const submitBtn = formEl.querySelector('[type="submit"]');
    if (submitBtn) submitBtn.disabled = true;

    const resp = await fetch('/service/submit', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        beneficiaryLocalId: formEl.beneficiaryLocalId.value,
        serviceId: formEl.serviceId.value,
        data,
      }),
    });

    const statusEl = document.getElementById('submitStatus');
    if (statusEl) {
      statusEl.textContent = resp.ok
        ? '✓ Record saved locally — queued for sync.'
        : '✗ Submit failed — retry when connection stabilizes.';
    }
    if (submitBtn) submitBtn.disabled = false;
  });
}
