package com.example

import com.example.data.datasource.AuthenticatorEnrollment
import com.example.data.datasource.canManagePrincipalFactors
import com.example.data.datasource.canRemoveAuthenticator
import com.example.data.datasource.isAuthenticatorCode
import com.example.data.datasource.isVerifiedPrincipalSession
import com.example.data.datasource.requiresPrincipalMfa
import com.example.data.model.UserRole
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrincipalMfaTest {
  @Test fun passwordOnlyPrincipalRequiresAuthenticator() {
    assertTrue(requiresPrincipalMfa(UserRole.PRINCIPAL, verified = false))
    assertFalse(requiresPrincipalMfa(UserRole.PRINCIPAL, verified = true))
    for (role in listOf(UserRole.TEACHER, UserRole.STUDENT, UserRole.PARENT)) {
      assertFalse(requiresPrincipalMfa(role, verified = false))
    }
  }

  @Test fun onlyTheSameElevatedSessionCompletesSignIn() {
    assertTrue(isVerifiedPrincipalSession("principal", "principal", verified = true))
    assertFalse(isVerifiedPrincipalSession("principal", "principal", verified = false))
    assertFalse(isVerifiedPrincipalSession("principal", "different", verified = true))
    assertFalse(isVerifiedPrincipalSession("principal", null, verified = true))
    assertFalse(isVerifiedPrincipalSession("", "", verified = true))
  }

  @Test fun factorManagementRequiresCloudPrincipalAndOriginalElevatedSession() {
    for (role in UserRole.entries) {
      for (cloud in listOf(false, true)) {
        for (verified in listOf(false, true)) {
          for (sameUser in listOf(false, true)) {
            org.junit.Assert.assertEquals(
              role == UserRole.PRINCIPAL && cloud && verified && sameUser,
              canManagePrincipalFactors(role, cloud, verified, sameUser),
            )
          }
        }
      }
    }
  }

  @Test fun removalRequiresAnotherDistinctVerifiedAuthenticator() {
    assertTrue(canRemoveAuthenticator("old", listOf("old", "backup")))
    assertFalse(canRemoveAuthenticator("old", listOf("old")))
    assertFalse(canRemoveAuthenticator("old", listOf("old", "old", "")))
    assertFalse(canRemoveAuthenticator("unverified", listOf("old", "backup")))
    assertFalse(canRemoveAuthenticator("", listOf("", "backup")))
  }

  @Test fun enrollmentCredentialsAreExcludedFromObjectLogging() {
    val enrollment = AuthenticatorEnrollment("factor", "setup-secret", "otpauth://example")
    assertFalse(enrollment.toString().contains(enrollment.setupKey))
    assertFalse(enrollment.toString().contains("otpauth:"))
  }

  @Test fun acceptsExactlySixAsciiDigitsIncludingLeadingZeros() {
    assertTrue(isAuthenticatorCode("000123"))
    for (code in listOf("", "12345", "1234567", "12345a", " 12345", "१२३४५६")) {
      assertFalse(isAuthenticatorCode(code))
    }
  }
}
