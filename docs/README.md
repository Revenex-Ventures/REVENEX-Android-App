# Project documentation

Use these documents as the current entry points. Historical delivery reports and duplicated directory READMEs were removed from the active tree; Git history and the ignored local cleanup backup retain them.

| Document | Purpose |
|---|---|
| [Development](DEVELOPMENT.md) | Tools, structure, build commands and conventions |
| [Architecture](ARCHITECTURE.md) | Android/backend boundaries and synchronization |
| [Testing](TESTING.md) | Automated checks and verification rules |
| [Device testing](DEVICE_TESTING.md) | Manual cross-portal acceptance checklist |
| [Android Principal MFA](ANDROID_PRINCIPAL_MFA.md) | Enrollment, verification, cancellation and staging checks |
| [Screens and workflows](SCREENS_AND_WORKFLOWS.md) | Routed actions, permissions and honest gaps |
| [Backend remediation](BACKEND_REMEDIATION.md) | Attendance, complete reads, stored-object and publication fixes; synthetic hosted-test plan |
| [Coordinated demo release](DEMO_COORDINATED_RELEASE.md) | Conditional migration/function order, immutable source manifest, operator access and synthetic acceptance gates |
| [Backend security review](BACKEND_SECURITY_REVIEW.md) | Stream/quota fixes, fresh integration probes and remaining security gaps |
| [Backend hardening](BACKEND_HARDENING.md) | Quotas, object-version inspection, rollout order and remaining operator work |
| [Deployment](DEPLOYMENT.md) | Exact CI triggers, quality/deployment gates and operator prerequisites |
| [Security](SECURITY.md) | Credentials, RLS, private files and payment boundaries |
| [Known limitations](KNOWN_LIMITATIONS.md) | Unfinished and unverified capabilities |
| [Shared ERP readiness](ANDROID_SHARED_ERP_READINESS.md) | Shared-Supabase compatibility report, password-recovery design, proposed deep link, Admin decisions D1-D8 and blockers |
| [Google and School ID auth plan](AUTH_GOOGLE_SCHOOL_ID_PLAN.md) | Approved plan (10 Dec 2026): flows, School ID enumeration review, pre-link isolation probe, backend/Admin changes, phases and open decisions |
| [Verification](VERIFICATION.md) | Dated implementation/test evidence |
| [Design system](DESIGN_SYSTEM.md) | Shared Compose presentation and appearance |
| [Assets](ASSETS.md) | Photograph attribution and original motion references |
| [Architecture decision](decisions/001-separate-school-administrator-role.md) | Principal versus administrator responsibilities |

Backend-specific operator instructions live beside their implementation: [Supabase](../supabase/README.md), [payments](../supabase/RAZORPAY_SETUP.md), [server AI and deployment](DEPLOYMENT.md).


## Documentation maintenance — 31 October 2026

The [root README change record](../README.md) is the A-to-Z backend/configuration change index. Update it and the relevant directory README with every change, including small behavior, command, prerequisite, compatibility or limitation changes. Link detailed technical evidence here instead of duplicating conflicting claims. Keep historical checkpoints dated; source implementation, local checks, exact-commit GitHub CI and authenticated hosted verification are different states.

Current distinction: migrations 20–24 are prepared only; the prior hosted checkpoint remains 1–19 with later role read evidence. [Verification](VERIFICATION.md) records reruns/failures and GitHub run links. [Known limits](KNOWN_LIMITATIONS.md) and [security](SECURITY.md) track pending rollout, transport, restore, MFA, alerting and school-policy work. No frontend/UI edits are part of this backend follow-up.
# Current backend execution

See [13 December shared backend changes](BACKEND_EXECUTION_2026-12-13.md) for payment actor/MFA contracts, coordinated migration rollout, manual deployment requirements and current verification limits.

[Android Principal MFA](ANDROID_PRINCIPAL_MFA.md) records factor management, recovery dependencies and the verification steps for both variants.
# Latest hosted execution

Read [14 December Android hosted evidence](HOSTED_SHOWCASE_2026-12-14.md) and [the consolidated management handover](https://github.com/Revenex-Ventures/erp-admin-panel/blob/98c2d48/docs/MANAGEMENT_HANDOVER_2026-12-14.md) for current results. Earlier checkpoint entries remain historical.
