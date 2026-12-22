# Authentication plan: Google Sign-In and School ID login

Status: plan approved by the project owner on 10 December 2026. Sections 4 and 5 record two follow-up investigations that the owner asked for. Their results change how School ID login is designed (section 4.4 replaces the earlier "decoy email" design). Nothing in this plan has been built. No migration, Edge Function, Supabase setting or OAuth client was created or changed. The decisions in section 12 are still open.

Evidence labels: *source* = read in the repository; *local* = run on this machine against PGlite; *upstream* = read in Supabase's published source or docs on 10 December 2026; *not verified* = needs a hosted staging project or a device.

## 1. Requirements (approved)

- **Google Sign-In.** Native Credential Manager and a Google ID token. `serverClientId` is the Web OAuth client ID. Nonce verification stays on. A first-time Google user must redeem a School Code plus a school-issued invitation code before reaching any school data. A matching email must never grant membership.
- **School ID + password.** Login is School Code + allocated ID + password. Only authorized school administrators create accounts and credentials. Password reset uses a verified process.
- **Shared backend.** Android and the Admin Dashboard use one Supabase project and the same account and membership records. There are no duplicate tables and no conflicting migrations.

## 2. Facts this plan relies on

| Fact | Evidence |
|---|---|
| `profiles.id` is the Auth user ID. A profile has exactly one `school_id` and `session_id`, so an account belongs to one school. | Source: Android migration 1 |
| The membership helpers (`has_role`, `context_ok`, `school_member`, `own_student`, `teaches`) read `profiles` and ignore deactivated profiles. | Source: Admin migration 17 |
| Admin `admin-accounts` creates users with a real, pre-confirmed email. It resets passwords by returning a temporary password, and deactivates by banning in Auth. | Source: `erp-admin-panel/supabase/functions/admin-accounts/core.mjs` |
| There is no school code, login ID, invitation or `must_change_password` column yet. | Source: both migration chains |
| Hosted Auth: Google on, email on, sign-ups allowed. | Hosted, read-only `/auth/v1/settings` |
| Supabase links identities that share a verified email automatically. Admin-created accounts are pre-confirmed, so a Google account with the same address would join that school account. | Source plus Supabase identity-linking docs |

## 3. Architecture

### Identity model
- One Auth user per person. Supabase Auth is the only password store.
- School-ID accounts get an opaque Auth email, for example `u-<random uuid>@id.revenex.invalid`. Nobody sees it; it is not derived from the ID, and it is never sent to a client (section 4). It cannot match a real Google email, so automatic linking cannot attach a Google login to it.
- Membership stays the profile record: `profiles`, `students.profile_id`, `teachers.profile_id`, `parent_student_links`. No parallel membership table.

### Flow A: School code + ID + password (revised, see section 4.4)
```
Android                         Edge Fn school-login (server)              Supabase Auth / DB
  | code, id, password -------->|                                           |
  |                             | limiter: per IP, per hashed target,       |
  |                             |   per school, global  (fail closed) ----->|
  |                             | lookup schools.code + login_identities ->|
  |                             | usable account?  yes: its opaque email    |
  |                             |                  no / deactivated:        |
  |                             |                  timing-sentinel email    |
  |                             | password grant (secret key +              |
  |                             |   Sb-Forwarded-For: client IP) ---------->|
  |                             | pad response to a fixed floor             |
  |<-- session  | or generic "School code, ID or password is incorrect" ----|
  | importSession -> existing path: profiles -> role -> MobileRoleAccess -> RLS snapshot
  | profiles.must_change_password -> Change Password screen first
```

### Flow B: Google, returning member
```
nonce raw = 32 random bytes; hashed = SHA-256(raw)
CredentialManager.getCredential(GetSignInWithGoogleOption(serverClientId = WEB client, nonce = hashed))
-> GoogleIdTokenCredential.idToken
-> auth.signInWith(IDToken){ provider = Google; idToken; nonce = raw }
-> profiles row found -> existing role path
```

