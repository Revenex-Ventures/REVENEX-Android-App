# Revenex APK — device acceptance testing

## Offline Review instrumentation

Build and run against a connected device using the separate `com.revenex.erp.review` package and an offline manifest.

```powershell
.\gradlew.bat -PrevenexOfflineReview=true -PrevenexReviewDeviceTests=true connectedReviewAndroidTest
```

The suite opens the four supported mobile demo dashboards and renders a published synthetic report through the export path. It opens the saved file with Android's PDF renderer, checks that drafts and cross-school exports are rejected, then removes the test PDF. Use school sign-in on a separate authorized test backend for authentication, synchronization and provider acceptance.

## Local Supabase on a physical device

With a local Supabase API bound to port 54321, load its publishable key into the shell as `REVENEX_LOCAL_SUPABASE_PUBLISHABLE_KEY`. Run `adb reverse tcp:54321 tcp:54321`, then build `assembleReview -PrevenexLocalAcceptance=true`. Install the resulting Review APK as `com.revenex.erp.acceptance`. This opt-in variant permits HTTP only at the device's loopback address and connects to the local stack through USB. Release and normal Debug/Review builds still require HTTPS for school sign-in.

The production reconciliation pass rebuilt Debug and offline Review on the approved `codex/project-review-2026-10-29` branch. A Gradle configuration-cache serialization failure in the dependency verification task was fixed. 219 Debug JVM tests passed across 58 suites. Both APK scans passed for server-only markers. Offline Review uses `com.revenex.erp.review` and excludes `INTERNET` permission and the existing hosted project reference. See this file's earlier Redmi checkpoint for physical-device evidence.

Use the APK produced by the current successful build or GitHub Actions artifact. This is the latest tested branding/backend candidate, not a production release. Source: 1f05004fbc27b2657abdf56349406ad6d953a96b. The APK is byte-identical to the verified brand-clarity delivery. Local packaged APK details are under ignored build delivery folders. CI artifacts identify their source SHA.

## Install without losing data

Transfer the APK to your phone and open it to update the existing app. With USB debugging enabled, use:

    adb install -r "app/build/outputs/apk/debug/app-debug.apk"

If Android reports a package/signature conflict, stop and keep the existing app/data. Do not uninstall, clear storage or reset Supabase. Use a compatible signed build or a separate test device instead.

**Application ID change (10 December 2026).** Builds from this date install as `com.revenex.erp` (review: `com.revenex.erp.review`). A device that still has the old `com.example` app gets the new app as a **second, separate app**: `adb install -r` does not upgrade the old one, and no local data (appearance preference, local demo state) carries over. School sign-in sessions are memory-only, so no saved credential is lost. Leave the old app installed unless the device owner chooses to remove it. Relaunch command: `adb shell am start -n com.revenex.erp/com.example.MainActivity`.

## Two distinct ways to test

- Try demo: offline synthetic Principal, Teacher, Student and Guardian navigation. It does not prove shared cloud persistence or Razorpay settlement.
- School sign-in: use your existing synthetic Supabase accounts. Backend records determine role and permitted data. Use this mode for cross-account workflows. Do not send passwords, OTPs, keys or payment credentials in reports.

## Checklist

- [ ] Cold launch: official logo is clear; account entry opens; resume does not replay the intro unnecessarily.
- [ ] Check Principal, Teacher, Student and Guardian navigation, back actions, search, profile and settings.
- [ ] Light/Dark/System: change selection, close/reopen app, check dialogs, keyboard and system navigation margins. Check enlarged text and orientation.
- [ ] Teacher publishes an assignment to an authorized class; the correct Student sees it and another class cannot.
- [ ] Student submits a note/file; Teacher opens that same submission and records feedback; retry does not duplicate it.
- [ ] Teacher saves today's whole-class attendance; Student history and Principal summaries agree after refresh. A stale competing save must fail without partial changes.
- [ ] Teacher saves draft marks: Student cannot see them. Teacher submits for review; authorized Principal publishes; only the appropriate Student/Guardian can view results.
- [ ] Teacher requests leave; Principal decides with a reason; Teacher sees the decision. Retry should retain one request.
- [ ] Principal publishes a targeted notice; only intended recipients receive it. Open its inbox destination; reading it must not mark another recipient's copy read.
- [ ] Disconnect/reconnect network; refresh after a missed update. Log out and switch accounts: no prior account's records should remain.
- [ ] Student timetable shows the connected rail and India-time clock. Past/current/future indicators follow time; they do not automatically submit attendance.
- [ ] Open eligible invoices, history and existing receipts. Principal views must not grant Student/Guardian checkout authority.

## Razorpay TEST acceptance — user interaction required

School sign-in as the synthetic Student/Guardian → Fees → Pending → select an outstanding invoice → Pay. Confirm TEST mode before continuing. Complete Razorpay's official mock Success flow yourself. Return in the same account and select Check payment status.

