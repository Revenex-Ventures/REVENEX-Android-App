# Android hosted showcase verification — 14 December 2026

## Owner-access continuation

Both Debug and cloud Review now passed 220 JVM tests across 59 suites, with zero failures/errors/skips in each variant. The hosted adapter test includes the recovered synthetic Principal: password-only sign-in is gated, the replacement authenticator verifies, school data loads, and a cancelled extra enrollment is removed. This is real hosted Auth/API acceptance inside Robolectric, not physical-device acceptance.

Opt-in cloud Review verification:

```powershell
.\gradlew.bat testReviewUnitTest -PrevenexReviewUnitTests=true --max-workers=2 --offline --console=plain
```

Set `REVENEX_HOSTED_FIXTURE` to the ignored Admin acceptance fixture first. Omit `revenexOfflineReview` for cloud tests. Review host tests use AGP's supported `hostTests` switch and a test-only Compose activity dependency. The branding assertion now expects the Review resource name. Four initial cross-suite Compose idling failures passed individually; isolating Review suites into separate JVMs then produced a clean full run. Normal delivery builds do not include that test-only dependency.

The compatible document/payment hosts are deployed. The inspector additionally handles `PT409` as an HTTP 409 after canonical Admin migration 41 repaired deliberate serialization-conflict signals. All eight shared functions are ACTIVE; the remote AI provider adapter was preserved. Email/push/refund providers remain disabled pending fresh configuration and controlled acceptance. Actual two-person recovery passed through the deployed Admin service, including factor removal, rejection/expiry/replay/concurrency/interrupted lease and replacement-factor enforcement.

The offline Review APK below remains the delivery artifact. Its hash and the Debug hash were independently rechecked after expanded tests and remain unchanged. A later combined lint/build attempt encountered a shared Gradle journal lock; isolated-cache rebuilds and APK scans succeeded, but fresh lint analysis stalled in K2 and was gracefully cancelled. Operator daemon cleanup is pending; this is not a fresh lint pass. Earlier successful lint runs remain historical evidence.

The complete cross-repository record is [the management handover](https://github.com/Revenex-Ventures/erp-admin-panel/blob/98c2d48/docs/MANAGEMENT_HANDOVER_2026-12-14.md). Approved UI and application IDs are preserved.

`HostedShowcaseAcceptanceTest` exercised the real `SupabaseDataSource` against the canonical hosted project using a newly created synthetic Parent. It passed password sign-in, protected role resolution, one linked student, the Admin-written transport route, reconciliation and logout clearing. This is a Robolectric/JVM adapter test, not a physical-device UI acceptance test. The opt-in fixture path is supplied through `REVENEX_HOSTED_FIXTURE`; never print or commit its content.

`SupabaseProvider.kt` now explicitly configures memory session managers for school/recovery Auth clients and a memory PKCE verifier cache for the school client. The recovery client's separate verifier lifecycle is retained. This avoids the SDK default persistent session manager initialization and enforces the existing memory-only school-session intent.

Document and payment Edge hosts now wrap their business handlers in the canonical CORS allowlist. New tests verify approved preflight, foreign-origin denial, native authentication status and both host integrations. At this earlier checkpoint deployment was blocked by management HTTP 403; the owner-access continuation above subsequently deployed and verified both fixes. Actual native hosted document inspection succeeded and recorded object-version/hash evidence. Four database inspection guards were subsequently activated and tested through authenticated assignment calls.

Earlier passing command, with JDK 21 and the opt-in fixture environment variable, passed:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug assembleReview lintDebug lintReview verifyNoFirebaseDependencies -PrevenexOfflineReview=true --offline --console=plain
```

Results: 220 tests, 59 suites, zero failures/errors/skips. Both APKs passed server-prompt/private-configuration boundary scans. Existing deprecation warnings remain.

| Artifact | SHA-256 |
| --- | --- |
| Debug `app/build/outputs/apk/debug/app-debug.apk` | `B3B22CE914A11C1A090A0008FC142413FA83C917CAB5E62592302D6FE057FC96` |
| Offline Review `app/build/outputs/apk/review/app-review.apk` | `F694CDF0674632727198E996043FDCE1900415BD105C6AE3BC48A8F142CB817C` |

No ADB device was attached during this pass. The offline Review cannot establish hosted behavior. Physical Principal lost-device recovery, push delivery, provider checkout/refunds and network-interruption acceptance remain pending. No external payment, email or push transaction was sent.