### Flow C: Google, first time (school linking)
```
signInWith(IDToken) -> Auth user exists, no profile -> PendingSchoolLink (section 5)
School Link screen: school code + invitation code
-> rpc redeem_school_invitation(p_school_code, p_code)
     SECURITY DEFINER, auth.uid(), row lock; unexpired, unrevoked, unredeemed, school matches,
     caller has no profile, attempt limits; profile role/school/session/target come FROM THE
     INVITATION ROW; bind target; mark redeemed; audit
-> success: start the normal profile path from scratch. Failure: generic error. Cancel: sign out.
```

### Flow D: Password recovery
- **Real-email accounts:** the PKCE email reset already built (`docs/ANDROID_SHARED_ERP_READINESS.md`).
- **School-ID accounts:** an administrator resets through `admin-accounts`. That gives a one-time temporary password and sets `must_change_password`. An optional later step sends a link to a verified recovery address (decision D7).
- **Google-linked users:** recover by signing in with Google.

## 4. Investigation: School ID login without account enumeration

### 4.1 Question
Can the earlier design work: `resolve-school-login` returns the account's opaque email, or an HMAC-derived decoy for unknown IDs, and the app then calls `signInWith(Email)` itself? Specifically, does it avoid exposing account information and make enumeration impractical once rate limits, timing and monitoring are considered?

### 4.2 Findings

| # | Finding | Evidence | Effect on the decoy design |
|---|---|---|---|
| F1 | For an unknown email, Supabase Auth's password grant returns `invalid_credentials` straight after the user lookup and **skips the bcrypt comparison**. A real account runs bcrypt first. Netlify's original GoTrue compared a dummy hash to hide this; Supabase's current `token.go` has no dummy comparison. | Upstream: `supabase/auth` `internal/api/token.go`, `ResourceOwnerPasswordGrant` | A decoy email always takes the fast path and a real one the slow path. Timing the Auth call tells an attacker whether an ID exists. **Breaks the design.** |
| F2 | Auth checks `IsBanned()` **before** the password and returns a distinct `user_banned` code. Admin deactivation bans the Auth user. | Upstream `token.go`; source `admin-accounts` (`ban_duration`) | Any password, even a wrong one, reveals that a deactivated ID exists and is deactivated. **Breaks the design.** |
| F3 | Once a client holds an opaque email, it can call the Auth password grant directly, many times, from many IPs. Auth's own limits are per IP. | Design analysis; Supabase rate-limit docs | Any per-account limit in the function is bypassed after one lookup. **Breaks the design.** |
| F4 | If the function signs in on the server instead, Auth sees the function's IP and applies per-IP limits to all school users together, unless IP forwarding is used. Supabase supports the `Sb-Forwarded-For` header only with a **secret API key** (`sb_secret_…`) and only after **Enable IP address forwarding** is turned on. | Upstream: Supabase "Forward end-user IP addresses" (updated 4 Dec 2026) | A server-side design needs this setting and a secret key held by the function. |
| F5 | The existing `security_events` table only allows `RATE_LIMIT_DENIED` for the four payment and inspection operations, and requires `school_id` and `actor_id`. | Source: Android migration 23 | It cannot record failed logins from people who are not signed in. A separate event table is needed. |
| F6 | A limiter that only counts attempts against **existing** accounts leaks existence through when it returns 429. | Design analysis | Limits must be keyed on the normalized input, whether or not it matches an account. |

**Conclusion.** Reject the "return an email or a decoy" design. Use a server-side sign-in function. It never returns account data and makes every failure look the same.

### 4.3 Threats this design must handle

| Threat | Practical form |
|---|---|
| ID enumeration | Timing (F1), error codes (F2), limiter behavior (F6), response size or headers, school-code checks |
| Online password guessing | One target repeatedly, or one common password across many IDs (spraying) |
| Credential stuffing | Leaked password lists, many IPs |
| Lockout denial of service | Attacker fails on purpose to lock out a real student |
| Bypassing the function | Calling Auth directly with a known or guessed Auth email |
| Data leaks | Logs, error messages, analytics, crash reports containing passwords or IDs |
| School-code enumeration | Finding which schools use the system |

### 4.4 Recommended design: `school-login` Edge Function

