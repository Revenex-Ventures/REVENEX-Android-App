# Revenex School ERP

**Final GitHub release (2 January 2027, commit `64bfaa3`):** Signed production **`app-release.apk`** (`v1.1.5`, `versionCode=7`, `20,821,926` B, SHA-256 `8C002864E465E12864732C42B5E04A50D0568C3214AF3B968D497E44B9F906B0`) and **`app-release.aab`** (`20,201,000` B, SHA-256 `AE26E7FC9005BE569226E03A0985FD876DAA416027D50C648A3CC5D00DAF3CAC`) verified against hosted Supabase (`nhaxnuaxyqkgnlkwpqkw`) with `WEB_RECOVERY_URL = https://erp-admin-panel-tawny.vercel.app/auth/account`, `FlowType.IMPLICIT` on `recoveryClient`, `NetworkCallback` reconnect, `check_secrets.py` **PASS**, `check_docs.py` **PASS**, and `check_apk_boundary.py` **PASS**. Hosted Supabase recovery template: `{{ .SiteURL }}/auth/account#token_hash={{ .TokenHash }}&amp;type=recovery`. Full report in `erp-admin-panel/docs/REVENEX_FINAL_GITHUB_RELEASE_REPORT.md`.

**1 January 2027 release candidate:** Android release versionCode 7 (`1.1.5`) exceeds the sideloaded v1.1.4 versionCode 6. Release signing uses the existing owner-controlled `upload` keystore outside this repository through `KEYSTORE_PATH`, `STORE_PASSWORD` and `KEY_PASSWORD`. The installed v1.1.4 has a different debug certificate, so this release candidate cannot replace it in place; preserve the installed app and data. The hosted release build requires only the public HTTPS Supabase URL and publishable key in ignored `supabase.local.properties`. A local acceptance Review build remains a separate package and needs ADB reverse. Verify the signing certificate, hosted connectivity and distribution channel before client installation.

The exact loopback endpoint allowlist is compiled only into Debug/Review BuildConfig. Release BuildConfig has an empty local endpoint and `LOCAL_ACCEPTANCE=false`; `scripts/check_apk_boundary.py` checks release artifacts for local endpoints and server-only configuration.

**31 December 2026 local acceptance:** The current ERP repository reports (`erp-admin-panel/docs/REVENEX_CLIENT_DELIVERY_MASTER_REPORT.md`, `erp-admin-panel/docs/REVENEX_ANDROID_ERP_SYNC_REPORT.md`, and `erp-admin-panel/docs/REVENEX_FINAL_PUSH_DECISION.md`) supersede older status summaries below. The installed acceptance APK physically passed the four role dashboards and selected school workflows. Complete provider, publication, report PDF and production acceptance remains open. No push or deployment is authorized.

## Current isolated acceptance status

The active local demonstration identity is the fresh synthetic Principal `principal.fresh@revenex.test` in `revenex-acceptance-local`. Keep its password in the ignored local acceptance account configuration; do not paste credentials into project documentation. The side-by-side acceptance package targets the loopback Supabase stack through ADB reverse and shares that database with the ERP. The current verification matrix and blockers are maintained in the ERP repository (`erp-admin-panel/docs/REVENEX_FINAL_OVERNIGHT_RELEASE_REPORT.md`). Firebase push and QR attendance are excluded from the current scope; production MFA and hosted configurations remain separate.

**Physical device acceptance (30 December 2026):** Tested live on `f34bbd1222` (`22111317I`) using side-by-side `com.revenex.erp.acceptance` against `http://127.0.0.1:54321` via `adb reverse`. Verified Student Auth, Dashboard (`100% ATTENDANCE`), Fees (`₹5,000` / `₹4,999` / `₹1`), live `Check payment status` receipt (`pay_UHxPCbaZ1wmHvC`), Inbox, Profile, cold-restart session behavior, Teacher Auth, My classes, and live **Attendance write → PostgreSQL verified** (`4369a901-a31e-4b1c-a552-799cb65ec5f0`), with **0 crashes / 0 ANRs**. Fixed a real physical-device defect in `StudentFinance.kt` where `REFUNDED` transactions were filtered out of `Payment history` (needs rebuild + retest). `assistant-entrypoint.test.mjs` passed under Deno 2.9.10 (1/1). Existing `com.revenex.erp` v1.1.4 data untouched.

