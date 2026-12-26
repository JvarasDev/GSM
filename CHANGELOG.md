# Changelog

All notable changes to **GSM** are documented in this file following [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and [Semantic Versioning](https://semver.org/).

## [1.0.0] - 2026-12-26

### Added
- **4-Role RBAC with OOP Polymorphism (`PoliticaRol`):** `CLIENTE`, `ADMINISTRADOR`, `TECNICO`, and read-only `SUPERVISOR` audit role.
- **Offline-First Encrypted Persistence:** Room v5 + SQLCipher database with non-destructive migrations (`1 → 5`) and demo seed data.
- **Real-Time Sync & Messaging:** Bidirectional Cloud Firestore sync (`GsmSyncCoordinator`), field-level AES-256-GCM encryption (`GsmCryptoManager`), and Appwrite Storage deferred evidence uploads.
- **Backend Microservices & Triggers (`functions/index.js`):**
  - `apiSolicitudes`: HTTP REST JSON endpoint (`GET`/`POST`) with optional Bearer token auth (`REQUIRE_API_AUTH`).
  - `crearOrdenFlow` & `verificarPagoFlow`: server-side HMAC-SHA256 proxy for Flow Chile.
  - `alertaSlaPreventiva`: scheduled Cloud Function sending FCM Push alerts at 75% SLA window.
  - `notificarAsignacionTicket` & `notificarNuevoMensajeChat`: event-driven FCM Push triggers.
- **Hardened Firestore Rules (`firestore.rules`):** Role-scoped access, immutable audit history, internal-note isolation, and schema/size validation.
- **Apple HIG UI System:** Unified `ui/theme/` color scheme, San Francisco-inspired tabular type scale, 3-level corner radius tokens, 2×2 login/user grids, Apple Messages-style chat, Dynamic Island-style `GsmToastHost`, unified `GsmDialog`/`GsmMenu`, and frosted `PantallaExitoCompleta`.
- **Apple Wallet Service Pass & iOS Code Scanner:** Rounded QR generation with GSM badge and shareable PNG card (`QrCodeUtil`), real semicircular cutout notches (`TicketPassShape`), auto-brightness boost, tap-to-copy code, cutout-masked CameraX scanner, and gallery QR reading via ML Kit.
- **Automated Testing & CI/CD:** 37 JUnit 4 unit tests (repositories, crypto, RBAC polymorphism, ViewModels) + 2 Compose UI tests + GitHub Actions CI workflow + Dependabot + ProGuard/R8 baseline rules.

### Security
- Removed release APK binaries and signing keystores from public git history.
- Added strict `.gitignore`, `SECURITY.md`, copyright `LICENSE`, and `.example` configuration templates.