**Input and output**
- POST `{school_code, login_id, password}`. Body limit 2 KiB, using the existing `_shared/bounded-body.mjs`.
- On success, return only the Auth session (access and refresh tokens). Android imports it (`auth.importSession`) and then runs the existing profile path. After that, Android refreshes directly with Auth.
- Every failure returns `400 {"error":"invalid_login"}` with an identical body: unknown school, unknown ID, wrong password, deactivated, retired ID, no password set.
- Throttling returns `429 {"error":"too_many_attempts"}` with a fixed `Retry-After`.
- If the limiter or database is unavailable, return `503` and do not sign in (the existing fail-closed pattern).
- No other error text, no `Server-Timing` header, and no account-specific headers.

**Equal work on every path (fixes F1 and F2)**
1. Normalize the input: trim, case-fold the school code, apply the approved ID rules (decision D12).
2. Do one indexed lookup that joins `schools.code` → `login_identities` → `profiles` (`deactivated_at is null`, identity not retired).
3. If there is a usable account, use its opaque email. If not (unknown school, unknown ID, retired, deactivated), use the **timing-sentinel** email. The sentinel is one real, unbanned Auth user with a 64-byte random password that nobody keeps, **no profile** and no identities. Its bcrypt cost matches normal users. Even if its password were guessed, it would only open a profile-less session, which has no access (section 5).
4. Always make exactly one password-grant call to Auth.
5. **Banned accounts never reach Auth.** The function checks `deactivated_at` itself and routes those to the sentinel, so `user_banned` never appears. Admin keeps the Auth ban as a second layer for direct calls.
6. Pad the total response time to a fixed floor (proposed 900 ms, measured on staging). Pad successes too, so the function's own lookup differences are hidden.

**The opaque email never leaves the server (fixes F3).** No endpoint returns it. Admin screens do not display it. The random UUID part cannot be guessed. The Android email tab still exists for legacy accounts, but direct Auth calls only work for an email the caller already knows.

**Layered rate limits (fixes F4 and F6).** All keys are HMAC-SHA256 with a server secret `LOGIN_LIMIT_KEY`. Raw IPs and IDs are not stored.

| Key | Proposed limit (decision D8) | Purpose |
|---|---|---|
| Client IP | 10 attempts per minute, 60 per hour | Slows a single attacker |
| Hashed (school code, ID) target, failures only | 5 per 15 minutes, then exponential backoff up to 1 hour; a success resets it | Limits guessing on one account, without a permanent lock |
| (IP, target) | 3 failures per 15 minutes | Lets a real student keep trying from their own device while an attacker elsewhere is throttled |
| School (when the code resolves) and global | Alert thresholds and a hard ceiling | Stops mass stuffing; protects Auth quotas |
| Auth's own per-IP limits | Supabase defaults or tuned values, applied to the real client IP through `Sb-Forwarded-For` | Second layer |

- Limits apply whether or not the input matches an account (F6).
- The limiter runs in one SECURITY DEFINER SQL function callable only by the service role, with an advisory lock, like `reserve_backend_request`.
- The client IP is taken from the Edge runtime's forwarded header. Whether that header can be trusted on Supabase Edge Functions must be **checked on staging** before relying on it. Supabase community discussion #52496 asks the same question.
- Optional CAPTCHA (Turnstile or hCaptcha), checked by the function after N failures from an IP (decision D8).

**Monitoring (fixes F5)**
- New table `auth_login_events(id, created_at, outcome enum(SUCCESS, INVALID, THROTTLED, UNAVAILABLE), ip_hash, target_hash, school_id null)`. It never stores the password, raw ID, raw IP or Auth email. `school_id` is only filled after a successful sign-in, so the event table itself reveals nothing. Retention: 90 days (decision).
- Add read-only operator counts to the existing operations-count script.
  - Alerts:
    - failures per target above threshold;
    - distinct targets per IP (spraying);
    - distinct IPs per target (distributed guessing);
    - sentinel share of attempts (enumeration);
    - per-school spikes;
    - 503 rate.
  - The alert destination is still the open operator item "approved monitoring destination" in `docs/SECURITY.md`.

