# Android shared-ERP readiness

**Execution acceptance:** [Current handover](https://github.com/Revenex-Ventures/erp-admin-panel/blob/98c2d48/docs/MANAGEMENT_HANDOVER_2026-12-14.md) records eight ACTIVE functions, real Parent and recovered Principal adapter acceptance in Debug/cloud Review, and 220 passing JVM tests per variant. Admin-owned migration 41 is applied and changes application stale conflicts to `PT409`; Android's 24 historical migrations stay frozen. Browser/native document service and shared payment authorization are deployed. Device/provider acceptance remains pending.

**14 December scope update.** The current showcase uses `revenex-erp-demo` as its canonical database. Preserve the approved UI, existing data and hosted-only student card contracts. Follow the [Admin showcase execution guide](https://github.com/Revenex-Ventures/erp-admin-panel/blob/98c2d48/docs/MANAGEMENT_HANDOVER_2026-12-14.md) for backend reconciliation. Earlier staging prerequisites are superseded. No Android runtime changes were made for this documentation checkpoint.

Prepared 10 December 2026 on branch `codex/project-review-2026-10-29`. Nothing was pushed, merged, deployed or applied to a hosted project. No Supabase data, migration or Edge Function was changed. No secret appears in this document.

**Evidence labels used below.** *Source* = read in this repository. *Local* = run on this machine. *Not verified* = needs a device or hosted project.

## 1. Summary

| Area | State |
|---|---|
| Email + password sign-in through Supabase Auth | Exists (source). Works with the email stored in `profiles.email`. |
| School Code + Student/Teacher ID + password | **Not implemented, by instruction.** Blocked on the shared ID-to-auth contract (section 4). |
| Google Sign-In | **Not implemented.** The `androidx.credentials` and `googleid` dependencies are declared in Gradle, but no source file calls them (grep of `app/src/main`). Blocked on Admin decisions D3, D4. |
| Forgot password, email sent, reset link, new password, updated | **Added in this change** (source + local compile + 5 JVM tests). Not tested on a device or against a hosted project. |
| Deep link `revenex://auth/reset-password` | Declared in the manifest and confirmed in the merged debug manifest (local). **Proposed, not approved**, and not registered in Supabase. |
| Role navigation (student, teacher, parent, principal) | Exists (source). Role comes from `profiles.role`, never from the portal chosen on screen. |
| Razorpay TEST, `razorpay-payments`, `revenex-ai`, `inspect-document` | Preserved untouched. Audited in section 3. |

## 2. Existing implementation

### Authentication (source)
- `SupabaseProvider.kt`: one `supabase-kt 3.2.3` client (Auth, Postgrest, Storage, Realtime, Functions). Only the project URL and a `sb_publishable_` key are accepted; Gradle fails on any other key in `supabase.local.properties`. Sessions are memory-only (`autoSaveToStorage=false`, `autoLoadFromStorage=false`), so every cold start requires sign-in.
- `SupabaseDataSource.authenticateSession`: `signInWith(Email)`, then reads `profiles` by `auth.uid()`, maps `profiles.role` to the `UserRole` enum, rejects `ADMIN` (`MobileRoleAccess`), loads the school snapshot through RLS, and opens Realtime. The portal card (Principal / Teacher / Student-Guardian) is only an entry hint and is never sent to the server.
- The old text "contact your administrator for password recovery" remains in the Account help dialogs. It is now partly out of date (see section 5).
- `ACCOUNTANT`, `CLASS_TEACHER`, `TRANSPORT_MANAGER`, `LIBRARIAN` exist in the SQL enum but have no Android dashboard; they sign out with an error.

### Backend contract (source)
- Migrations `202610200001` to `202610300024` (24 files). Tenant keys on every table: `school_id`, `session_id`. `profiles.id` references `auth.users`. `students.profile_id`, `teachers.profile_id` and `parent_student_links.parent_id` link people to accounts.
- RPCs the app calls: `save_roll_call`, `write_notice`, `request_leave`, `decide_leave`, `enroll_student`, `write_assignment`, `submit_assignment`, `review_submission`, `save_draft_mark`, `submit_mark_review`, `attach_mark_document`, `set_result_publication`, `publish_result_batch`, `reserve_assistant_request`, `set_assistant_language`, `erp_capabilities`. Payment and inspection RPCs are service-only.
- Realtime publication (migration 2) covers students, teachers, classes, sections, timetables, attendance, assignments, submissions, exams, marks, fee_records, notices, notifications, audit_logs, study_materials, leave_requests, events, transport_routes, library_books, inventory. Android re-reads through RLS after each event and every 30 seconds.
- Storage: private bucket `erp-documents` (made private in migration 5).
- Hosted checkpoint on record: migrations 1 to 19. Migrations 20 to 24 are prepared, not applied (README, `docs/DEMO_COORDINATED_RELEASE.md`).

### What the Admin repository already says (read-only, source)
`D:\VS Code\erp-admin-panel\docs\ANDROID_COMPATIBILITY.md` and `MIGRATION_OWNERSHIP.md` declare: Android owns `202610...` (0001 to 0024); the Admin panel owns `202611180009` onward and only adds objects. Admin's chain assumes Android migration 24 is applied. Its migration `202612010024` replaces `erp_private.owns_unlinked_file`; a later Android migration that recreates that function would undo the protection (see Compatibility report, finding C3).

## 3. Compatibility report for the Admin Dashboard

### Integrations (audit, no change made)

| Integration | Finding |
|---|---|
| `razorpay-payments` | Bearer token is validated against `/auth/v1/user`, then the order is reserved through service-only RPCs. The webhook route verifies the Razorpay signature. Key secret and webhook secret are server-side only (`RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET`). The Android client (`RazorpayPayments.kt`, `MainActivity`) only receives the public key id and order. Admin counter payments use separate receipt tables and do not edit paid amounts. No duplicate needed. |
| `revenex-ai` | Disabled unless `REVENEX_AI_ENABLED=true` and the OpenAI key and model are set. Reads use the caller's RLS identity. Hosted probe returned 404 on the last recorded check, so it is unavailable, not verified. |
| `inspect-document` | Format inspection only, not malware scanning. Admin follows the same sequence (metadata row, private upload, inspect, signed URL). |
| Google Identity | Dependencies only. No sign-in code, no web client ID in the repository. |
| `config.toml` | All three functions set `verify_jwt = false` and authenticate inside the handler. Confirm the hosted function settings match before relying on the gateway. |

### Findings

| ID | Finding | Action owner |
|---|---|---|
| C1 | `profiles` has no school code, login ID or username column. `schools` has `id` and `name` only. `students.payload` holds `admissionNumber` and `rollNumber` (`Models.kt`); the teacher payload fields were not traced. None is unique-constrained or indexed for login. | Admin decision D1 |
| C2 | Admin's planned `must_change_password` flag does not exist in either migration chain yet. Android has no handling for a forced password change after first sign-in. | Admin decision D6 |
| C3 | `owns_unlinked_file` overwrite risk (above). Proposed Android migration is not written; migrations are owned by coordination. | Joint |
| C4 | Date formats differ (`dob`, `admissionDate`): ISO in Admin admissions, `14 May 2011` in older rows. | Product decision |
| C5 | Android uses PKCE for Auth after this change. Admin web must request recovery links with its own redirect URL; each app needs its own allowed redirect (D2). | Joint |
| C6 | Both apps share one Auth password policy and email templates. Template changes affect Android links. | Admin decision D5 |

## 4. Authentication design

### 4.1 Recommended School Code + ID + Password mapping (recommendation only, not implemented)

> **Superseded 10 December 2026.** The email-plus-decoy design below was rejected after a security review: Supabase Auth skips bcrypt for unknown emails and returns `user_banned` before checking the password, so timing and error codes would reveal accounts. Use the server-side `school-login` design in [AUTH_GOOGLE_SCHOOL_ID_PLAN.md](AUTH_GOOGLE_SCHOOL_ID_PLAN.md), section 4. The text below is kept for history.

Supabase Auth authenticates an email/phone and password. A School Code + ID pair therefore has to resolve to one auth identity **on the server**. Recommended contract for approval:

1. Add a server-owned table, for example `public.login_identities(school_id, login_kind, login_id_normalized, user_id)`, with a unique index on `(school_id, login_kind, login_id_normalized)`, plus `schools.code` (unique, case-insensitive). Owned and migrated by one repository only (decision D1).
2. Resolve in an **Edge Function** (`resolve-login`) using the service role, not a public RPC. Input: school code, ID, nothing else. It returns **no** user data. Its response must be identical for unknown school, unknown ID and wrong password, with rate limits per IP and per (school, ID), reusing the existing `reserve_backend_request` quota pattern.
3. Preferred credential path: the function maps the pair to a **synthetic, non-deliverable auth email** that Admin creates when it provisions the account (for example `<id>@<code>.login.invalid`), and the app signs in with `signInWith(Email)` using that value. This keeps Supabase Auth as the only password store and needs no custom token minting. Real contact email lives in a separate field used for recovery.
4. Recovery for ID-based accounts needs a deliverable address. If the account has only a synthetic email, the reset email cannot be sent. Decision D5 must say whether recovery uses (a) a stored real email, (b) phone OTP, or (c) administrator-issued reset through the Admin Dashboard.
5. Parents sign in with their own account (not a child's ID). Admin links parent to student through `link_parent_student` (writes `parent_student_links`).

Android would then show School code, ID and Password fields and call `resolve-login` followed by the existing `signInWith(Email)`. Everything after sign-in (profile read, role routing, RLS) stays as it is. Do not start this until D1, D3 and D5 are answered.

### 4.2 Password recovery (implemented)

```
Sign-in form -> "Forgot password?" -> ForgotPasswordScreen (email)
  -> auth.resetPasswordForEmail(email, redirect = revenex://auth/reset-password)
  -> "Check your email" confirmation (same text whether or not the account exists)
Email link -> MainActivity (singleTop, VIEW intent) -> PasswordRecovery.onLink
  -> PasswordRecoveryLink.parse -> auth.exchangeCodeForSession(code)
  -> NewPassword screen (password + confirmation, min 8 characters)
  -> auth.updateUser { password } -> local sign-out -> "Password updated" -> sign-in
```

Files: `data/datasource/PasswordRecovery.kt`, `ui/screens/auth/PasswordRecoveryScreens.kt`, wiring in `AuthScreen.kt`, `MainActivity.kt`, `SupabaseProvider.kt` (PKCE), `AndroidManifest.xml`; test `PasswordRecoveryLinkTest.kt`.

Design rules in the code:
- Only a PKCE `code` is accepted. A link with `access_token`/`refresh_token`, an `error` parameter, a wrong host/path, or a malformed code is refused with a generic message that never echoes the link.
- The intent data is cleared after handling so a recreation cannot replay the one-time code.
- A recovery link is refused during active school sign-in or a school session. Its isolated Auth client cannot replace the school session.
- After the update, the recovery session is discarded (`signOut(LOCAL)` and `clearSession`). The user signs in normally; the recovery session never loads school data or opens Realtime.
- Passwords are never saved across recreation and never logged.
- The client check (8 characters, match) is a convenience. The Supabase Auth password policy decides.

### 4.3 Google Sign-In (not implemented)
Recommended: `androidx.credentials` + `googleid` to obtain a Google ID token with a nonce, then `signInWith(IDToken){provider=Google}`. Requirements before coding: Google Cloud Android and Web client IDs, SHA-1/SHA-256 of the debug and release keys, Google provider enabled in Supabase with the same Web client ID, and a rule that a Google identity only signs in to an **existing, pre-provisioned** profile (no self-signup, `profiles` row required, otherwise sign out). Account linking by email must be decided (D4), because linking by email can attach a Google account to the wrong school user if emails are reused.

### 4.4 Role navigation
Unchanged: role from `profiles.role`, mapped through `UserRole`, `ADMIN` blocked on mobile, student/parent/teacher/principal dashboards chosen from that role. Parent children come from `parent_student_links` through RLS.

## 5. Required Android changes

| Change | Status |
|---|---|
| Forgot-password and reset screens, link handling, PKCE | Done (this change) |
| Replace "contact administrator for password recovery" text in `AuthScreen`, `ProfileScreen`, `StudentCommunity` | **Not done.** Wording depends on D5 (recovery path for ID-only accounts). |
| School Code + ID + Password form and `resolve-login` call | Blocked: D1, D3 |
| Google Sign-In | Blocked: D4 and Google Cloud setup |
| Forced password change after first sign-in | Blocked: D6 |
| Verified App Links (`https://`) instead of the custom scheme | Optional, needs Admin-hosted `assetlinks.json` (D2) |
| Android migration for `owns_unlinked_file` | Blocked: joint decision C3 |

## 6. Deep-link requirements

| Item | Value |
|---|---|
| Proposed redirect URL | `revenex://auth/reset-password` |
| Manifest | `VIEW` + `DEFAULT` + `BROWSABLE`, scheme `revenex`, host `auth`, path `/reset-password`; `MainActivity` is `singleTop` |
| Supabase | The exact URL must be added to Authentication, URL Configuration, Redirect URLs. This is a shared-project setting and was **not** changed. |
| Admin web | Uses its own HTTPS redirect URL. Both must be in the allow-list; a wildcard such as `revenex://**` is not recommended. |
| Email template | The recovery template must use `{{ .ConfirmationURL }}` so the redirect and code are preserved. A template that sends `{{ .Token }}` or a hash-fragment link will be refused by the app. |
| Limits of a custom scheme | Another installed app can register the same scheme. PKCE limits the damage (the code is useless without the verifier stored on this device), but verified App Links are stronger. The link must be opened on the device that requested it. |
| Verification so far | Merged debug manifest contains the filter (local). Link parsing: 5 JVM tests passed (local). No device or emulator was available (`adb devices` listed none), so opening the link into the screen is **not verified**. Test command: `adb shell am start -a android.intent.action.VIEW -d "revenex://auth/reset-password?code=TESTCODE00" com.revenex.erp` (expect the "Reset link problem" screen with a fake code, because the exchange fails). |

## 7. How Android consumes shared records (all through RLS, no new tables)

| Workflow | Tables / RPCs | Android behavior | Admin dependency |
|---|---|---|---|
| Students, teachers | `students`, `teachers`, `sections`, `classes`; `enroll_student` | Read-only lists for staff; principal enrolls via RPC. | Admin `finalize_admission` calls the same RPC, so payloads match. Fee fields on new students (`feeStatus`, `feePendingAmount`) need a device check. |
| Attendance | `attendance`, `save_roll_call`, summaries from migration 21 | Teachers mark; students/parents read. | Same RPC. Term dates are operator-defined (migration 21). |
| Homework | `assignments` (default DRAFT since migration 20), `assignment_submissions`, `write_assignment`, `submit_assignment` | Students see only PUBLISHED. | Admin does not write homework. |
| Marks | `marks`, `exams`, `save_draft_mark`, `submit_mark_review`, `publish_result_batch` | Teachers draft; leadership publishes; students read published only. | Absence/exemption rules are unresolved school policy. |
| Fees and payments | `fee_records`, `razorpay_orders`, `fee_payment_receipts`, Razorpay function | Pay via TEST checkout; server settles. | Counter payments are Admin-side; Android must show them from the same `fee_records` fields. Confirm receipt display for counter payments. |
| Notices | `notices`, `write_notice` | Audience-filtered reads. | Same RPC. |
| Leave | `leave_requests`, `request_leave`, `decide_leave` | Student/parent request; staff decide. | Admin `review_leave` routes to `decide_leave`. |
| Parent/student accounts | `profiles`, `parent_student_links` | Read through `own_student()` helper. | Admin writes links via `link_parent_student`. |

Android must not create tables or alter these contracts. Any new column or RPC goes through the migration-ownership rule above.

## 8. Security considerations

- **Enumeration:** the forgot-password confirmation is identical for known and unknown emails. The future `resolve-login` must behave the same.
- **Throttling:** Supabase Auth email rate limits apply to the shared project; the Admin and Android apps share them. A custom SMTP sender is needed for any real school load (default Supabase mail is heavily limited).
- **Recovery tokens:** PKCE only; no token in URL; code cleared after use; generic errors.
- **Session replacement:** recovery refused during an active school session.
- **Memory-only sessions:** unchanged. The PKCE code verifier is held by the library's default store, which is not a credential on its own.
- **Backups:** `allowBackup="true"` remains. Review `backup_rules.xml` and `data_extraction_rules.xml` to confirm the verifier store is excluded. Not checked here.
- **Service role:** never in Android. `supabase.local.properties` allows only URL and publishable key (enforced by Gradle).
- **MFA and privileged accounts:** Principal enrollment, sign-in, factor management and the Admin-assisted recovery workflow have local source. Hosted activation and device acceptance remain operator tasks.
- **Google:** nonce required; no self-signup; no email-based auto-linking without D4.
- **Shared password policy:** set once in Supabase Auth. Admin and Android must show matching rules.

## 9. Integration test plan

Use a disposable synthetic school on staging, never production data.

| # | Test | Expected | Status |
|---|---|---|---|
| 1 | JVM link and policy tests | 5 pass | Passed locally |
| 2 | Debug build with the new screens | Compiles | Passed locally (`testDebugUnitTest`) |
| 3 | `adb` view intent with a fake code | Reset-link-problem screen, no crash | Not run (no device) |
| 4 | Request reset for an existing and an unknown email | Identical confirmation; email arrives only for the existing one | Not run |
| 5 | Open the real email link on the same device | New-password screen | Not run |
| 6 | Weak or mismatched password | Blocked locally; server rejection shown as a generic message | Not run |
| 7 | Successful update, then sign in with the new password and fail with the old | Success then failure | Not run |
| 8 | Reuse the same link | Refused | Not run |
| 9 | Open the link while signed in | Refused with sign-out message; session unchanged | Not run |
| 10 | Link opened from Admin-requested reset | Admin redirect opens the web app, not Android | Not run |
| 11 | Role routing for student, teacher, parent, principal with the same Auth | Correct dashboards; ADMIN refused | Previously recorded for Principal, Teacher, Student reads (capability 19); parent not recorded |
| 12 | Cross-app data: enroll in Admin, view as parent and teacher; mark attendance both ways; notice; leave decision; admission photo inspected | Matches `ANDROID_COMPATIBILITY.md` plan | Not run |
| 13 | Razorpay TEST payment on device and real webhook | Receipt appears in both apps | Not verified (existing limitation) |
| 14 | After D1 is decided: School Code + ID login, wrong-code and wrong-ID identical errors, rate limit | Per contract | Blocked |

## 10. Dependencies on Admin Dashboard decisions

| ID | Decision needed | Blocks |
|---|---|---|
| D1 | Where school code and login IDs live, uniqueness and normalization; who owns the migration | School Code + ID login |
| D2 | Approve `revenex://auth/reset-password` or choose HTTPS App Links; add both apps' URLs to the Supabase allow-list | Link verification on device |
| D3 | Resolution mechanism (Edge Function `resolve-login`, synthetic auth email) and its rate limits | ID login |
| D4 | Google provider: client IDs, link-by-email policy, pre-provisioned-only rule | Google Sign-In |
| D5 | Recovery path for accounts without a real email; custom SMTP; recovery email template | Reset for ID-only users; help text wording |
| D6 | `must_change_password` semantics and enforcement point (server, not client) | First-login password change |
| D7 | Who applies a replacement of `owns_unlinked_file` and in which migration | Storage safety across both repos |
| D8 | Single date format for `dob` / `admissionDate` | Display consistency |

## 11. Blockers

1. No emulator or device is attached, so deep-link delivery and the screens were not exercised on Android.
2. The redirect URL is not registered in the shared Supabase project and was not changed (restriction).
3. School Code + ID and Google Sign-In wait for D1 to D5.
4. Hosted migrations 20 to 24 and the Admin chain are not applied, so cross-app tests cannot run yet.
5. A full `assembleDebug`, the complete unit test suite and CI were not run in this change. Only the compile and the five new tests were run.

Later on 13 December 2026 the physical Redmi passed a synthetic offline Review walkthrough. Both clients now subscribe to authorized insert/update hints and refetch through RLS for removals. Parent route visibility uses migration 39 in the shared backend. Real transport, storage, Auth and provider acceptance remain external to the offline walkthrough.
