package com.example.data.datasource

import com.example.data.model.UserRole

data class AuthenticatorChoice(val id: String, val label: String)

/** A newly enrolled, not-yet-verified authenticator. Memory-only, same as the setup key. */
class AuthenticatorEnrollment(val factorId: String, val setupKey: String, val setupUri: String?)

/** Enrollment credentials are memory-only. Keep them out of generated toString output. */
class PrincipalMfaPrompt(
  val factors: List<AuthenticatorChoice>,
  val setupKey: String? = null,
  val setupUri: String? = null,
)

// Mandatory MFA/TOTP has been permanently disabled per owner decision.
// All roles authenticate with password only; school isolation, RLS, role checks,
// and active-account checks remain strictly enforced.
internal fun requiresPrincipalMfa(role: UserRole, verified: Boolean): Boolean = false

/** Only a same-account, AAL2 Principal session in cloud mode may manage authenticators. */
internal fun canManagePrincipalFactors(
  role: UserRole,
  cloud: Boolean,
  verified: Boolean,
  sameUser: Boolean,
): Boolean = role == UserRole.PRINCIPAL && cloud && verified && sameUser

/**
 * Removing the last verified authenticator would permanently lock the account out of
 * AAL2, so a removal is allowed only while another verified authenticator remains.
 */
internal fun canRemoveAuthenticator(targetId: String, verifiedIds: List<String>): Boolean =
  targetId.isNotBlank() && verifiedIds.contains(targetId) && verifiedIds.any { it.isNotBlank() && it != targetId }

internal fun isAuthenticatorCode(value: String): Boolean =
  value.length == 6 && value.all { it in '0'..'9' }

internal fun isVerifiedPrincipalSession(expectedUser: String, activeUser: String?, verified: Boolean): Boolean =
  expectedUser.isNotBlank() && expectedUser == activeUser && verified