**Handling the password**
- The function never logs the request body. Errors are built from fixed strings, the body buffer is discarded after use, and there is no analytics on this route.
- The password is visible only inside Supabase's own Edge runtime, which is the same trust boundary as Auth.
- Android sends it once over TLS and keeps it only in memory (existing rule).

**Secrets (function secret store only):** `SB_SECRET_KEY` (a secret API key, needed for `Sb-Forwarded-For`), `LOGIN_LIMIT_KEY`, the sentinel password (or none, if the sentinel is created with a random password that is thrown away), and the service role key used for lookups.

**Related hardening**
- If the plan supports it, the **Password Verification Attempt hook** in Supabase Auth (seen in `token.go`) can enforce per-user lockouts even on direct Auth calls. This matters for legacy email accounts. Plan availability must be checked.
- Keep the same generic message in Android. Never log `login_id` in crash or analytics.

### 4.5 Remaining risk after the fix
- Network jitter and function cold starts add noise, not signal. The floor must sit above the slowest normal path (cold start included), so a cold start cannot reveal anything. Measure this.
- Lockout denial of service is reduced, not removed. An attacker using many IPs can still slow one real account to the 1-hour cap. Administrators see the events and can reset the counter.
- Weak passwords stay the main risk: enforce Auth's password policy and leaked-password check, and the forced change after any administrator reset.

### 4.6 Acceptance tests (staging, synthetic data)
1. For five classes of input (existing ID with wrong password, unknown ID, unknown school, deactivated ID, retired ID), send 500 timed requests each from one client. The medians must be within 5 ms of each other, and a two-sample Kolmogorov–Smirnov test must show no difference at p ≥ 0.05. The body, status and headers must be byte-identical.
2. Deactivated ID with any password: `invalid_login`, never `user_banned`.
3. Limiter returns 429 at the same count for an unknown ID and an existing ID.
4. With IP forwarding on, Auth limits count per client IP. With it off, the function refuses to start (configuration check).
5. No response, log line or event row contains a password, raw ID, raw IP or Auth email (scan the logs).
6. A direct Auth password grant with a guessed opaque-domain email fails, and the guess space is impractical (UUID).
7. Sentinel session, forced through a test-only route: gets no access (section 5 probe).
8. Limiter outage: 503, no sign-in.

## 5. Investigation: Google user who has not redeemed an invitation

### 5.1 Requirement
An Auth user without a profile (Google-authenticated, no redeemed invitation) must not load school data, subscribe to school Realtime channels or use privileged Edge Functions.

### 5.2 Database, Storage and Realtime (local probe, 10 December 2026)

**Method.** I wrote a throwaway script outside both repositories. It loaded the full Android chain (24 migrations) plus all Admin migrations through Admin's PGlite harness (`validation/lib/harness.mjs`) with the Android seed. It then created an Auth user with a Google identity row and no profile, and acted as that user with role `authenticated`.

| Check | Result |
|---|---|
| Every table or view `authenticated` may SELECT in `public` and `storage` | 45 relations queried, **0 rows returned** (16 contain seeded data) |
| Every INSERT, UPDATE, DELETE or ALL policy for `authenticated` | 58 policies, **all gated** on a profile, a membership helper or a profile-linked row |
| Every `public` function `authenticated` may execute, called as this user | 52 functions: **51 raised 42501**; `reserve_assistant_request` returned `false`, so no quota was used and no AI was served |
| Storage `erp-documents` | read 0 objects; upload **denied** by RLS |
| Realtime | All 20 published tables return 0 rows to this user. Supabase applies RLS to each `postgres_changes` subscriber, so a subscription gets no school events. **Hosted: not verified.** |
| Broadcast / Presence | Android uses only `selectAsFlow` (`postgres_changes`). Neither migration chain defines `realtime.messages` policies. |

### 5.3 Edge Functions (source review)

| Function | What a profile-less user gets |
|---|---|
| `razorpay-payments` | Auth check passes, then `reserve_backend_request` finds no profile and returns `false`, so the function answers **429** "limit reached". Access is denied, but the message is misleading. |
| `inspect-document` | Same path: **429**, denied. |
| `revenex-ai` | Context lookup finds no profile: **403** "No supported, provisioned school profile". |
| `admin-accounts` (Admin) | `callerProfile` requires PRINCIPAL or ADMIN: **403**. |

