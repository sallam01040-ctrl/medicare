# MediCare — Architecture, Security & Deployment Guide

## 1. Platform Overview

MediCare implements end-to-end patient, physician, and clinical administration workflows across three synchronized layers:

1. **Backend (`backend/`)**: Modular Spring Boot 4.1.3 REST API (`/api/v1/**`) backed by PostgreSQL 16 and Flyway migrations (`V1__core_schema.sql`, `V2__auth_recovery_and_clinical_enhancements.sql`).
2. **Web & Admin Dashboard (`web/`)**: Single-page React 19 + TypeScript application served by Nginx in production (`dist/web/`).
3. **Android Native App (`android/`)**: Jetpack Compose Material 3 client (`dist/medicare-android.apk`) supporting full RTL/LTR switching, Light/Dark/System themes, and hardware-backed Android KeyStore encryption for stored tokens.

## 2. Database & Concurrency Guarantees

- **Schema Management**: Managed strictly via Flyway (`spring.jpa.hibernate.ddl-auto: validate` enforced in all profiles).
- **Double-Booking & Overlap Protection**:
  - Application-level serialization locks the target `Doctor` row (`LockModeType.PESSIMISTIC_WRITE`) before slot validation and insertion.
  - Database-level PostgreSQL `btree_gist` exclusion constraints (`appointments_no_doctor_overlap` and `appointments_no_patient_overlap` using `tstzrange(start_at, end_at, '[)')`) enforce zero overlapping `PENDING`/`CONFIRMED` appointments for **both** doctors and patients even across concurrent transactions targeting different doctors.
  - `GlobalExceptionHandler` translates PostgreSQL SQLState `23P01` directly into localized RFC 7807 `ProblemDetail` HTTP `409 Conflict` (`SLOT_UNAVAILABLE` or `PATIENT_TIME_CONFLICT`).

## 3. Security Controls

- **Password Storage & Policy**: BCrypt (`strength = 12`) with mandatory minimum 8 chars containing letters and digits.
- **JWT & Refresh Token Rotation**:
  - Short-lived HS256 JWT access tokens (`PT15M`), long-lived Base64URL refresh tokens (`P30D`) stored only as SHA-256 hashes in `refresh_tokens`.
  - Every `/auth/refresh` rotates the token and revokes the previous one; presenting an already-revoked token revokes the entire `family_id` (`REQUIRES_NEW`) and logs `REFRESH_TOKEN_REUSE_DETECTED`.
- **Brute-Force Protection**: 5 consecutive failed logins lock the account for 15 minutes (`HTTP 423 ACCOUNT_LOCKED`) and write `LOGIN_FAILED` / `ACCOUNT_LOCKED` audit entries.
- **Password Recovery**: `/auth/forgot-password` returns a uniform anti-enumeration response, rate-limits requests (`3` per `15m` per user), stores SHA-256 hashed 12-char single-use tokens (`PT30M` TTL), and dispatches localized EN/AR emails when `MEDICARE_MAIL_ENABLED=true`. `/auth/reset-password` clears lockouts and revokes all active refresh tokens.
- **Clinical Privacy & Audit Trail**:
  - Patients can inspect only their own records; doctors must be `APPROVED` and have an active/completed appointment relationship (`PENDING`, `CONFIRMED`, `COMPLETED`) to inspect a patient's clinical summary.
  - Doctor and Admin access to clinical summaries, visit notes, and prescriptions records `MEDICAL_RECORD_ACCESSED` in `audit_logs`.
- **Photo Upload Hardening**: `PhotoStorageService` validates magic file headers (JPEG/PNG/WebP), caps size at `2 MB`, uses UUID filenames, and normalizes paths to block directory traversal.
- **Zero Production Secrets & Zero Prod Seed Data**:
  - `application-prod.yml` disables seeding (`medicare.seed.enabled: false`), disables public Swagger unless explicitly enabled (`MEDICARE_SWAGGER_ENABLED`), enables structured ECS JSON console logging, and reads secrets exclusively from environment variables.

## 4. Environment Variables (`.env`)

| Variable | Description | Production Default / Requirement |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | Active Spring profile (`prod` or `dev`) | `prod` |
| `MEDICARE_DB_URL` | JDBC URL for PostgreSQL 16 | `jdbc:postgresql://postgres:5432/medicare` |
| `MEDICARE_DB_USERNAME` | PostgreSQL username | Required |
| `MEDICARE_DB_PASSWORD` | PostgreSQL password | Required (strong password) |
| `MEDICARE_JWT_SECRET` | Base64 HMAC-SHA256 key (`>= 32` decoded bytes) | Required (`openssl rand -base64 48`) |
| `MEDICARE_BOOTSTRAP_ADMIN_EMAIL` | Initial admin email (created only if 0 admins exist) | Optional |
| `MEDICARE_BOOTSTRAP_ADMIN_PASSWORD` | Initial admin password | Optional |
| `MEDICARE_CORS_ALLOWED_ORIGINS` | Comma-separated allowed browser origins | Required (exact domain origins) |
| `MEDICARE_MAIL_ENABLED` | Enable SMTP dispatch (`true` / `false`) | `true` with SMTP configured |
| `MEDICARE_MAIL_HOST` / `PORT` / `USERNAME` / `PASSWORD` | SMTP server credentials | Required if mail enabled |
| `MEDICARE_FRONTEND_RESET_URL` | Web reset-password link included in emails | `https://your-domain/reset-password` |
| `MEDICARE_STORAGE_PATH` | Persistent directory for uploaded user photos | `/var/lib/medicare/storage` |

## 5. Build & Packaging Deliverables

All production deliverables are built and stored under `dist/`:

- `dist/medicare-api.jar` — Executable Spring Boot JAR (`java -jar dist/medicare-api.jar`).
- `dist/web/` — Production static frontend bundle ready for Nginx / CDN deployment.
- `dist/medicare-android.apk` — Installable Android APK (`adb install -r dist/medicare-android.apk`).
