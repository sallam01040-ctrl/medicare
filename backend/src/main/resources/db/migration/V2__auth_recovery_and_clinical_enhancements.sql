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