### 5.4 Android client (source review)
- `authenticateSession` today stops with "School profile not provisioned" and clears the session before any snapshot, Realtime or function call.
- `MainActivity` preloads Razorpay checkout when `currentUser.id` is not blank. The pending state must keep `currentUser` as the signed-out user so this never runs.

### 5.5 Required design for the pending state
1. **Android:** a separate `PendingSchoolLink` state. Keep the pending session apart from the school session: `authenticated = false`, `currentUser` stays signed out, no `fetchSchoolSnapshot`, no `liveJob`, no Functions, no Storage, no Razorpay preload.
   - The only calls allowed in this state are `redeem_school_invitation` and sign-out.
   - The pending session ends after 10 minutes, on cancel, and when the app goes to the background.
   - After a successful redemption, discard the pending state and run the normal profile path from the start.
2. **Server (main control, already true):** access rules and functions treat "no profile" as "no access". Keep this as a permanent regression test: turn the probe in 5.2 into a test in the shared harness that runs on every new migration from either repository.
3. **New objects** (invitation RPC, `school-login`) are the only things a profile-less user may call. They carry their own limits (invitation: 5 failed attempts per user per hour and 20 per IP per hour; decision D8).
4. **Realtime setting:** turn off public channel access (private channels only) so Broadcast and Presence also require authorization. Android does not use them, so nothing breaks. This is a hosted setting and was not changed.
5. **Edge Function wording (small, Android-owned):** return 403 "No provisioned school profile" instead of 429 for a missing profile in `razorpay-payments` and `inspect-document`. This is a clarity fix; access is already denied. Coordinate before changing.
6. **Orphan cleanup:** a scheduled job removes profile-less Auth users with no redemption after N days (decision D6). It never touches users who have a profile.
7. **Do not** add a JWT "member" claim through a custom access token hook. Access rules already read `profiles` on every query, and a claim would go stale after membership changes.

### 5.6 Related finding (not caused by this plan)
- `reserve_backend_request` and `reserve_razorpay_order` look up the profile without checking `deactivated_at`. Deactivation also bans the Auth user, so the functions' `/auth/v1/user` check should fail first.
- Whether Auth's user endpoint rejects banned users' existing tokens must be **verified on staging**. If it does not, add the `deactivated_at` check in a coordinated Android migration.

## 6. Android implementation plan

1. **Configuration.**
   - Add `GOOGLE_WEB_CLIENT_ID` to `supabase.local.properties` and to the Gradle allow-list in `app/build.gradle.kts`. Check the `*.apps.googleusercontent.com` format and expose it through `BuildConfig`.
   - Update `scripts/check_apk_boundary.py` if that script lists allowed fields.
   - Secret keys never go into Android.
2. **`GoogleCredential.kt`** (new):
   - Generate the nonce with `SecureRandom` and hash it with SHA-256.
   - Use `GetSignInWithGoogleOption` for the button, and optionally `GetGoogleIdOption(filterByAuthorizedAccounts = true)`.
   - Handle cancellation silently. `NoCredentialException` gets a message; other errors are generic.
   - Never log the token.
3. **`SupabaseDataSource` refactor.** Split `authenticateSession` into:
   - `establishSession { … }`, which runs the existing clear, sign-in and revision steps;
   - `loadAuthorizedProfile()`, which runs the existing profile, role and `MobileRoleAccess` checks, the snapshot load and Realtime.

   Add:
   - `authenticateWithGoogle(idToken, rawNonce)`: a missing profile gives `PendingSchoolLink` (section 5.5).
   - `authenticateWithSchoolId(code, id, password)`: calls `school-login`, then `importSession`, then `loadAuthorizedProfile`. A missing profile here is an error.
4. **`SchoolAuthApi.kt`:** `school-login` and `redeem_school_invitation` wrappers with fixed generic errors.
5. **UI:**
   - Sign-in has two tabs: School ID, and Email (legacy, decision D10). Add "Continue with Google".
   - New `SchoolLinkScreen` and `ForcedPasswordChangeScreen` (reusing `NewPasswordForm`).
   - "Forgot password" routes by account type.
   - Replace the outdated help text in `AuthScreen`, `ProfileScreen` and `StudentCommunity`.
