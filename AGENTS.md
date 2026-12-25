# REVENEX Android App — Rules

## UI/Design Focus

Design and UI work touches ONLY the files below. Do not read, search, or analyze other
files (`data/`, `repository/`, services, MainActivity, etc.) unless a task explicitly requires it.

### Theme tokens
- `app/src/main/java/com/example/ui/theme/Color.kt`
- `app/src/main/java/com/example/ui/theme/Tokens.kt`
- `app/src/main/java/com/example/ui/theme/Type.kt`
- `app/src/main/java/com/example/ui/theme/Theme.kt`

### Reusable components
- `app/src/main/java/com/example/ui/components/DesignSystem.kt` (hero card `AnimatedAttendanceHero`, `AttendanceBead`, `CountUpNumber`, buttons, etc.)
- `app/src/main/java/com/example/ui/components/CommonComponents.kt`
- `app/src/main/java/com/example/ui/components/Dialogs.kt`
- `app/src/main/java/com/example/ui/components/CommandPalette.kt`
- `app/src/main/java/com/example/ui/components/ScheduleTimeline.kt`
- `app/src/main/java/com/example/ui/components/ResponsiveScaffold.kt`

### Screens (UI layout)
- `app/src/main/java/com/example/ui/screens/**` (auth, dashboard, profile, academics, attendance, fees, teachers, students, operations, reports, search, ai, communication)

Everything under `app/src/main/java/com/example/ui/` is UI. Everything else is logic to skip.

## Commands
- Build: `.\gradlew.bat assembleDebug`
- Install: `adb install -r app\build\outputs\apk\debug\app-debug.apk`
- Relaunch: `adb shell am force-stop com.revenex.erp; adb shell am start -n com.revenex.erp/com.example.MainActivity`
- Application ID is `com.revenex.erp` (review: `com.revenex.erp.review`). The Kotlin namespace and activity class names stay `com.example`; do not rename source packages.

## Conventions
- Reuse existing tokens (`ScholaTerracotta`, `Radius.hero`, `Spacing.*`) from the theme files; do not hardcode new values inline.
- Preserve the public API of shared components like `AnimatedAttendanceHero` unless the caller updates.
- Design fanout (screens that host a shared component): keep each dashboard's hero call in sync.

## Documentation and verification
- For every backend/configuration change, update the root README change record and the relevant `supabase/README.md`, `scripts/README.md` or `docs/README.md` entry in the same change. Include small behavior changes, commands, prerequisites, compatibility and remaining limits.
- Distinguish implemented source, local test evidence, exact-commit GitHub CI and authenticated hosted verification. A push is not a passing CI run; a CI pass is not a hosted deployment.
- Preserve historical evidence with dates; never present old test counts or deployment checkpoints as a fresh run. Record new failures and their fixes without weakening checks.
- Keep passwords, tokens, private keys and personal/school data out of READMEs and logs. Local Demo is synthetic/offline; cloud authorization remains protected even for a prototype.


## Shared ERP integration (mandatory)
The Android app and the Admin Dashboard (`D:\VS Code\erp-admin-panel`) are separate repositories and clients of ONE Supabase backend. Separate repositories must never result in separate sources of truth.

For every backend or integration task:
1. Follow the canonical database schema, authentication design, RLS policies and Edge Function contracts approved by the Admin integration lead.
2. Do not independently introduce duplicate tables, RPCs, business rules or conflicting migrations. Migration ownership: `erp-admin-panel/docs/MIGRATION_OWNERSHIP.md`.
3. Coordinate shared backend changes before implementation.
4. Preserve existing Android architecture and offline Local Demo functionality.
5. Verify that Android operations produce records the Admin Dashboard can correctly read and manage.
6. Verify that Admin changes are correctly reflected in Android wherever the workflow is shared.
7. Do not modify UI files during backend-only tasks unless the task requires a UI integration change.
8. Do not modify backend or repository logic during UI-only tasks.
9. Report the exact files changed, tests executed, results and remaining limitations.

Shared contract status and open decisions: `docs/ANDROID_SHARED_ERP_READINESS.md`.
