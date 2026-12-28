# FieldAssist — Offline-First Multilingual AI Assistant for Govt Field Workers

A reference implementation covering all 10 phases of the design doc: Java backend,
Python AI microservice, Node.js frontend, MySQL (central) + SQLite (local field node).

## What's real vs. mocked (read this first)

Being upfront about this, per the project's own Phase 10 design principle:

| Component | Status |
|---|---|
| Login, JWT auth, beneficiary CRUD, offline registration | **Real**, fully working |
| Sync outbox pattern & conflict-resolution policy | **Real logic**, `drainOutbox()`/`pullUpdates()` left as documented extension points — wire to a `SyncOutboxRepository` to fully activate |
| Eligibility rule engine | **Real**, deterministic, works today |
| Aadhaar/govt ID lookup | **Mocked** (`MockAadhaarProvider.java`) — real UIDAI e-KYC requires licensed AUA/KUA registration a hackathon team won't have. Swap in `RealUidaiProvider.java.template` once licensed. |
| Speech (ASR/MT/TTS) | **Mocked by default** (`mock_pipeline.py`) so the whole system runs with no downloads/keys. Two real paths are implemented and ready to activate: **Bhashini** (`clients/bhashini_client.py` — India's own Digital India language API, needs free registration at bhashini.gov.in) and **fully offline** (`models/real_pipeline.py` — Whisper + IndicTrans2 + local LLM, needs model downloads + optionally a GPU). |
| Form auto-extraction | **Mocked** keyword-based extractor by default; real LLM-JSON-extraction prompt implemented in `real_pipeline.py`, needs a local quantized model (e.g. via `llama-cpp-python`). |
| Frontend voice capture | Browser `MediaRecorder` wired in, but `voice-form.js` currently sends a **canned demo transcript** to the extraction endpoint rather than real captured audio, to keep the demo path working without live ASR. See the code comment in that file for the one change needed to wire it live. |

## Architecture

```
┌─────────────────────────────── FIELD NODE (offline-capable) ───────────────────────────────┐
│                                                                                                │
│  Node.js Frontend (:3000)  ──►  Java Backend (:8080, Spring Boot)  ──►  Python AI (:8000)     │
│       login/dashboard/          auth · beneficiary · service        ──►  ASR/MT/TTS/LLM        │
│       forms/scheme UI           records · eligibility · sync             (mock/Bhashini/offline)│
│                                        │                                                        │
│                                   SQLite (local_node.db)                                        │
└────────────────────────────────────────┼─────────────────────────────────────────────────────┘
                                          │  Sync Service (Phase 7) — pushes/pulls when online
                                          ▼
┌────────────────────────────── CENTRAL SERVER (state/govt level) ────────────────────────────┐
│              Java Backend (:9090, --spring.profiles.active=central)  ──►  MySQL                │
└────────────────────────────────────────────────────────────────────────────────────────────────┘
```

## Quick start (local field node, all mocked — no API keys or database installs needed)

```bash
docker compose up --build
```

That's it — **you do not need to install SQLite, MySQL, or any database software.**
The backend container auto-creates and seeds the local SQLite database on its first
start (see `backend-java/docker-entrypoint.sh`), including a working bcrypt password
hash for the demo login.

Then visit `http://localhost:3000`. Demo login: **uid `ASHA001`, password `demo123`**,
department "ASHA Worker".

To reset to a clean database, stop the containers and delete `backend-java/data/local_node.db`
— it will be recreated fresh on the next `docker compose up`.

## First-time setup (without Docker)

If you're not using Docker, you do need the `sqlite3` CLI installed (it's a tiny,
single-file tool — not a database server) to load the schema once:

**1. Database**
```bash
mkdir -p backend-java/data
sqlite3 backend-java/data/local_node.db < database/02_schema_sqlite.sql
sqlite3 backend-java/data/local_node.db \
  "UPDATE users SET password_hash='\$2b\$10\$f5YUMMpQk6HOpTZa3e6QROzSgw.aEbBy1zTQ.FPLmdwO3MVhHhxcC' WHERE uid='ASHA001';"
```
This sets the demo login to uid `ASHA001` / password `demo123`.

**2. AI service
```bash
cd ai-service-python
pip install -r requirements.txt
cp .env.example .env         # fill in BHASHINI_API_KEY etc. if going live
uvicorn main:app --reload --port 8000
```

**3. Java backend**
```bash
cd backend-java
mvn spring-boot:run
```

**4. Frontend**
```bash
cd frontend-node
npm install
npm start
```

## Going from mock to real, step by step

1. **Speech (recommended first)**: register at bhashini.gov.in, drop the keys into
   `ai-service-python/.env`, set `AI_MODE=auto` (default) — the service will pick up
   Bhashini automatically over the mock, no code changes needed.
2. **Govt ID lookup**: once you have licensed UIDAI/state e-Governance API access,
   rename `RealUidaiProvider.java.template` → `.java`, add `@Service` + `@Primary`,
   remove `@Primary` from `MockAadhaarProvider`.
3. **Offline LLM/ASR** (for true no-internet operation): download Whisper + IndicTrans2
   weights, install the heavy deps in `requirements.txt`, set `AI_MODE=real`.
4. **Sync**: implement `SyncOutboxRepository` (SQLite) and wire it into
   `SyncService.drainOutbox()` / `pullUpdates()` — the conflict-resolution policy
   (`resolveConflict()`) is already implemented and unit-testable independently.

## Project layout

```
database/            MySQL + SQLite schemas, seed data
backend-java/         Spring Boot: auth, beneficiary, service records, eligibility, sync
ai-service-python/    FastAPI: ASR/MT/TTS/extraction, mock + Bhashini + offline providers
frontend-node/        Express + EJS: login, dashboard, lookup, voice form, scheme announce
docker-compose.yml     One-command local field-node stack
```

## Known gaps to close before a full production build

- Sync outbox drain/pull are documented extension points, not yet wired to a repository.
- Session's employee ID is hardcoded to `1` in a few frontend routes — replace with the
  real authenticated user ID from the JWT once multi-user demo accounts are seeded.
- Only one department (ASHA) and one service (BCG immunization) are fully wired
  end-to-end as the demo path; the schema supports all six departments (Phase 3),
  extending coverage is largely seed-data + form-schema work, not new architecture.
- Add unit tests (Phase 9) — `EligibilityEngine` and `BeneficiaryService` are the
  highest-value places to start given they're pure logic with no external calls.