6. **State and routing:** add `PendingSchoolLink` and `MustChangePassword` to `ErpDataRepository` and `MainActivity`. Local Demo is unchanged.
7. **Manifest:** no change for native Google.
8. **Tests:**
   - JVM: nonce, error mapping, state machine.
   - Ktor `MockEngine` test: no Postgrest, Realtime, Storage or Functions request other than the invitation RPC happens in `PendingSchoolLink`.
   - Compose: tabs, link screen, cancellation.
   - No live Google in CI.

## 7. Admin Dashboard and backend changes (Admin-owned or coordinated)

| Change | Where |
|---|---|
| Create School-ID accounts: generate the opaque Auth email, write `login_identities`, optionally store a verified recovery address, show a one-time temporary password, set `must_change_password`. Never display the opaque email. | `admin-accounts` |
| Issue, list, revoke and resend invitations. Show the plain code once; store only the hash. The invitation sets role, school, session and target. | New screen + RPCs |
| Allocate, rename and retire login IDs, unique per school | Admin screen |
| Reset password: add `must_change_password`; reset the target's login limiter | `admin-accounts` |
| Unlink a Google identity, deactivate (keep the ban; the function also checks `deactivated_at`) | `admin-accounts` |
| Login security view: counts from `auth_login_events`; clear one target's backoff | Admin screen |
| Admin web Google login with the same Web client; MFA for PRINCIPAL and ADMIN | Admin repo |

## 8. Supabase schema, access-rule, RPC and Edge Function changes (one owner, decision D1)

