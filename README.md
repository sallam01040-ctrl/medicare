# MediCare — Clinical Healthcare & Appointment Platform

MediCare is a full-stack, bilingual (**Arabic RTL / English LTR**) digital healthcare platform covering patient care, doctor scheduling, clinical records, and administrative operations across **Backend API**, **Web Application & Admin Console**, and **Native Android**.

## Live Demo Links

- **Web Application & Admin Console (Vercel):** *(configured on deployment)*
- **Backend REST API (Render):** *(configured on deployment)*
- **OpenAPI / Swagger UI:** `/swagger-ui.html` on the Backend API URL
- **Android Release APK:** Published under [GitHub Releases](../../releases) (`MediCare-v1.0.0-demo.apk`)

> Demo account credentials are distributed privately for live evaluation and are never committed to source control.

---

## Architecture Overview

| Layer | Stack | Directory |
| :--- | :--- | :--- |
| **Backend API** | Java 21, Spring Boot 4.1.3, Spring Security (JWT + Refresh Token Family Rotation), JPA/Hibernate 7, Flyway, PostgreSQL 16, OpenAPI 3, Actuator | [`backend/`](backend/) |
| **Web & Admin Console** | React 19, TypeScript, Vite 6, Tailwind CSS v4, RTL/LTR i18n (`IBM Plex Sans Arabic` + `Inter`), Light/Dark/System themes | [`web/`](web/) |
| **Native Android App** | Kotlin, Jetpack Compose, Material 3, Retrofit + OkHttp + Kotlinx Serialization, DataStore + Android Keystore AES-GCM token encryption, dynamic AR/EN & Light/Dark/System themes | [`android/`](android/) |
| **Database** | PostgreSQL 16 (`btree_gist` exclusion constraints preventing overlapping doctor or patient bookings under concurrency) | [`backend/src/main/resources/db/migration/`](backend/src/main/resources/db/migration/) |

---

## Core Capabilities

- **Authentication & Security:** Patient & Doctor registration, JWT access tokens, rotating refresh tokens with reuse detection, password recovery, RBAC (`PATIENT`, `DOCTOR`, `ADMIN`), and audit logging.
- **Patient Portal:** Search approved doctors by specialty/date/fee/rating, inspect real-time bookable slots, book/reschedule/cancel appointments, manage chronic conditions, allergies, and active medications, view clinical visit notes and prescriptions, and submit verified visit reviews.
- **Doctor Workspace:** Weekly multi-shift schedules, time-off blocks, pending request confirmation/rejection, visit completion/no-show tracking, clinical visit notes with vitals & diagnoses, multi-item prescriptions, and patient clinical summary access.
- **Admin Console:** Operational KPIs & activity charts, doctor credential approval/rejection, user activation management, bilingual specialty management, platform-wide appointment oversight, and immutable security audit logs.

---

## Local Development Quick Start

### 1. Start PostgreSQL 16
```bash
docker compose up -d postgres
```

### 2. Run Backend API (`dev` profile seeds local sample data)
```bash
cd backend
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```
- API Base: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Health Probe: `http://localhost:8080/actuator/health`

### 3. Run Web Application & Admin Console
```bash
cd web
npm ci
npm run dev
```
- Web App: `http://localhost:5173`

### 4. Build & Test Native Android App
> **Important:** In Android Studio, open the **`android/`** subdirectory directly (do not open the repository root as an Android project).

```bash
cd android
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
./gradlew testDebugUnitTest assembleDebug
```

---

## Cloud Deployment (Free Tier Architecture)

- **PostgreSQL:** Neon Serverless PostgreSQL (`aws-eu-central-1`, SSL required).
- **Backend API:** Render Free Docker Web Service defined in [`render.yaml`](render.yaml) (`SPRING_PROFILES_ACTIVE=prod,demo`, tuned for 512 MB RAM). All secrets (`MEDICARE_DB_*`, `MEDICARE_JWT_SECRET`, `MEDICARE_DEMO_PASSWORD`) are injected exclusively via Render environment variables.
- **Web Frontend:** Vercel (`web/` root directory) using [`web/vercel.json`](web/vercel.json) rewrites to proxy `/api/*` and `/v3/*` cleanly over HTTPS.
- **Automated Verification:** GitHub Actions CI ([`.github/workflows/ci.yml`](.github/workflows/ci.yml)) runs Testcontainers PostgreSQL integration tests and Web unit/production build checks on every push, plus [`scripts/smoke-test.sh`](scripts/smoke-test.sh) for live end-to-end verification.

See [`docs/ARCHITECTURE_AND_DEPLOYMENT.md`](docs/ARCHITECTURE_AND_DEPLOYMENT.md) and [`docs/test-reports/TEST_SUMMARY.md`](docs/test-reports/TEST_SUMMARY.md) for detailed architecture and test reports.
