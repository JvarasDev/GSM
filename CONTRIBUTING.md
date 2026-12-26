# Contributing to GSM

Thank you for your interest in **GSM**. This document outlines the engineering standards and workflow used in this repository.

## Development Setup

1. Clone the repository and open it in **Android Studio** (JDK 21 / Kotlin 2.2+).
2. Copy the configuration templates (never commit the real files):
   - `local.properties.example` → `local.properties`
   - `app/google-services.json.example` → `app/google-services.json`
   - `functions/.env.example` → `functions/.env` *(only if deploying Cloud Functions)*
3. Verify the build and unit test suite:
   ```bash
   ./gradlew assembleDebug testDebugUnitTest
   ```
4. Validate Cloud Functions syntax:
   ```bash
   node -c functions/index.js
   ```

## Architecture Guidelines

- **Strict MVVM:** UI composables remain stateless/presentational; business rules live in repositories and `PoliticaRol`.
- **Offline-First:** Local Room/SQLCipher is the single source of truth; remote sync happens asynchronously via `GsmSyncCoordinator`.
- **UI & Motion:** Reuse tokens from `ui/theme/` (`Color.kt`, `Type.kt`, `Shape.kt`) and unified components (`GsmFeedback.kt`). Animate compositor-only properties (`transform`, `opacity`).
- **Accessibility:** Maintain WCAG AA contrast, 48dp touch targets, and meaningful `contentDescription` labels.

## Commit Convention

We follow [Conventional Commits](https://www.conventionalcommits.org/):

- `feat(scope):` new feature
- `fix(scope):` bug fix
- `refactor(scope):` code restructuring without behavior change
- `test(scope):` adding or updating tests
- `docs(scope):` documentation updates
- `chore(scope):` tooling, CI, or dependency maintenance

## Pull Request Checklist

- Code compiles cleanly (`./gradlew assembleDebug`).
- All unit tests pass (`./gradlew testDebugUnitTest`).
- No secrets, API keys, `.jks`, `.apk`, or `google-services.json` files are staged.
- Documentation is updated if behavior or architecture changes.
