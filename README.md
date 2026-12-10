# MediCare — Clinical Healthcare & Appointment Platform

MediCare is a production-ready, bilingual (**Arabic RTL / English LTR**) healthcare platform consisting of:

- **Backend API (`backend/`)**: Java 21 + Spring Boot 4.1.3 + PostgreSQL 16 + Flyway + Spring Security (JWT + Refresh Token Family Rotation) + OpenAPI/Swagger + Actuator.
- **Web Application & Admin Console (`web/`)**: React 19 + TypeScript + Vite + Tailwind CSS v4 with full Light/Dark/System themes, RTL/LTR localization, Patient Portal, Doctor Workspace, and Admin Dashboard.
- **Native Android Application (`android/`)**: Kotlin + Jetpack Compose + Material 3 + Retrofit/OkHttp + KeyStore AES-GCM token encryption + DataStore + dynamic EN/AR locale & Light/Dark/System theme switching.

## Quick Start (Local Development)

1. **Start PostgreSQL (and optional Mailpit SMTP inbox)**:
   ```bash
   docker compose up -d postgres
   # Optional local email testing UI on http://localhost:8025:
   docker compose --profile dev up -d postgres mailpit
   ```

2. **Run Backend API (`dev` profile seeds realistic bilingual sample data)**:
   ```bash
   cd backend
   export JAVA_HOME=$(/usr/libexec/java_home -v 21)
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
   ```
   - API: `http://localhost:8080`
   - Swagger UI: `http://localhost:8080/swagger-ui.html`
   - OpenAPI Spec: `http://localhost:8080/v3/api-docs`
   - Health Probe: `http://localhost:8080/actuator/health`

3. **Run Web App & Admin Console**:
   ```bash
   cd web
   npm install
   npm run dev
   ```
   - Web URL: `http://localhost:5173` (proxies `/api` and `/v3` to `http://localhost:8080`)

4. **Install Android APK (`dist/medicare-android.apk`)**:
   - Emulator connects by default to `http://10.0.2.2:8080/`.
   - On a physical device, tap the Settings gear on the Sign-In screen (or inside Settings) to point to `http://<LAN-IP>:8080/`.

## Production Deployment

1. Copy `.env.example` to `.env` and replace all credentials and secrets (`MEDICARE_JWT_SECRET`, `MEDICARE_DB_PASSWORD`, `MEDICARE_BOOTSTRAP_ADMIN_*`, `MEDICARE_CORS_ALLOWED_ORIGINS`).
2. Start the full stack (`postgres`, `mailpit`, `api`, `web` Nginx):
   ```bash
   docker compose --profile full up -d --build
   ```
3. See [Architecture & Deployment Guide](docs/ARCHITECTURE_AND_DEPLOYMENT.md), [SQL Schema Reference](docs/sql/schema_reference.sql), and [Test Summary Report](docs/test-reports/TEST_SUMMARY.md).
