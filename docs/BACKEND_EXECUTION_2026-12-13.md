# Shared backend execution — 13 December 2026

**14 December continuation:** [Hosted showcase checkpoint](HOSTED_SHOWCASE_2026-12-14.md) records the actual Android adapter test, memory session-manager fix, local document/payment CORS fix, final 220-test run and Debug/offline Review artifacts. [Consolidated handover](https://github.com/Revenex-Ventures/erp-admin-panel/blob/98c2d48/docs/MANAGEMENT_HANDOVER_2026-12-14.md) records the shared database changes and real hosted acceptance. Earlier session statements below remain historical. Edge deployment is currently blocked by management HTTP 403.

This session modifies server code, tests, CI and documentation, preserving existing frontend WIP and application IDs. Canonical SQL remains in `D:/VS Code/erp-admin-panel`. The original 24 Android migrations are unchanged. Do not apply a second copy of the same migrations.

The payment server's HTTP shapes remain create/verify/status. It validates the bearer with GoTrue, derives assurance only from that accepted JWT and calls `authorize_payment_actor(actor, action, aal)`. Admin migration 30 deliberately closes the old service reservation grant; the server uses `reserve_razorpay_order_authorized`. Missing contracts fail closed. Accountant reads remain SQL/RLS reads; the server's status endpoint can settle a payment and is therefore not available to accountants. Admin/Principal mutation-capable calls require AAL2; Student/Parent retain their ordinary authenticated payment flow, scoped by the existing fee/order ownership checks.

Admin migrations 29–33 also provide fenced push claims, account access transitions, payment events and scoped reconciliation, and TEST refund requests/independent approvals/provider-confirmed reversals. Refund execution and the signed Resend Auth email hook live in the Admin repository. No refund provider secrets or Auth token-generation logic are added to Android. New refund/invitation UI is outside this backend-only session.

The CI deployment job now requires `workflow_dispatch` on main, in addition to its existing environment gates. A push alone no longer deploys. The old schema-24 condition is not evidence that newer Admin contracts exist: operators must follow the Admin compatibility matrix before any deployment. Nothing was pushed or deployed here.

Current verification: payment handler 24/24 tests passed; the Android database/source suites passed 142 schema/RLS checks, 22 pre-change payment tests and 74 other handler/workflow tests before this session's server changes; the updated 24-case payment suite was then rerun. Deno checks passed for all three Android Edge Function hosts. Gradle `testDebugUnitTest assembleDebug assembleReview lintDebug lintReview verifyNoFirebaseDependencies` completed successfully using Android Studio JBR 21; warnings remain, including SDK platform-tools location and deprecated SDK/UI APIs. Final suite counts and later reruns are recorded in the Admin execution log.

Hosted Supabase, actual FCM/Resend/Razorpay TEST delivery, physical-device cross-client flows and restore rehearsal remain unverified. Android privileged MFA workflows still need client acceptance; SQL rejecting AAL1 is not proof that Android can complete the challenge. Existing password recovery callback is `revenex://auth/reset-password`; verify both release variants with the Auth redirect allowlist before enabling invitations. Review-app callback separation and complete MFA factor lifecycle remain acceptance work.

## Shared authentication continuation

Admin owns migration 36 and the two-person Principal recovery case workflow. Android adds verified authenticator management and isolates password recovery from the signed-in school account. Android Razorpay validates the original caller against the shared Principal recovery gate before provider operations. Deploy current Android and Admin payment handlers only with a compatible shared schema. See [Android Principal MFA](ANDROID_PRINCIPAL_MFA.md) and the shared execution log for local evidence.

### Shared transport and sync continuation

Admin owns migrations 37–39. The Android Realtime client uses school-filtered insert/update hints and reconciles missing or deleted records through RLS reads. The cloud Parent dashboard consumes the scoped `child_transport` RPC. Use isolated staging for transport RPC acceptance on both clients. The physical Redmi evidence is for Local Demo only, with the offline Review artifact described in DEVICE_TESTING.md.
