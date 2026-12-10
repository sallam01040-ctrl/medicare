CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE users (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    email varchar(255) NOT NULL,
    password_hash varchar(255) NOT NULL,
    role varchar(20) NOT NULL CHECK (role IN ('PATIENT', 'DOCTOR', 'ADMIN')),
    status varchar(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    full_name varchar(150) NOT NULL,
    phone varchar(40),
    preferred_language varchar(10) NOT NULL DEFAULT 'en' CHECK (preferred_language IN ('en', 'ar')),
    photo_path varchar(500),
    failed_login_attempts int NOT NULL DEFAULT 0,
    locked_until timestamptz,
    last_login_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    version bigint NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX uq_users_email_lower ON users (lower(email));
CREATE INDEX idx_users_role_status ON users (role, status);

CREATE TABLE patients (
    user_id uuid PRIMARY KEY REFERENCES users(id) ON DELETE RESTRICT,
    date_of_birth date,
    gender varchar(30) CHECK (gender IS NULL OR gender IN ('MALE', 'FEMALE', 'OTHER', 'PREFER_NOT_TO_SAY')),
    blood_type varchar(15) CHECK (blood_type IS NULL OR blood_type IN ('A_POS', 'A_NEG', 'B_POS', 'B_NEG', 'AB_POS', 'AB_NEG', 'O_POS', 'O_NEG', 'UNKNOWN')),
    height_cm numeric(5,2) CHECK (height_cm IS NULL OR (height_cm > 0 AND height_cm <= 300)),
    weight_kg numeric(5,2) CHECK (weight_kg IS NULL OR (weight_kg > 0 AND weight_kg <= 500)),
    address varchar(500),
    emergency_contact_name varchar(150),
    emergency_contact_phone varchar(40),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    version bigint NOT NULL DEFAULT 0
);

CREATE TABLE patient_allergies (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    patient_id uuid NOT NULL REFERENCES patients(user_id) ON DELETE RESTRICT,
    substance varchar(150) NOT NULL,
    reaction varchar(255),
    severity varchar(20) NOT NULL CHECK (severity IN ('MILD', 'MODERATE', 'SEVERE')),
    notes text,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    version bigint NOT NULL DEFAULT 0
);

CREATE INDEX idx_patient_allergies_patient ON patient_allergies (patient_id);

CREATE TABLE specialties (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    name_en varchar(120) NOT NULL UNIQUE,
    name_ar varchar(120) NOT NULL UNIQUE,
    description_en text,
    description_ar text,
    active boolean NOT NULL DEFAULT true,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    version bigint NOT NULL DEFAULT 0
);

CREATE TABLE doctors (
    user_id uuid PRIMARY KEY REFERENCES users(id) ON DELETE RESTRICT,
    specialty_id uuid NOT NULL REFERENCES specialties(id) ON DELETE RESTRICT,
    license_number varchar(100) NOT NULL UNIQUE,
    bio text,
    years_of_experience int NOT NULL DEFAULT 0 CHECK (years_of_experience >= 0),
    consultation_fee numeric(10,2) NOT NULL DEFAULT 0 CHECK (consultation_fee >= 0),
    clinic_name varchar(200),
    clinic_address varchar(500),
    approval_status varchar(20) NOT NULL DEFAULT 'PENDING' CHECK (approval_status IN ('PENDING', 'APPROVED', 'REJECTED')),
    rejection_reason varchar(500),
    approved_at timestamptz,
    approved_by uuid REFERENCES users(id) ON DELETE RESTRICT,
    time_zone varchar(64) NOT NULL DEFAULT 'Africa/Cairo',
    slot_duration_minutes int NOT NULL DEFAULT 30 CHECK (slot_duration_minutes BETWEEN 10 AND 120),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    version bigint NOT NULL DEFAULT 0
);

CREATE INDEX idx_doctors_specialty ON doctors (specialty_id);
CREATE INDEX idx_doctors_approval_status ON doctors (approval_status);

CREATE TABLE doctor_schedules (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    doctor_id uuid NOT NULL REFERENCES doctors(user_id) ON DELETE CASCADE,
    day_of_week int NOT NULL CHECK (day_of_week BETWEEN 1 AND 7),
    start_time time NOT NULL,
    end_time time NOT NULL CHECK (end_time > start_time),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (doctor_id, day_of_week, start_time)
);

CREATE TABLE doctor_time_off (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    doctor_id uuid NOT NULL REFERENCES doctors(user_id) ON DELETE CASCADE,
    start_at timestamptz NOT NULL,
    end_at timestamptz NOT NULL CHECK (end_at > start_at),
    reason varchar(300),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_doctor_time_off_doctor_range ON doctor_time_off (doctor_id, start_at, end_at);

CREATE TABLE appointments (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    patient_id uuid NOT NULL REFERENCES patients(user_id) ON DELETE RESTRICT,
    doctor_id uuid NOT NULL REFERENCES doctors(user_id) ON DELETE RESTRICT,
    start_at timestamptz NOT NULL,
    end_at timestamptz NOT NULL CHECK (end_at > start_at),
    status varchar(20) NOT NULL CHECK (status IN ('PENDING', 'CONFIRMED', 'REJECTED', 'CANCELLED', 'COMPLETED', 'NO_SHOW')),
    reason varchar(200) NOT NULL,
    symptoms text,
    symptoms_started_on date,
    notes text,
    rejection_reason varchar(500),
    cancellation_reason varchar(500),
    cancelled_by varchar(20) CHECK (cancelled_by IS NULL OR cancelled_by IN ('PATIENT', 'DOCTOR')),
    reminder_sent_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    version bigint NOT NULL DEFAULT 0,
    CONSTRAINT appointments_no_doctor_overlap EXCLUDE USING gist (
        doctor_id WITH =,
        tstzrange(start_at, end_at, '[)') WITH &&
    ) WHERE (status IN ('PENDING', 'CONFIRMED')),
    CONSTRAINT appointments_no_patient_overlap EXCLUDE USING gist (
        patient_id WITH =,
        tstzrange(start_at, end_at, '[)') WITH &&
    ) WHERE (status IN ('PENDING', 'CONFIRMED'))
);

CREATE INDEX idx_appointments_doctor_start ON appointments (doctor_id, start_at);
CREATE INDEX idx_appointments_patient_start ON appointments (patient_id, start_at);
CREATE INDEX idx_appointments_status ON appointments (status);

CREATE TABLE appointment_status_history (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    appointment_id uuid NOT NULL REFERENCES appointments(id) ON DELETE CASCADE,
    from_status varchar(20),
    to_status varchar(20) NOT NULL,
    changed_by uuid REFERENCES users(id) ON DELETE RESTRICT,
    reason varchar(500),
    old_start_at timestamptz,
    new_start_at timestamptz,
    changed_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_appointment_history_appt ON appointment_status_history (appointment_id, changed_at);

CREATE TABLE medical_conditions (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    patient_id uuid NOT NULL REFERENCES patients(user_id) ON DELETE RESTRICT,
    name varchar(150) NOT NULL,
    description text,
    diagnosed_on date,
    status varchar(20) NOT NULL CHECK (status IN ('ACTIVE', 'CHRONIC', 'MANAGED', 'RESOLVED')),
    notes text,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    version bigint NOT NULL DEFAULT 0
);

CREATE INDEX idx_medical_conditions_patient ON medical_conditions (patient_id);

CREATE TABLE patient_medications (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    patient_id uuid NOT NULL REFERENCES patients(user_id) ON DELETE RESTRICT,
    name varchar(150) NOT NULL,
    dosage varchar(100) NOT NULL,
    frequency varchar(100) NOT NULL,
    route varchar(20) NOT NULL CHECK (route IN ('ORAL', 'TOPICAL', 'INHALED', 'INJECTION', 'SUBLINGUAL', 'RECTAL', 'OPHTHALMIC', 'OTHER')),
    start_date date,
    end_date date CHECK (end_date IS NULL OR start_date IS NULL OR end_date >= start_date),
    notes text,
    active boolean NOT NULL DEFAULT true,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    version bigint NOT NULL DEFAULT 0
);

CREATE INDEX idx_patient_medications_patient_active ON patient_medications (patient_id, active);

CREATE TABLE visit_notes (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    appointment_id uuid NOT NULL UNIQUE REFERENCES appointments(id) ON DELETE RESTRICT,
    doctor_id uuid NOT NULL REFERENCES doctors(user_id) ON DELETE RESTRICT,
    patient_id uuid NOT NULL REFERENCES patients(user_id) ON DELETE RESTRICT,
    chief_complaint text NOT NULL,
    examination text,
    assessment text NOT NULL,
    plan text NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    version bigint NOT NULL DEFAULT 0
);

CREATE TABLE prescriptions (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    appointment_id uuid NOT NULL REFERENCES appointments(id) ON DELETE RESTRICT,
    doctor_id uuid NOT NULL REFERENCES doctors(user_id) ON DELETE RESTRICT,
    patient_id uuid NOT NULL REFERENCES patients(user_id) ON DELETE RESTRICT,
    notes text,
    status varchar(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'CANCELLED')),
    issued_at timestamptz NOT NULL DEFAULT now(),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    version bigint NOT NULL DEFAULT 0
);

CREATE INDEX idx_prescriptions_appointment ON prescriptions (appointment_id);
CREATE INDEX idx_prescriptions_patient_issued ON prescriptions (patient_id, issued_at DESC);

CREATE TABLE prescription_items (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    prescription_id uuid NOT NULL REFERENCES prescriptions(id) ON DELETE CASCADE,
    medication_name varchar(150) NOT NULL,
    dosage varchar(100) NOT NULL,
    frequency varchar(100) NOT NULL,
    route varchar(20) NOT NULL CHECK (route IN ('ORAL', 'TOPICAL', 'INHALED', 'INJECTION', 'SUBLINGUAL', 'RECTAL', 'OPHTHALMIC', 'OTHER')),
    duration_days int CHECK (duration_days IS NULL OR duration_days > 0),
    instructions text,
    position int NOT NULL DEFAULT 0
);

CREATE INDEX idx_prescription_items_prescription ON prescription_items (prescription_id, position);

CREATE TABLE reviews (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    appointment_id uuid NOT NULL UNIQUE REFERENCES appointments(id) ON DELETE RESTRICT,
    doctor_id uuid NOT NULL REFERENCES doctors(user_id) ON DELETE RESTRICT,
    patient_id uuid NOT NULL REFERENCES patients(user_id) ON DELETE RESTRICT,
    rating int NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment varchar(1000),
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    version bigint NOT NULL DEFAULT 0
);

CREATE INDEX idx_reviews_doctor ON reviews (doctor_id);

CREATE TABLE notifications (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id uuid NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    type varchar(50) NOT NULL,
    appointment_id uuid REFERENCES appointments(id) ON DELETE SET NULL,
    params text NOT NULL DEFAULT '{}',
    read_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_notifications_user_created ON notifications (user_id, created_at DESC);

CREATE TABLE audit_logs (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_id uuid REFERENCES users(id) ON DELETE RESTRICT,
    actor_role varchar(20),
    action varchar(60) NOT NULL,
    entity_type varchar(60),
    entity_id uuid,
    details text,
    ip_address varchar(64),
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_logs_created ON audit_logs (created_at DESC);
CREATE INDEX idx_audit_logs_actor ON audit_logs (actor_id);

CREATE TABLE refresh_tokens (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id uuid NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    token_hash char(64) NOT NULL UNIQUE,
    family_id uuid NOT NULL,
    expires_at timestamptz NOT NULL,
    revoked_at timestamptz,
    replaced_by uuid,
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_refresh_tokens_user ON refresh_tokens (user_id);
CREATE INDEX idx_refresh_tokens_family ON refresh_tokens (family_id);

-- === V2__auth_recovery_and_clinical_enhancements.sql ===
-- Fix Hibernate 7 schema validation mismatch (char(64)/bpchar -> varchar(64))
ALTER TABLE refresh_tokens ALTER COLUMN token_hash TYPE varchar(64);

-- Allow ADMIN in appointments.cancelled_by constraint
ALTER TABLE appointments DROP CONSTRAINT IF EXISTS appointments_cancelled_by_check;
ALTER TABLE appointments ADD CONSTRAINT appointments_cancelled_by_check
    CHECK (cancelled_by IS NULL OR cancelled_by IN ('PATIENT', 'DOCTOR', 'ADMIN'));

-- Structured clinical diagnosis, vitals, and follow-up date on visit_notes
ALTER TABLE visit_notes ADD COLUMN diagnosis varchar(300);
ALTER TABLE visit_notes ADD COLUMN vitals_bp varchar(30);
ALTER TABLE visit_notes ADD COLUMN vitals_heart_rate int
    CHECK (vitals_heart_rate IS NULL OR (vitals_heart_rate BETWEEN 20 AND 300));
ALTER TABLE visit_notes ADD COLUMN vitals_temperature_c numeric(4,1)
    CHECK (vitals_temperature_c IS NULL OR (vitals_temperature_c BETWEEN 30.0 AND 45.0));
ALTER TABLE visit_notes ADD COLUMN follow_up_date date;

-- Password recovery tokens (SHA-256 hashed, single-use, expiring)
CREATE TABLE password_reset_tokens (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id uuid NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash varchar(64) NOT NULL UNIQUE,
    expires_at timestamptz NOT NULL,
    used_at timestamptz,
    requested_ip varchar(64),
    created_at timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX idx_password_reset_tokens_user ON password_reset_tokens (user_id, created_at DESC);