**29 December 2026 recovery verification.** The offline Review variant supports opt-in device instrumentation for the four mobile demo roles and published PDF export. PDF renderers now finish and close the document even when drawing fails. The local-acceptance Review variant supports USB access to isolated Supabase from a separate Android package. See the [device test commands](docs/DEVICE_TESTING.md#offline-review-instrumentation).

**Hydrogen device & build return (14 Dec 2026):** [HYDROGEN_RETURN_TO_CODEX_2026-12-14.md](docs/HYDROGEN_RETURN_TO_CODEX_2026-12-14.md). Current-source Debug (226 tests, build, `lintDebug`) and Review (build, `lintReview`, `verifyNoFirebaseDependencies`) passed exit 0; `HostedShowcaseAcceptanceTest` passed exit 0; physical Debug device (`f34bbd1222`) passed 10/10 account-lifecycle and live `push_devices` registration/logout checks.

**DeepSeek continuation:** [Evidence and execution handover](https://github.com/Revenex-Ventures/erp-admin-panel/blob/98c2d48/docs/MANAGEMENT_HANDOVER_2026-12-14.md). Final isolated Android lintDebug and lintReview both passed with exit code 0; final-c log, receipt and HTML/XML reports are preserved.

**Next agent:** [Ordered remaining work, acceptance gates and resumption instructions](https://github.com/Revenex-Ventures/erp-admin-panel/blob/98c2d48/docs/MANAGEMENT_HANDOVER_2026-12-14.md#agent-continuation-instructions-and-ordered-remaining-work).

**14 December execution result:** [Consolidated Admin + Android handover](https://github.com/Revenex-Ventures/erp-admin-panel/blob/98c2d48/docs/MANAGEMENT_HANDOVER_2026-12-14.md). Eight shared Edge Functions are ACTIVE. Actual Android Parent reads and recovered Principal MFA passed against hosted Supabase in Debug and cloud Review. Each variant passed 220 JVM tests across 59 suites with zero failures/errors/skips. Review tests are opt-in and isolated per suite. The normal offline Review delivery remains separate. Document/payment CORS and inspection conflict handling are deployed. Current source manifest: 57 migrations/22 Edge files. Physical cloud device and external provider acceptance remain pending. Older dated checkpoints are historical.

The [showcase directive](https://github.com/Revenex-Ventures/erp-admin-panel/blob/98c2d48/docs/MANAGEMENT_HANDOVER_2026-12-14.md) uses the existing shared Supabase database and preserves current records/card contracts. Backup setup and a second staging project are excluded. Selected authenticated hosted workflows are now verified; see the handover for exact remaining scope.

**Agent handover:** [One-file change history and verification for Android and Admin](https://github.com/Revenex-Ventures/erp-admin-panel/blob/98c2d48/docs/MANAGEMENT_HANDOVER_2026-12-14.md).

The 13 December reconciliation fixes the Gradle configuration-cache failure in `verifyNoFirebaseDependencies`. Debug and offline Review assembled with the cache enabled, 219 JVM tests passed and both APKs passed the private-configuration scan. The offline Review retained its separate package and no network permission. See [device testing evidence](docs/DEVICE_TESTING.md).

Cloud Principal sign-in now includes authenticator enrollment and verification. On first sign-in, scan the QR code or enter the setup key in an authenticator app. On later sign-ins, select a verified authenticator and enter its six-digit code. School data opens after Supabase verifies the same account at AAL2. In **Settings → Authenticators**, a signed-in Principal can verify a second TOTP authenticator and retire the old one. The separate password-recovery client keeps its PKCE session out of the school account context. A Principal who loses every authenticator needs the optional, proposed two-person recovery procedure documented by the Admin team. See the [Android MFA setup and verification record](docs/ANDROID_PRINCIPAL_MFA.md).

Native Android school ERP built with Kotlin and Jetpack Compose. It supports school leadership, school administrators, teachers, students and guardians through role-aware portals.

The active cloud backend is Supabase: Auth, PostgreSQL with RLS, private Storage, database inboxes and Realtime. Local Demo is a separate offline experience with synthetic personas. Razorpay is TEST-only and server-verified. Optional Firebase client messaging uses the existing Firebase project; private server credentials remain in Edge Function secrets. Hosted push delivery is not yet verified.

## Project layout

```text
app/
  src/main/java/com/example/
    data/                 # Models, data sources and repository
    ui/                   # Theme, components, navigation and role screens
  src/main/res/           # Bundled brand/photo assets, icons and Android resources
  src/test/               # JVM, Compose interaction and native render tests
  src/review/             # Optional side-by-side review build resources
supabase/
  migrations/             # Ordered schema, RLS and RPC migrations
  functions/              # Server-only payment, AI and document inspection handlers
  tests/                  # Isolated PostgreSQL and handler tests
scripts/                  # Public configuration, security and verification utilities
docs/                     # Current setup, architecture, workflows and limitations
.github/                  # CI/CD and dependency update configuration
gradle/                   # Wrapper and version catalog
AGENTS.md                 # Repository working rules
```

Build output, APKs, logs, caches, local configuration and historical cleanup backups are ignored by Git. The application ID is `com.revenex.erp` (review `com.revenex.erp.review`) from 10 December 2026; keep it stable when updating installed demo devices. Devices with the earlier `com.example` app get the new ID as a separate app (see the change record).

## Build and run

Use JDK 21 and the Android SDK/build tools declared in the Gradle project (compile SDK 36.1, minimum Android API 24). Open the project root in Android Studio or use the wrapper.

1. Copy [supabase.local.properties.example](supabase.local.properties.example) to ignored `supabase.local.properties`.
2. For cloud sign-in, set only `SUPABASE_URL` and `SUPABASE_PUBLISHABLE_KEY`. Without cloud configuration, use Try demo.
3. Build and install:

```powershell
.\gradlew.bat assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

Install as an update to preserve app data. Stop on a signature/package conflict; do not uninstall or reset school data to work around it.

## Documentation

- [Documentation index](docs/README.md)
- [Development and project conventions](docs/DEVELOPMENT.md)
- [Architecture and security boundaries](docs/ARCHITECTURE.md)
- [Supabase setup](supabase/README.md)
- [Razorpay TEST setup](supabase/RAZORPAY_SETUP.md)
- [Testing commands](docs/TESTING.md) and [device acceptance checklist](docs/DEVICE_TESTING.md)
- [Screens and connected workflows](docs/SCREENS_AND_WORKFLOWS.md)
- [Known limitations](docs/KNOWN_LIMITATIONS.md) and [verification evidence](docs/VERIFICATION.md)
- [Visual system and asset attribution](docs/DESIGN_SYSTEM.md)

## Backend change record — 31 October 2026

This is an Android **prototype with synthetic demo data**. UI/frontend is preserved. Local Demo works offline without cloud credentials; school cloud sign-in still uses Supabase Auth. No password is hardcoded, published, or added to this README. Forgotten cloud credentials are handled privately by the authorized operator; a new self-service password-reset flow is outside this change.

Every backend/configuration change, including small changes, must update this record and the relevant directory README with its behavior, validation and remaining limits. Git history provides the exact line-level diff. [Repository rules](AGENTS.md) retain this requirement for future work.

| Source change | Behavior and protection |
|---|---|
| `f03a648`: migration 20 | Future assignments default to DRAFT; new/changed or newly published attachment references require a real stored object, with a transaction lock; unchanged historical published references are preserved. |
| `f03a648`: migration 21 | Operator-defined school/session reporting periods and server attendance aggregates align dashboard/report attendance. Explicit term ranges are inclusive; legacy terms retain clearly identified session-to-date scope. No invented term dates/backfill. |
| `f03a648`: migration 22 | Leadership-only atomic result batches validate eligible roster × required subjects, submitted valid marks, configured exam maxima and expected versions. Zero differs from missing. Submitted edits return to DRAFT; published marks cannot be silently overwritten or automatically unpublished. |
| `ec906b6`: complete reads | Unique-ID keyset pagination and exact counts reject missing/duplicate/truncated/drifting pages and the 100,000-row safety limit. Partial totals are not returned as complete; separate pages are not a database-wide point-in-time snapshot. |
| `ec906b6`: scope/readiness | Shared attendance scope is used by data consumers; result batches carry observed versions; integration configuration is distinguished from verification; historical sample assignments remain explicitly PUBLISHED. |
| `26da5a1`, `900f193`: hosted verification | Hidden local password prompts, role selection, per-run progress reports and sanitized Auth diagnostics; previously recorded Teacher/Student reads passed on capability 19, and Principal console success was supplied by the user. |
| `8624605`: migration 23 and payments | Service-only actor/school/session fixed-minute quotas: create 5, verify 15, status 30, document inspect 5; tenant/operation ceiling 200. Payment work fails closed before provider access if the limiter is unavailable. Denials are deduplicated scoped events without request contents or credentials. Signed webhook settlement retains its own verification/replay controls. |
| `18c0c93`: migration 24 and inspection | New/changed assignment, material, marks and submission references require inspection matching the Storage object UUID/update timestamp. Service-only confirmation records SHA-256. Replacement invalidates approval; old unchanged published references survive. |
| `18c0c93`: private upload handshake | Authenticated inspection downloads with the caller's bearer token; validates ownership/path/size; bounds streams/ZIP expansion and rejects malformed, encrypted or traversing DOCX entries. Uploader returns a stable reference only after explicit confirmation; failure uses existing RLS-limited staging cleanup. |
| `18c0c93`: honest file safety | PDF/JPEG signature checks, PNG chunk integrity and bounded DOCX structure checks are **format inspection only**, not antivirus, content disarm or proof a file is safe to open. |
| `18c0c93`: operations/CI | Read-only counts for abuse, pending orders, missing receipts, stale inspection and staging age; new regression suites and Deno checks; coordinated migration/function/client rollout documented. Deployment additionally requires explicit schema confirmation variable `24`. |
| Current CI follow-up | Checks now run on `main` and `codex/**` pushes, all PRs, and manual dispatch. Previously this branch had no run because only `main` pushes matched and it had no PR. Deployment remains main-only and requires both quality jobs and operator configuration. No checks are skipped to obtain green status. |
| Coordinated release preparation | From `f7b881d1`: immutable source/hash manifest, SELECT-only migration-stage inventory and hidden local operator inspection; exact 20–24 reconciliation/rollout and disposable acceptance plan. Added 2 MiB upstream JSON ceilings, total fetch/body aborts and quota/database failure regressions required by release acceptance. No hosted migration/deployment or installed-device acceptance has occurred. [Prepared release](docs/DEMO_COORDINATED_RELEASE.md). |
| Current security review | Shared 15-second total stream deadlines, non-blocking cancellation and 16,384-chunk ceilings protect payment/webhook, AI and inspection reads; AI quota requires boolean true; health probes now include inspection. Eleven stream regressions and malformed-quota regression added; full local run passed 142 schema/RLS, 22 payment, 68 backend, 17 AI and 3 Python checks plus the Deno smoke test. Source fix `a4a8ef10` passed [backend and Android CI](https://github.com/Revenex-Ventures/REVENEX-Android-App/actions/runs/41114149537); deployment was skipped. Fresh hosted AI/inspection probes return 404: unavailable, not verified integrations. [Findings and limits](docs/BACKEND_SECURITY_REVIEW.md). |
| Current runner follow-up | All three jobs use explicit `ubuntu-24.04` rather than a moving OS alias during GitHub's Ubuntu 26.04 migration. Source checks, timeouts and main-only deployment protections remain enforced. This improves reproducibility; it does not prove the cause of a stalled hosted runner. |
| Current documentation follow-up | All four READMEs, security/limitations/testing/deployment guidance and dated verification are synchronized; future updates must record small changes and distinguish source/local/CI/hosted evidence. |
| Password recovery and shared-ERP readiness (10 Dec 2026) | Android only, no schema/function/hosted change: forgot-password, email-sent, reset-link, new-password and updated screens; PKCE; proposed `revenex://auth/reset-password` link (not yet in the Supabase redirect allow-list); links refused during an active school session. Local compile and 5 JVM link/policy tests passed; no device test, no CI run. School Code + ID login and Google Sign-In are not implemented and wait for Admin decisions. [Readiness and compatibility report](docs/ANDROID_SHARED_ERP_READINESS.md). |

Detailed implementation and safe rollout: [backend remediation](docs/BACKEND_REMEDIATION.md), [backend hardening](docs/BACKEND_HARDENING.md), [Supabase README](supabase/README.md). Undefined absence, exemption and published-result correction rules remain school-policy blockers; no academic behavior is invented.

## Verification and CI/CD

- **Source/push:** backend commits through `18c0c93` were confirmed on the remote working branch on 31 October 2026. Documentation/CI commit `c99df93` was also pushed; both backend and Android jobs passed in run `41109276114`; deployment was correctly skipped. Fresh local checks and current branch CI are distinguished in [dated evidence](docs/VERIFICATION.md).
- **Locally verified baseline:** 142 PostgreSQL policy/schema checks, 22 payment tests, 57 backend regressions, 16 AI tests, 15 focused Kotlin tests and 3 Python tests passed for the hardening patch. This is not a full Android build or hosted acceptance. Current reruns and exact commit/run links belong in the evidence record.
- **Hosted evidence:** the existing demo checkpoint reports migrations 1–19; Principal/Teacher/Student authenticated reads passed as recorded. Migrations **20–24 are prepared, not applied hosted**. New payment protection and uploads require their matching migrations/functions before compatible clients are demonstrated.
- **CI status:** see [Actions](https://github.com/Revenex-Ventures/REVENEX-Android-App/actions) and [CI definition](.github/workflows/ci.yml). Check the exact branch and commit, both backend and Android jobs, and report deployment as skipped when gated. Older green runs do not verify newer backend commits.
- **Protection:** checks remain mandatory in the workflow. Repository-owner branch/ruleset enforcement and deployment-environment approvals must be confirmed separately; writing a workflow does not configure those settings.

## Security requirements and remaining backend work

No system can be promised unhackable. The prototype must still reject unauthorized cloud access. [Security boundaries and prioritized operator work](docs/SECURITY.md) cover tenant/role isolation, draft privacy, private files, secrets, payments, AI and incident handling.

Before a broader demonstration: confirm deployed definitions and Auth/Storage/Realtime isolation with disposable synthetic records; configure privileged-account MFA and restricted operator access; review Supabase security/performance advisors, Auth abuse settings and database network/SSL controls; enable an approved monitoring destination; rehearse backup/Storage restoration in a separate disposable environment; and test real multi-connection concurrency and bounded load. These are tracked requirements, not claims of deployment or tests already completed. See the [official Supabase checklist](https://supabase.com/docs/guides/deployment/going-into-prod).

## Readiness

This is a demo acceptance-test candidate, not a production certification. Hosted SQL permission/workflow checks have passed, but a captured device Razorpay TEST payment, real webhook delivery and full two-account Android transport acceptance remain unverified. Hosted AI is unavailable until an operator configures/deploys it. See the limitations before demonstrating cloud behavior.

Secrets belong only in server secret stores or CI environments. Never commit private credentials or place model, payment, service-role or database secrets in Android.
# Shared backend update — 13 December 2026

The Admin repository owns the new shared authorization contracts. The `razorpay-payments` **server** now validates the original caller's role/assurance through `authorize_payment_actor` and reserves through `reserve_razorpay_order_authorized`; deploy only with Admin migration 30 and its prerequisites. Accountant fee/payment reads stay available, but mutation-capable payment endpoints reject accountants; Admin/Principal require AAL2. Client payment request shapes, application IDs, UI and offline behavior are unchanged by this backend session. See [backend integration](docs/BACKEND_EXECUTION_2026-12-13.md) for compatibility, actual test results and hosted limits.
# Admin refund continuation

The shared backend supports Admin receipt refunds and read-only reconciliation. Processed refunds update the fee balance Android already reads. The refund operations remain in the Admin portal, and connected Android balance refresh awaits staging and device verification. Admin migrations 34–35 follow the existing shared chain.

### Offline Review on a physical handset

From the repository root, run `gradlew.bat :app:assembleReview -PrevenexOfflineReview=true`. The Review variant uses the existing `com.revenex.erp.review` application ID, clears both Supabase configuration values, removes Android internet access and disables Firebase Messaging auto-init. Verify the merged permission list and signature before installing. Use this variant for synthetic Local Demo UI tests. An authorized staging sign-in requires a separate network-enabled Review build with isolated staging configuration. See [device evidence](docs/DEVICE_TESTING.md).

Cloud synchronization scopes insert/update hints and periodically reconciles rows and deletions through authenticated queries. The cloud Parent dashboard can read the selected child's assigned route through Admin migration 39. See [shared backend contracts](supabase/README.md).

Admin report reads now paginate completely with explicit tenant/session filters and fail on incomplete/oversized datasets. Nine hosted read-only checks matched independent SQL; 64 Admin unit tests passed. See the management handover continuation for limitations and current candidate evidence.

Reports browser CSV/read-back and isolation acceptance now passed five checks. Operator onboarding has a default-read-only CLI (scripts/provision-school.mjs in Admin), with confirmed identity checks and explicit idempotent apply/read-back; public self-registration remains pending. See current handover receipts.

**Active ownership transfer:** DeepSeek in Antigravity continues remaining implementation. Update both READMEs and execution evidence after each batch; maintain Admin docs/DEEPSEEK_RETURN_TO_CODEX.md for Codex resumption. [Current ownership and execution instructions](https://github.com/Revenex-Ventures/erp-admin-panel/blob/98c2d48/docs/MANAGEMENT_HANDOVER_2026-12-14.md).

Hosted fleet registry and consistency migrations 42/43 are applied. Full backend regression 33/33, hosted fleet API 6 checks and actual Admin fleet browser 4 checks passed. USB cloud Principal login/MFA reached the dashboard and exposed a legacy teacher-decoder issue; a model compatibility fix and two focused tests are in verification. See latest management handover for exact receipts and remaining gates.

Proposed opt-in scholarship applications, independent review and fee-concession awards are implemented and hosted-verified (six API checks, four browser checks). Backend regression is 34/34 and the manifest is 60 migrations/22 Edge files. Android device testing exposed minimal teacher/exam payload compatibility gaps; fixes and targeted regression are in progress. See the latest management handover for exact receipts, limitations and current-source acceptance status.

Latest checkpoint: fleet and proposed manual scholarship workflows are hosted-applied and tested; backend 34/34, targeted Android compatibility 3/3, physical Principal 4 checks passed. Current full Android/Review/lint acceptance and remaining modules are pending. Historical test receipts were lost through Playwright default output cleanup; see Admin docs/EVIDENCE_RECOVERY_2026-12-14.md and the newest management checkpoint. Future browser output is isolated.


## Backend integration acceptance — 14 December 2026

See [Android integration acceptance](docs/INTEGRATION_ACCEPTANCE_2026-12-14.md). Razorpay mocked handler/security tests passed 36/36; no TEST provider transaction was performed. Synthetic Principal push registration existed before logout; logout intentionally deleted the device row, and the later read-back found zero active rows. Actual FCM delivery/scheduler acceptance remains pending.


## Hydrogen verification status — 14 December 2026

PushRegistrar sanitized diagnostics are implemented but unverified: first Gradle test exited 1 due to locked shared output; follow-up log has no final result. Do not repeat until process/output ownership is checked. Latest cross-repository handover: Admin DEEPSEEK_RESUME_NOW.md.

### School ID sign-in — 15 December 2026
Debug Kotlin compilation passed. The sign-in screen offers email or school code and Student/Teacher login ID. ID sign-in uses the existing login-id function and then the same role checks. Live ID sign-in, session import and device acceptance remain pending deployment of the matching backend and assignment of an ID.

### Authenticator role scope — 17 December 2026
Current Android cloud sign-in prompts for TOTP only for Principal. Student, Teacher and Parent do not enroll an authenticator through the mobile sign-in path. The Admin web client now limits its local TOTP gate to Admin, Principal and Accountant; backend privileged-action AAL2 enforcement is unchanged. This documentation update does not establish new physical-device acceptance.

The owner-authorized showcase profile conversion from Accountant to Admin on 17 December affects the shared backend identity. Android continues to refuse the Admin role because it has no Admin mobile portal. See the Admin execution log for the audited database change and pending web MFA acceptance.

### Android UI and shared ERP integration

The integration checkout combines the prelogin design with the existing Supabase client and role workflows. Teacher sign-in derives the default class from verified teacher allocations. Student exam details retain the school-configured passing marks. Use the ignored public client configuration for a connected Debug build and run the role journey tests before device acceptance.

Debug builds and lint passed locally. The full Android run used a separate Robolectric JVM per test class and completed 227 tests with 0 failures, 0 errors and 1 skipped hosted fixture test. Local database contracts passed for school ID resolution, attendance, role reports, Realtime and payment authorization.

Read-only hosted catalog inspection found the 15 Android RPCs and RLS on the 12 checked tables. Synthetic Teacher and Parent sign-in, same-school reads and cross-school isolation passed through hosted Auth and PostgREST. The Student fixture no longer matched its expected school scope. Physical device workflows and hosted payment execution require separate acceptance.

The Android build can run without Firebase client configuration. Place the ignored client file at `app/google-services.json` when testing device push. Supabase sign-in uses its separate public configuration.
