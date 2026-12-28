-- ============================================================
-- CENTRAL DATABASE SCHEMA (MySQL)
-- Same schema is mirrored in SQLite on each local field node
-- (see 02_schema_sqlite.sql) with local_id/sync_status columns.
-- ============================================================

CREATE DATABASE IF NOT EXISTS fieldassist;
USE fieldassist;

-- ---------------- Departments ----------------
CREATE TABLE departments (
    department_id   INT AUTO_INCREMENT PRIMARY KEY,
    code             VARCHAR(20) UNIQUE NOT NULL,   -- ASHA, AANGANWADI, ADO, ANM, SURVEYOR, PHC
    name             VARCHAR(100) NOT NULL
);

-- ---------------- Users (field employees) ----------------
CREATE TABLE users (
    user_id          INT AUTO_INCREMENT PRIMARY KEY,
    uid              VARCHAR(50) UNIQUE NOT NULL,   -- official govt employee ID
    password_hash    VARCHAR(255) NOT NULL,
    full_name        VARCHAR(150) NOT NULL,
    department_id    INT NOT NULL,
    jurisdiction_id  VARCHAR(50) NOT NULL,          -- village/ward/PHC code the worker covers
    role             VARCHAR(30) DEFAULT 'FIELD_WORKER',
    is_active        BOOLEAN DEFAULT TRUE,
    created_at       TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (department_id) REFERENCES departments(department_id)
);

-- ---------------- Beneficiaries ----------------
CREATE TABLE beneficiaries (
    beneficiary_id   BIGINT AUTO_INCREMENT PRIMARY KEY,
    local_id         VARCHAR(64) UNIQUE,            -- UUID assigned when created offline
    govt_id_type     VARCHAR(20) NOT NULL,          -- AADHAAR, VOTER_ID, RATION_CARD, HEALTH_ID
    govt_id_number   VARCHAR(100) NOT NULL,
    govt_id_hash     VARCHAR(128) NOT NULL,         -- SHA-256 hash, used for lookup/dedup
    name             VARCHAR(150) NOT NULL,
    dob              DATE,
    gender           VARCHAR(10),
    phone            VARCHAR(15),
    address          TEXT,
    jurisdiction_id  VARCHAR(50) NOT NULL,
    photo_ref        VARCHAR(255),
    version          INT DEFAULT 1,                 -- optimistic concurrency for sync
    created_at       TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uq_govtid (govt_id_type, govt_id_hash)
);

-- ---------------- Services (per department catalog) ----------------
CREATE TABLE services (
    service_id        VARCHAR(60) PRIMARY KEY,      -- e.g. 'immunization_bcg'
    department_id      INT NOT NULL,
    name               VARCHAR(150) NOT NULL,
    description         TEXT,
    form_schema_json    JSON NOT NULL,               -- see Phase 3 design
    eligibility_rule_id VARCHAR(60),
    is_active           BOOLEAN DEFAULT TRUE,
    FOREIGN KEY (department_id) REFERENCES departments(department_id)
);

-- ---------------- Service records (submitted forms) ----------------
CREATE TABLE service_records (
    record_id        BIGINT AUTO_INCREMENT PRIMARY KEY,
    local_id         VARCHAR(64) UNIQUE,
    beneficiary_id    BIGINT NOT NULL,
    service_id        VARCHAR(60) NOT NULL,
    employee_id        INT NOT NULL,
    status             ENUM('PENDING','COMPLETED','FAILED') DEFAULT 'PENDING',
    data_json          JSON NOT NULL,                -- filled form fields
    confidence_json     JSON,                          -- per-field ASR/LLM confidence scores
    version            INT DEFAULT 1,
    recorded_at        TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    synced_at           TIMESTAMP NULL,
    FOREIGN KEY (beneficiary_id) REFERENCES beneficiaries(beneficiary_id),
    FOREIGN KEY (service_id) REFERENCES services(service_id),
    FOREIGN KEY (employee_id) REFERENCES users(user_id)
);

-- ---------------- Schemes & eligibility rules ----------------
CREATE TABLE eligibility_rules (
    rule_id          VARCHAR(60) PRIMARY KEY,
    conditions_json   JSON NOT NULL      -- list of {field, op, value}
);

CREATE TABLE schemes (
    scheme_id         VARCHAR(60) PRIMARY KEY,
    name               VARCHAR(150) NOT NULL,
    description         TEXT,
    rule_id             VARCHAR(60) NOT NULL,
    message_template_en TEXT NOT NULL,   -- announcement template, filled + translated at runtime
    FOREIGN KEY (rule_id) REFERENCES eligibility_rules(rule_id)
);

-- ---------------- Audio / speech transcripts (metadata only; audio stays local) ----------------
CREATE TABLE audio_transcripts (
    transcript_id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    record_id           BIGINT,
    language             VARCHAR(20) NOT NULL,
    transcript_text       TEXT,
    translated_text        TEXT,
    confidence_score        DECIMAL(4,3),
    created_at            TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (record_id) REFERENCES service_records(record_id)
);

-- ---------------- Sync log (outbox pattern, mirrored locally) ----------------
CREATE TABLE sync_log (
    log_id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    device_id          VARCHAR(60) NOT NULL,
    table_name          VARCHAR(50) NOT NULL,
    record_local_id      VARCHAR(64) NOT NULL,
    operation             ENUM('CREATE','UPDATE') NOT NULL,
    payload_json           JSON NOT NULL,
    client_timestamp        TIMESTAMP NOT NULL,
    applied_at              TIMESTAMP NULL,
    sync_status              ENUM('PENDING','APPLIED','CONFLICT') DEFAULT 'PENDING'
);

-- Seed departments
INSERT INTO departments (code, name) VALUES
 ('ASHA','ASHA Worker'),
 ('AANGANWADI','Aanganwadi Worker'),
 ('ADO','Agriculture Development Officer'),
 ('ANM','Auxiliary Nurse Midwife'),
 ('SURVEYOR','Surveyor'),
 ('PHC','Primary Health Centre Staff');