- [ ] Server-verified receipt appears; balance changes once; the invoice leaves Pending when fully settled; Principal inbox reflects settlement.
- [ ] Repeated status checks do not create a second receipt or debit.
- [ ] Cancellation/failure keeps the fee unpaid and shows an accurate status.
- [ ] If verification remains pending or fails, retain the reference and report only the sanitized status/error. Do not create another payment to bypass an unresolved attempt.

Do not use live payments or real card/UPI details for this demo acceptance test. A captured Razorpay TEST transaction, provider webhook delivery and receipt on a physical device have not yet been verified in this run.

## Known limits

Current build: 13 focused UI checks passed, lint 0 errors / 81 warnings, no Firebase dependencies. The inherited backend checkpoint had 185 passing Android tests, 140 isolated database checks and 36 handler tests; these are not a new full-suite run for the branding-only update. Hosted rollback-only workflow checks passed; they do not prove Android Auth/Storage/Realtime transport.

Historical attendance correction approval is unavailable; historical direct register edits are denied. Hosted AI last returned 404. Identity provisioning, protected profile corrections and library circulation remain operator-managed/unavailable. No device push/email/SMS integration is claimed. Admin web is deferred. Emulator System UI ANRs occurred before recovery; successful runtime captures and current native renders are in the brand-clarity gallery. Physical-device acceptance remains pending.

## Reporting a failure

Record build/source, portal, screen, action, expected/actual result, time, network state and sanitized error text. Use synthetic records. Redact private account/payment details from screenshots. Do not reset/reseed the database or rerun deployed migrations to work around an error.

- [ ] Administrator entry/demo cards are absent. An admin-only identity shows unsupported-on-Android and can return to sign-in without changing roles.

## Physical Redmi evidence — 13 December 2026

Device `f34bbd1222`, Xiaomi Redmi Note 12 5G, property `22111317I`, Android 14/API 34. ADB reported `device`. The first installation was rejected by Android with `INSTALL_FAILED_USER_RESTRICTED`. Retrying after the owner enabled and approved USB installation succeeded. The installed package was verified as `com.revenex.erp.review`. Version `1.0-review`, code 1. Debug certificate SHA-256 `c60667001521c1d9791297b3f02ddd155e05c3aac07c95ac7e6ff1e5ad77e1bf`. The original walkthrough APK SHA-256 was `177654894137214C904917BDA88ACC194E1E83B225160BC0E4EA79AD2CFD69FB` and the installed base APK matched. It passed the private-configuration scanner, excluded the existing hosted project and had no INTERNET permission.

Cold launch through ADB succeeded in 4,858 ms. Principal Local Demo showed attendance including empty classes, sample receipts and inbox. Mark all read worked and Sign out returned to the welcome screen. Teacher timetable showed an empty Sunday and a Monday class after switching tabs. Student assignments showed due and submitted sample items. Parent selection switched between two synthetic children and the selected child remained consistent through landscape rotation and restoration. After a process restart the app reopened the sign-in screen. The recovery email form displayed the system keyboard, and an invalid token-free recovery callback opened the expected error screen. No package-specific crash appeared in the sampled Android crash buffer. Nonfatal error-priority system/renderer messages were present, so the log is not described as error-free.

Authentication, MFA codes and lost-device recovery, delivery services, actual payments/refunds, connected Realtime, network recovery and authenticated session renewal were not covered by this offline build. Accountant use is tested in the Admin web browser. Teacher assignment authoring and historical attendance mutation still require separate acceptance scenarios.

Captures and the tested APK are under the local evidence directory `D:/CodexData/visualizations/2026/12/13/01a26eee-9c0e-72f1-9a9e-5147476d5015/revenex-redmi-review`. Use the portal and screenshot labels in the agent handover to locate evidence. Device orientation was restored after checking landscape.

Reproduce the offline variant with `gradlew.bat :app:assembleReview -PrevenexOfflineReview=true`. Verify with `aapt dump badging`, `aapt dump permissions`, `apksigner verify --print-certs`, `Get-FileHash` and `python scripts/check_apk_boundary.py`. Confirm Review package identity and matching signer before an update. Connect the authorized handset, install through USB with user approval, and launch `com.revenex.erp.review/com.example.MainActivity` through ADB.

### Final Review update retest

After integrating the cloud Parent transport summary, rebuilt the current Debug and offline Review variants. The updated Review APK installed over the matching verified Review package and cold-launched in 3,693 ms. The installed APK and local artifact both hashed to `7BF3553B7206F91676B77FFA254AD552D6605C495EE643FDF1A734EF48A330B2`. Rechecked Local Demo Parent sign-in and child switching on the updated build. The physical evidence directory contains `app-review-verified.apk` and screenshots `17-current-review-welcome.png` and `18-current-review-parent.png`. The earlier full Local Demo walkthrough APK is preserved separately. Final JVM result was 219 tests in 58 suites, with zero failures, errors or skips. Both boundaries passed and the offline package was verified to exclude network permission and the production/demo project reference.