**Schema**
- `schools.code` (unique, case-insensitive).
- `login_identities(school_id, login_id_normalized, user_id unique, retired_at, created_by, created_at)`, unique `(school_id, login_id_normalized) where retired_at is null`.
- `school_invitations(id, school_id, session_id, code_hash unique, role, target_kind, target_id, expires_at, attempts, max_attempts, redeemed_by, redeemed_at, revoked_at, created_by, created_at)`.
- `profiles.must_change_password` (Admin's planned flag; reuse it, do not duplicate it).
- `login_attempt_limits` (hashed keys, windows, backoff).
- `auth_login_events` (section 4.4).
- Invitation attempt limits.

**Access rules**
- Enable row-level security on every new table and revoke client access by default.
- `login_identities`, `login_attempt_limits` and `auth_login_events`: no client access; service role and Admin RPCs only.
- `school_invitations`: same-school staff can read the metadata, never `code_hash`; writes only through RPCs.
- Existing rules are unchanged.
- Add the permanent profile-less regression test (section 5.5).

**RPCs**
- `redeem_school_invitation(p_school_code, p_code)`.
- `acknowledge_password_change()`, checked against the server-side reset time.
- Service-only `reserve_login_attempt(ip_hash, target_hash, school_id)` and `record_login_event(...)`.
- Admin invitation, issue and revoke RPCs following the panel's guard pattern.

**Edge Functions**
- `school-login` (section 4.4). No new function for Google; Auth checks the token itself.
- Optional 403 wording fix in `razorpay-payments` and `inspect-document` (section 5.5).

**Jobs:** orphan profile-less user cleanup; limiter and event retention.

## 9. Google Cloud and Supabase checklist

| # | Item | State |
|---|---|---|
| G1 | Owning Google Cloud project | Decision D5 |
| G2 | Consent screen: External; `openid email profile`; privacy policy; Production | Not done |
| G3 | **Web** client = `serverClientId` and token audience. JavaScript origins for Admin. Redirect `https://nhaxnuaxyqkgnlkwpqkw.supabase.co/auth/v1/callback` (Admin web only). | Not verified |
| G4 | **Android** clients (package + SHA-1) for debug, review, release and Play signing, registered after decision D2 | Not done |
| S1 | Supabase Google provider: Web client ID first in Client IDs; secret for Admin web | Enabled; client ID not verified |
| S2 | "Skip nonce check" **off** | Not verified |
| S3 | Self sign-up control (Before User Created hook, or no-profile-means-no-access plus cleanup) | Decision D6 |
| S4 | Automatic linking risk for legacy real-email accounts | Decision D4 |
| S5 | Redirect allow-list: `revenex://auth/reset-password` + Admin URLs, no wildcards | Not configured |
| S6 | **Enable IP address forwarding** (Auth → Rate Limits); create a secret API key for `school-login` | Not done (decision D13) |
| S7 | Realtime: private channels only | Not done (decision D14) |
| S8 | Custom SMTP; password policy and leaked-password check; Auth rate limits; MFA; Password Verification hook if the plan allows | Operator |
| S9 | Function secrets: `SB_SECRET_KEY`, `LOGIN_LIMIT_KEY`, service role; timing-sentinel user created by the operator | Not done |

## 10. Threat analysis

| Threat | Mitigation |
|---|---|
| Google email matches a school account | Opaque emails for ID accounts; decision D4 for legacy accounts |
| Self sign-up gains access | No profile means no access (probe in 5.2); pending state (5.5); cleanup |
| Invitation guessing | ≥128-bit codes stored as hashes, single use, expiry, per-user and per-IP limits, audit |
| Invitation used for another school | School code must match; role and target taken from the server row |
| Duplicate redemption or account | Row lock; caller must have no profile; unique `profile_id` links; target not already bound |
| ID or school enumeration | Server-side sign-in, sentinel, fixed floor, identical responses, input-keyed limiter (section 4) |
| Password guessing, spraying, stuffing | Layered limits, `Sb-Forwarded-For`, optional CAPTCHA, monitoring |
| Lockout denial of service | Backoff (no permanent lock), (IP, target) key, admin reset |
| Bypassing the function | Opaque email never returned; random UUID; Password Verification hook if available |
| Token replay or wrong audience | Nonce; Web client audience; Auth checks the signature |
| Leaked temporary password | Shown once, forced change, short validity (D7) |
| Client-side tampering with role or school | Taken from `profiles` only; `MobileRoleAccess` kept |
| Cross-school access | Existing helpers; tests |
| Secret exposure | Server-only; Gradle allows only public keys; CI APK boundary check |
| Logs leaking passwords or IDs | No body logging; hashed keys; log scan test |

## 11. Test plan

Staging only, synthetic schools A and B.

| # | Case | Expected |
|---|---|---|
| 1 | School ID login: student, teacher, parent | Correct dashboard; data within scope |
| 2 | Wrong password, unknown ID, unknown school, deactivated, retired | Identical response; timing test 4.6-1 passes |
| 3 | Throttling, unknown versus existing target | 429 at the same count |
| 4 | ADMIN on Android | Unsupported screen |
| 5 | Google returning member | Dashboard |
| 6 | Google cancelled, or no account on device | Stays on sign-in; no session |
| 7 | First-time Google user | Link screen; mock-engine and network capture show no school requests, Realtime or functions |
| 8 | Invalid, expired, revoked or used invitation | Generic failure; attempts counted |
| 9 | Valid invitation with the wrong school code | Failure; invitation not used |
| 10 | Same invitation redeemed at the same time | Exactly one success |
| 11 | User with a profile redeems | Rejected |
| 12 | Google email equals a legacy account's email | Decision D4 behavior; never silent access |
| 13 | Profile-less token against all tables, the bucket, Realtime and the 4 functions | All denied (hosted rerun of probe 5.2) |
| 14 | School A to school B: tables, RPCs, Storage paths, Realtime | Denied |
| 15 | Forced change after admin reset | Blocked until changed; server clears the flag |
| 16 | Email reset for a real-email account | Works; refused during an active session |
| 17 | School-ID account asks for email reset | Directed to the school |
| 18 | Deactivated user: ID, Google or email login, plus an already-issued token | Denied |
| 19 | Admin creates an ID, invitation or reset; Android sees it; Android redemption visible in Admin | Consistent |
| 20 | Nonce tampering | Rejected by Auth |
| 21 | APK and log scan | No secret, password, raw ID or opaque email |
| 22 | Package change (if approved) | New app installs; Google sign-in works only for the registered package and SHA-1 |
| 23 | Limiter or database unavailable | 503; no sign-in |

## 12. Package name: `com.example` → `com.revenex.erp`

**What changes**
- `applicationId` in `app/build.gradle.kts`. The review build becomes `com.revenex.erp.review` through its suffix.
- Documentation and commands: `AGENTS.md` (relaunch), `docs/DEVELOPMENT.md`, `docs/DEMO_COORDINATED_RELEASE.md`, `docs/ANDROID_SHARED_ERP_READINESS.md`.
- Register Google Android clients only for the new package.
- The unused `app/google-services.json` is keyed to `com.example`. Remove it.

**What does not change**
- `namespace` and the 161 `package com.example` Kotlin files (this can stay).
- The `revenex://` deep link and the redirect allow-list.
- CI APK names.
- The signing keys, so the SHA-1s stay the same.
- I found no Razorpay package registration in the source; confirm in the Razorpay dashboard.

**Existing installs**
- Android treats the new ID as a separate app with no update path. Local preferences and demo data are not migrated.
- School sessions are memory-only, so no saved credential is lost.
- This contradicts the current "keep the existing package ID" rule, which must be updated in the same change.

**Recommendation**
- Approve the change, `applicationId` only.
- Make it before registering any Android OAuth client or publishing (`com.example` cannot be published on Play).
- Ship it as one coordinated release, with notice to demo-device owners.

## 13. Phases

| Phase | Work | Depends on | Acceptance |
|---|---|---|---|
| P0 | Decisions D1–D14 recorded | none | Written answers |
| P1 | Package ID change (if approved), docs, remove the unused JSON | D2 | Clean device install; tests and CI green |
| P2 | Backend: schema, access rules, RPCs, limiter, events, `school-login`, sentinel, cleanup, permanent profile-less test, in the shared harness | D1, D3, D6, D7, D8, D9, D12, D13 | Local: tests 3, 8–11, 13–14, 20, 23 and limiter unit tests |
| P3 | Admin Dashboard: ID accounts, invitations, reset with forced change, login-security view | P2 | Admin tests; test 19 (Admin side) |
| P4 | Google Cloud and Supabase configuration on **staging** (G1–S9) | P1, D4, D5, D13, D14 | Checklist recorded; nonce check on; IP forwarding on |
| P5 | Staging security acceptance for `school-login` (section 4.6) | P2, P4 | All 4.6 tests pass, with recorded numbers |
| P6 | Android School ID login, forced change, recovery routing | P3, P5 | Tests 1–4, 15–18 on a device |
| P7 | Android Google and school linking, pending-state isolation | P4, P6 | Tests 5–13, 20 on a device |
| P8 | Cross-app and isolation acceptance, then coordinated production rollout | P3, P7 | Tests 14, 19, 21, 22; dated hosted evidence |

## 14. Decisions that need human approval

| ID | Decision |
|---|---|
| D1 | Owner of the new migrations and functions (Android, Admin, or a shared backend repo); update `MIGRATION_OWNERSHIP.md` |
| D2 | Package change (applicationId only), timing, demo-device reinstall; App Links now or later |
| D3 | **Revised:** approve the server-side `school-login` design (section 4.4), which replaces the decoy-email design. Opaque Auth emails for ID accounts. |
| D4 | Legacy real-email accounts and automatic Google linking: migrate to opaque emails, or require an invited link |
| D5 | Google Cloud project owner; consent-screen branding and publishing |
| D6 | Self sign-up control and orphan-cleanup retention |
| D7 | Recovery for ID accounts (admin reset only, or a verified address too); temporary-password lifetime |
| D8 | Limit values and backoff cap; CAPTCHA provider and trigger; invitation attempt limits |
| D9 | Which roles may be invited; whether PRINCIPAL and ADMIN may use Google; MFA for them |
| D10 | Keep email login for legacy accounts, and for how long |
| D11 | Multiple schools per person (out of scope unless approved; it changes every access helper) |
| D12 | School code format and backfill; login ID format and normalization |
| D13 | Turn on Auth IP address forwarding and issue a secret API key to `school-login`; response floor value; event retention |
| D14 | Realtime private-channels-only setting |
