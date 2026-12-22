# Hydrogen → Codex Return Report — 14 December 2026

## Codex reconciliation — 15 December 2026

The owner already authorized a designated synthetic Gmail mailbox for invitation and recovery tests. The mailbox is available. Web recovery still failed on its latest live link attempt and remains for DeepSeek/Codex to diagnose. Fresh Razorpay TEST configuration and real FCM dispatch remain separate acceptance gates. The Android build, lint, hosted adapter and physical Debug results below retain their recorded status.

> **Owner:** Gemini Hydrogen / Antigravity (`D:\VS Code\Revenex Android`, branch `codex/project-review-2026-10-29`)  
> **Scope:** Android source, current-source builds/tests/lint, physical-device acceptance, and Android-side shared-backend compatibility.  
> **Strict Boundaries Preserved:** Zero Git commits/pushes/resets, zero Vercel/Supabase deployments, zero production schema/config changes, zero live payments/refunds/emails/pushes, and zero tokens/passwords/secrets logged.

---

## 1. Code & Test Changes in `Revenex Android`

| File | Change |
| :--- | :--- |
| [PushRegistrar.kt](file:///d:/VS%20Code/Revenex%20Android/app/src/main/java/com/example/data/push/PushRegistrar.kt) | Replaced silent `runCatching { ... }.getOrDefault(false)` swallowing with sanitized `PushRegistrationStage` + `PushRegistrationStatus` (`StateFlow<PushRegistrationStatus>`) and `sanitizePushFailure(...)`. Captures only safe error categories/codes (`TIMEOUT`, `NETWORK`, `UNAUTHORIZED`, `INVALID_ARGUMENT`, `RPC_MISSING`, `FIREBASE_UNAVAILABLE`, `FIREBASE_FAILED`, `RPC_FAILED`); never stores raw exception messages, FCM tokens, JWTs, or personal data. |
| [PushRegistrarTest.kt](file:///d:/VS%20Code/Revenex%20Android/app/src/test/java/com/example/PushRegistrarTest.kt) | Added 3 unit tests verifying token/email redaction and SQL/Firebase/network error category mapping. |

---

## 2. Current-Source Build, Unit Test, Lint & APK Verification

All outputs and logs are preserved in the isolated ignored directory `D:\VS Code\Revenex Android\.local\hydrogen-20261214-2345\`.

| Check / Command | Exit Code | Result & Evidence |
| :--- | :--- | :--- |
| `.\gradlew.bat testDebugUnitTest --tests com.example.PushRegistrarTest --tests com.example.LegacyTeacherPayloadTest --offline` | **0** | Passed (`focused-tests.log`). |
| `.\gradlew.bat testDebugUnitTest assembleDebug lintDebug --offline` | **0** | Passed (`debug-full.log`): **61 suites, 226 tests, 0 failures, 0 errors, 1 skipped** (`HostedShowcaseAcceptanceTest` opt-in). `lintDebug` report preserved at `lint-results-debug.html`. |
| `.\gradlew.bat assembleReview lintReview verifyNoFirebaseDependencies --offline` | **0** | Passed (`review-full.log`). `lintReview` report preserved at `lint-results-review.html`. `verifyNoFirebaseDependencies` passed. |
| `.\gradlew.bat testDebugUnitTest --tests com.example.HostedShowcaseAcceptanceTest --offline` (with `REVENEX_HOSTED_FIXTURE`) | **0** | Passed against **live hosted Supabase** (`hosted-adapter-test.log`): Parent sign-in, linked student read-back, `child_transport` RPC, `reconcileSchoolData`, logout, Principal password + TOTP MFA gate, authenticator list, enrollment cancellation. |
| Debug APK (`com.revenex.erp`) | **—** | Built `app-debug.apk` (31,972,563 bytes), SHA-256 `61E06CA1C95A4EFAE9524F24D1C34CA9B7D644CCCAA7920F768637E0E34DFCA3`. Secret scan: `secretHits: []`. |
| Review APK (`com.revenex.erp.review`) | **—** | Built `app-review.apk` (29,134,768 bytes), SHA-256 `A4B3A7C00A0B477A98014EE6A70404A6323D3C114F01437C8324A2E0B9118CC1`. Secret scan: `secretHits: []`. |

*(Note: `scripts/check_secrets.py` / `check_apk_boundary.py` could not run via `py` because Python 3.14 is not installed on this machine; an equivalent Node binary scan confirmed `secretHits: []` on both APKs.)*

---

## 3. Physical-Device Acceptance (`adb` device `f34bbd1222`)

### Debug Variant (`com.revenex.erp`) — **10 / 10 PASS**
Receipt: `D:\VS Code\Revenex Android\.local\hydrogen-20261214-2345\physical-lifecycle-receipt.json`

1. `adb install -r app-debug.apk` → `Success` (exit 0).
2. Principal password sign-in reaches TOTP MFA gate.
3. Principal TOTP MFA verification opens Principal dashboard (`Students: 3`, `Attendance: 100%`, `Fee dues: 3`, `Upcoming: Synthetic showcase event`).
4. **Live `push_devices` read-back while Principal signed in:** `{ total: 1, active: 1, debug_active: 1 }` — confirms Firebase token acquisition + authenticated `register_push_device` RPC succeed on the physical device.
5. Principal Staff directory opens cleanly (`!Required value`, `!Failed to load`).
6. Principal logout calls `unregister_push_device` and clears `push_devices`: `{ total: 0, active: 0, debug_active: 0 }`.
7. Parent (`Student / Guardian`) sign-in loads linked student dashboard (`Synthetic Asha Example`, `Class 10-A · Roll 1`, `Attendance`, `School fees`, `Notices`).
8. Parent logout returns to welcome screen.
9. Teacher sign-in loads Teacher dashboard.
10. Teacher logout returns to welcome screen.
11. Accountant sign-in is refused by `MobileRoleAccess` (`Sign-in succeeded, but this account has no supported Android role...`) and never opens a dashboard.

### Review Variant (`com.revenex.erp.review`) — **PARTIAL**
Receipt: `D:\VS Code\Revenex Android\.local\hydrogen-20261214-2345\physical-review-receipt.json`
- `adb install -r app-review.apk` → `Success` (exit 0).
- App launched to the Android 13+ `POST_NOTIFICATIONS` permission prompt (`Allow Revenex ERP Review to send you notifications?`); UI-automation tap on system permission dialogs is blocked by Android tap-jacking protection without manual user tap.

---

## 4. Integration & Workflow Status Matrix

| Workflow | Status | Evidence / Blocker |
| :--- | :--- | :--- |
| Current-source Android Debug tests, build & lint | **Locally verified** | 61 suites / 226 tests (1 skipped opt-in), `assembleDebug`, `lintDebug` exit 0. |
| Current-source Android Review build, lint & Firebase guard | **Locally verified** | `assembleReview`, `lintReview`, `verifyNoFirebaseDependencies` exit 0. |
| Hosted Android adapter (`HostedShowcaseAcceptanceTest`) | **Integration verified** | Exit 0 against live hosted Supabase (`Parent` + `Principal` MFA + `child_transport`). |
| Physical Debug account lifecycle (`Principal` MFA, `Parent`, `Teacher`, `Accountant` refusal, Logout) | **Device verified** | 10/10 checks passed on `f34bbd1222`. |
| Android push registration (`register_push_device` / `unregister_push_device`) | **Device verified** | `push_devices` `debug_active: 1` while signed in; `active: 0` after logout. |
| Push delivery (`push-dispatch`) & scheduler (`cron.job`) | **BLOCKED** | Read-only hosted DB check shows `Extensions: ['pg_cron']`, `cron.job: []` (`pg_net` and `vault` not enabled; `supabase/schedules/push_dispatch.sql` not installed). Supabase Dashboard secrets (`PUSH_DISPATCH_ENABLED`, `PUSH_DISPATCH_TOKEN`, `FCM_SERVICE_ACCOUNT`) cannot be inspected without CLI/dashboard access. No synthetic push was dispatched. |
| Physical post-reset password login & newly invited Parent acceptance | **BLOCKED** | Pending DeepSeek/owner completion of web recovery callback & admission-to-parent invitation flow. |
| Physical `Review` interactive login | **PARTIAL** | Installed and launched; blocked on manual tap of Android system `POST_NOTIFICATIONS` dialog. |
| Razorpay TEST checkout / Email delivery / Rollover | **BLOCKED / UNTESTED** | Blocked on fresh TEST credentials, designated synthetic mailbox, and school rollover policy decisions. |

---

## 5. Exact Owner Actions Required

1. **Tap `Allow` on the `Revenex ERP Review` notification permission prompt** on the phone if you want full automated Review UI login verification.
2. **In Supabase Dashboard (for Push Delivery):** Confirm `PUSH_DISPATCH_ENABLED=true`, `PUSH_DISPATCH_TOKEN`, and `FCM_SERVICE_ACCOUNT` in Edge Function secrets, enable `pg_net` + `vault`, and install `supabase/schedules/push_dispatch.sql` (or authorize a single scoped `push-dispatch` invocation while Principal is signed in).
3. **Email & Razorpay:** Provide a designated synthetic test mailbox for live email/recovery/invitation acceptance, and configure fresh Razorpay TEST keys/webhook secrets in Supabase Edge secrets.

---

## 6. Contract Update for DeepSeek (`erp-admin-panel`)

- **No Android schema or RPC contract defects found.** `register_push_device`, `unregister_push_device`, `child_transport`, `profiles`, `students`, `teachers`, and `notices` all decoded cleanly on both `HostedShowcaseAcceptanceTest` and physical Debug (`com.revenex.erp`).
- **Confirmed hosted scheduler gap:** `pg_cron` is present, `cron.job` is `[]`, and `pg_net`/`vault` are not enabled on the hosted project (`nhaxnuaxyqkgnlkwpqkw`).
- **Android-side hardening added:** `PushRegistrar.kt` now exposes sanitized `StateFlow<PushRegistrationStatus>` without logging tokens or raw exception messages.
