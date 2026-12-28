-- ============================================================
-- LOCAL NODE SCHEMA (SQLite) -- runs on the field worker's device
-- Mirrors the central MySQL schema. Every write here is immediate;
-- sync to central happens later via the Sync Service (Phase 7).
-- ============================================================

PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS departments (
    department_id   INTEGER PRIMARY KEY,
    code             TEXT UNIQUE NOT NULL,
    name             TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS users (
    user_id          INTEGER PRIMARY KEY,
    uid              TEXT UNIQUE NOT NULL,
    password_hash    TEXT NOT NULL,
    full_name        TEXT NOT NULL,
    department_id    INTEGER NOT NULL,
    jurisdiction_id  TEXT NOT NULL,
    role             TEXT DEFAULT 'FIELD_WORKER',
    is_active        INTEGER DEFAULT 1
);

CREATE TABLE IF NOT EXISTS beneficiaries (
    beneficiary_id   INTEGER PRIMARY KEY AUTOINCREMENT,
    local_id         TEXT UNIQUE NOT NULL,      -- always set locally, even before central sync
    central_id       INTEGER,                    -- filled in once synced
    govt_id_type     TEXT NOT NULL,
    govt_id_number   TEXT NOT NULL,
    govt_id_hash     TEXT NOT NULL,
    name             TEXT NOT NULL,
    dob              TEXT,
    gender           TEXT,
    phone            TEXT,
    address          TEXT,
    jurisdiction_id  TEXT NOT NULL,
    photo_ref        TEXT,
    version          INTEGER DEFAULT 1,
    created_at       TEXT DEFAULT CURRENT_TIMESTAMP,
    updated_at       TEXT DEFAULT CURRENT_TIMESTAMP,
    sync_status      TEXT DEFAULT 'PENDING_CREATE'  -- PENDING_CREATE | PENDING_UPDATE | SYNCED
);
CREATE INDEX IF NOT EXISTS idx_beneficiary_hash ON beneficiaries(govt_id_hash);

CREATE TABLE IF NOT EXISTS services (
    service_id          TEXT PRIMARY KEY,
    department_id        INTEGER NOT NULL,
    name                  TEXT NOT NULL,
    description            TEXT,
    form_schema_json        TEXT NOT NULL,
    eligibility_rule_id      TEXT,
    is_active                INTEGER DEFAULT 1
);

CREATE TABLE IF NOT EXISTS service_records (
    record_id         INTEGER PRIMARY KEY AUTOINCREMENT,
    local_id           TEXT UNIQUE NOT NULL,
    central_id           INTEGER,
    beneficiary_local_id  TEXT NOT NULL,
    service_id             TEXT NOT NULL,
    employee_id              INTEGER NOT NULL,
    status                    TEXT DEFAULT 'PENDING',
    data_json                  TEXT NOT NULL,
    confidence_json              TEXT,
    version                      INTEGER DEFAULT 1,
    recorded_at                    TEXT DEFAULT CURRENT_TIMESTAMP,
    sync_status                      TEXT DEFAULT 'PENDING_CREATE',
    FOREIGN KEY (beneficiary_local_id) REFERENCES beneficiaries(local_id)
);

CREATE TABLE IF NOT EXISTS eligibility_rules (
    rule_id          TEXT PRIMARY KEY,
    conditions_json   TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS schemes (
    scheme_id           TEXT PRIMARY KEY,
    name                  TEXT NOT NULL,
    description             TEXT,
    rule_id                   TEXT NOT NULL,
    message_template_en         TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS sync_outbox (
    outbox_id          INTEGER PRIMARY KEY AUTOINCREMENT,
    table_name           TEXT NOT NULL,
    record_local_id        TEXT NOT NULL,
    operation                 TEXT NOT NULL,   -- CREATE | UPDATE
    payload_json                TEXT NOT NULL,
    client_timestamp               TEXT DEFAULT CURRENT_TIMESTAMP,
    sync_status                      TEXT DEFAULT 'PENDING'  -- PENDING | SYNCED | CONFLICT
);

-- ---------------- Seed data for demo ----------------
INSERT OR IGNORE INTO departments (department_id, code, name) VALUES
 (1,'ASHA','ASHA Worker'),
 (2,'AANGANWADI','Aanganwadi Worker'),
 (3,'ADO','Agriculture Development Officer'),
 (4,'ANM','Auxiliary Nurse Midwife'),
 (5,'SURVEYOR','Surveyor'),
 (6,'PHC','Primary Health Centre Staff');

-- demo user, uid=ASHA001 password=demo123 (bcrypt hash generated in AuthService seeding, see README)
INSERT OR IGNORE INTO users (user_id, uid, password_hash, full_name, department_id, jurisdiction_id, role) VALUES
 (1, 'ASHA001', '$2a$10$replace.with.real.bcrypt.hash.at.setup', 'Sunita Devi', 1, 'VLG-0231', 'FIELD_WORKER');

INSERT OR IGNORE INTO services (service_id, department_id, name, description, form_schema_json, eligibility_rule_id) VALUES
('immunization_bcg', 1, 'BCG Immunization', 'BCG vaccine record for infants',
 '{"fields":[{"key":"vaccine_name","type":"select","options":["BCG","OPV","Penta"]},{"key":"dose_number","type":"number"},{"key":"next_due_date","type":"date"},{"key":"remarks","type":"voice_text"}]}',
 'immunization_age_0_5');

INSERT OR IGNORE INTO eligibility_rules (rule_id, conditions_json) VALUES
('immunization_age_0_5', '[{"field":"age_years","op":"<=","value":5},{"field":"vaccination_status","op":"!=","value":"complete"}]');

INSERT OR IGNORE INTO schemes (scheme_id, name, description, rule_id, message_template_en) VALUES
('mission_indradhanush', 'Mission Indradhanush', 'Full immunization coverage for children under 5',
 'immunization_age_0_5',
 'Good news {beneficiary_name}. Your child is eligible for free vaccination under Mission Indradhanush. Please visit the nearest PHC on the next scheduled date.');
