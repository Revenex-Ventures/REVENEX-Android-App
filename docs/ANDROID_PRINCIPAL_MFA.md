# Android Principal MFA

**14 December evidence:** Actual hosted Principal/Admin TOTP and AAL1 mutation denial passed through the shared backend acceptance scripts. The Android Parent adapter passed hosted sign-in/read-back/logout. These do not establish physical Android Principal enrollment or lost-device recovery acceptance. Session-manager changes and exact final test results are recorded in [the hosted showcase checkpoint](HOSTED_SHOWCASE_2026-12-14.md). Hosted recovery still requires the currently absent `admin-accounts` function and authorized Auth administration.

A school Principal signs in with the existing email and password form. The role comes from the protected Supabase profile. First-time setup uses an authenticator QR code or a manual setup key. A returning Principal can select from the account's verified TOTP factors. The app creates a fresh challenge on each submission and opens school data only when the active Supabase session has AAL2 and still belongs to the original account.

See the [Supabase TOTP guide](https://supabase.com/docs/guides/auth/auth-mfa/totp) for the Auth configuration and enrollment contract.

The setup key and code stay in memory. The app blocks screen capture while the authenticator form is open. To abandon the attempt, choose **Cancel sign-in**. Cancellation clears the local session and attempts to remove the unverified factor created by that sign-in. If the connection drops during cleanup, the school operator may need to remove the abandoned enrollment. Teacher, Student, Parent and Local Demo entry use their existing paths. An account with a verified factor type that Android cannot handle needs school support.

Use isolated synthetic staging with Auth TOTP enrollment and verification available and the canonical Admin backend chain applied. Sign in with a synthetic Principal account, enroll a factor, try an incorrect code, and verify a fresh code. Publish a synthetic teacher notice after verification. Confirm a password-only session is denied the same write. Sign out and return using the verified factor. Repeat with two verified factors, cancellation during enrollment, an expired session, and both Android app variants. Use a controlled school account and confirm Teacher and Local Demo sign-in still work.

Run `gradlew.bat :app:testDebugUnitTest --tests com.example.PrincipalMfaTest` in the Android checkout. Run `node --liftoff-only validation/mfa_aal2.test.mjs` in the Admin checkout for the existing notice RPC and other database authorization checks. The JVM tests cover the role gate, account identity guard and code validation. The database checks use simulated JWT assurance claims. Hosted TOTP and physical-device acceptance remain pending. 

## Verified factors and loss recovery

Open **Settings → Authenticators** after cloud Principal sign-in. Add and verify a backup factor before removing a lost one. The app retains setup credentials in memory, blocks capture while displaying them and validates the same Principal's active AAL2 session before factor actions. It attempts to clean up only a known unverified enrollment when canceled. If a network failure leaves the provider outcome unclear, reopen the factor list before retrying. Cleanup across an app process death or a provider timeout that returns no factor ID cannot be guaranteed.

Use a previously verified backup authenticator if available. If every factor is lost, contact the school recovery team. The proposed Admin workflow uses an explicitly assigned identity verifier and a separate approver. Once the reset is completed, sign in normally and verify a new authenticator before school data opens. Migration 36 blocks older verification tokens. It does not establish a real school's identity policy. See the [shared backend operator guide](https://github.com/Revenex-Ventures/erp-admin-panel/blob/98c2d48/docs/BACKEND_OPERATIONS.md#principal-authenticator-recovery).

The local acceptance suite covers the authorization and token-age boundary in disposable PostgreSQL, including during a partial Auth deletion. Run the same recovery on synthetic staging with both Debug and Review variants to verify actual provider session revocation, button and QR behavior, expired codes, abandoned enrollment and the first protected write after recovery.

On 13 December 2026, the full Android JVM suite passed 215 tests in 58 suites. Debug and Review assembled, and both APKs passed the private-configuration boundary scanner. The shared MFA SQL suite passed. ADB listed no device.

The follow-up on 13 December 2026 passed 219 JVM tests in 58 suites. Debug and Review both assembled and passed APK boundary checks. Android Razorpay passed 25 handler tests. ADB listed zero connected devices. The actual factor reset and new-device sign-in still need a synthetic staging device run.
