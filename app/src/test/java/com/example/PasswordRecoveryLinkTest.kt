package com.example

import com.example.data.datasource.PasswordPolicy
import com.example.data.datasource.PasswordRecoveryLink
import com.example.data.datasource.PasswordRecoveryLink.Parsed
import org.junit.Assert.*
import org.junit.Test

class PasswordRecoveryLinkTest {
 private val base="revenex://auth/reset-password"
 @Test fun acceptsOnlyAOneTimeCode() {
  assertEquals(Parsed.Code("abcd1234-ef"),PasswordRecoveryLink.parse("$base?code=abcd1234-ef"))
 }
 @Test fun ignoresOtherRoutesHostsAndSchemes() {
  assertNull(PasswordRecoveryLink.parse(null))
  assertNull(PasswordRecoveryLink.parse("revenex://auth/other?code=abcd1234"))
  assertNull(PasswordRecoveryLink.parse("revenex://evil/reset-password?code=abcd1234"))
  assertNull(PasswordRecoveryLink.parse("https://auth/reset-password?code=abcd1234"))
 }
 @Test fun rejectsTokenFragmentsErrorsAndMalformedCodes() {
  assertTrue(PasswordRecoveryLink.parse("$base#access_token=x&type=recovery") is Parsed.Failure)
  assertTrue(PasswordRecoveryLink.parse("$base#error=access_denied&error_code=otp_expired") is Parsed.Failure)
  assertTrue(PasswordRecoveryLink.parse(base) is Parsed.Failure)
  assertTrue(PasswordRecoveryLink.parse("$base?code=short") is Parsed.Failure)
  assertTrue(PasswordRecoveryLink.parse("$base?code=abcd1234%27%3Bdrop") is Parsed.Failure)
 }
 @Test fun rejectsDuplicateCodesAndNoncanonicalCallbackAuthorities() {
  assertTrue(PasswordRecoveryLink.parse("$base?code=abcd1234&code=efgh5678") is Parsed.Failure)
  assertTrue(PasswordRecoveryLink.parse("$base#code=abcd1234") is Parsed.Failure)
  assertTrue(PasswordRecoveryLink.parse("revenex://auth:555/reset-password?code=abcd1234") is Parsed.Failure)
  assertTrue(PasswordRecoveryLink.parse("revenex://user@auth/reset-password?code=abcd1234") is Parsed.Failure)
  assertFalse(Parsed.Code("do-not-log-this").toString().contains("do-not-log-this"))
 }
 @Test fun failureMessagesNeverEchoTheLink() {
  val failure=PasswordRecoveryLink.parse("$base#access_token=SECRETVALUE") as Parsed.Failure
  assertFalse(failure.message.contains("SECRETVALUE"))
 }
 @Test fun passwordAndEmailChecks() {
  assertNotNull(PasswordPolicy.validate("short","short"))
  assertNotNull(PasswordPolicy.validate("longenough1","different1"))
  assertNull(PasswordPolicy.validate("longenough1","longenough1"))
  assertTrue(PasswordPolicy.validEmail(" a@b.co "))
  assertFalse(PasswordPolicy.validEmail("not-an-email"))
 }
}
