package com.example

import com.example.data.datasource.SupabaseDataSource
import com.example.data.model.UserRole
import java.io.File
import java.nio.ByteBuffer
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Explicitly enabled hosted adapter test. Credentials stay in the ignored operator fixture. */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HostedShowcaseAcceptanceTest {
  @Test fun parentReadsAdminWrittenRecordsThroughTheAndroidAdapter() = runBlocking {
    val fixturePath = System.getenv("REVENEX_HOSTED_FIXTURE")
    assumeTrue("Hosted fixture was not requested", !fixturePath.isNullOrBlank())
    val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
    // Robolectric does not run every merged AndroidX Startup provider automatically.
    for (name in listOf("io.github.jan.supabase.auth.SupabaseInitializer", "io.github.jan.supabase.storage.SupabaseInitializer")) {
      val initializer = Class.forName(name).getDeclaredConstructor().newInstance() as androidx.startup.Initializer<*>
      initializer.create(context)
    }
    val fixture = Json.parseToJsonElement(File(requireNotNull(fixturePath)).readText()).jsonObject
    val parent = fixture.getValue("users").jsonObject.getValue("parent").jsonObject
    val source = SupabaseDataSource()
    var stage = "authenticate"
    Dispatchers.setMain(Dispatchers.Default)
    try {
      withTimeout(150_000) {
        assertTrue(source.authenticate(parent.getValue("email").jsonPrimitive.content, parent.getValue("password").jsonPrimitive.content))
        assertEquals(UserRole.PARENT, source.getCurrentUserFlow().first().role)
        stage = "student read-back"
        val students = source.getStudentsFlow().first()
        assertEquals(1, students.size)
        assertEquals(fixture.getValue("studentId").jsonPrimitive.content, students.single().id)
        stage = "transport read-back"
        assertEquals("Synthetic Verification Route", source.childTransport(students.single().id)?.routeName)
        stage = "reconciliation"
        source.reconcileSchoolData()
        assertEquals(1, source.getStudentsFlow().first().size)
        stage = "logout"
        source.logout()
        assertTrue(source.getStudentsFlow().first().isEmpty())
        stage = "recovered Principal password and MFA gate"
        val principal = fixture.getValue("users").jsonObject["recoveryPrincipal"]?.jsonObject
          ?: fixture.getValue("users").jsonObject.getValue("principal").jsonObject
        assertFalse(source.authenticate(principal.getValue("email").jsonPrimitive.content, principal.getValue("password").jsonPrimitive.content))
        assertTrue(source.principalMfaPrompt.value != null)
        assertTrue(source.getStudentsFlow().first().isEmpty())
        stage = "recovered Principal authenticator challenge"
        val factor = principal.getValue("factorId").jsonPrimitive.content
        source.verifyPrincipalMfa(factor, authenticatorCode(principal.getValue("totpSecret").jsonPrimitive.content))
        assertEquals(UserRole.PRINCIPAL, source.getCurrentUserFlow().first().role)
        assertTrue(source.getStudentsFlow().first().any { it.id == fixture.getValue("studentId").jsonPrimitive.content })
        assertTrue(source.listAuthenticators().any { it.id == factor })
        stage = "Principal authenticator enrollment cancellation"
        val enrollment = source.beginAddAuthenticator()
        source.cancelAddAuthenticator(enrollment.factorId)
        assertFalse(source.listAuthenticators().any { it.id == enrollment.factorId })
        source.logout()
        assertTrue(source.getStudentsFlow().first().isEmpty())
      }
    } catch (failure: Throwable) {
      // Do not print SDK request objects, credentials, tokens or their exception causes.
      val frames = failure.stackTrace.take(4).joinToString { "${it.className}.${it.methodName}:${it.lineNumber}" }
      throw AssertionError("Hosted Android adapter failed during $stage (${failure.javaClass.simpleName}). ${source.syncState.value.message} Frames $frames")
    } finally {
      runCatching { source.logout() }
      Dispatchers.resetMain()
    }
  }

  private fun authenticatorCode(secret: String): String {
    val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
    var bits = 0
    var pending = 0
    val bytes = mutableListOf<Byte>()
    for (character in secret.uppercase().trimEnd('=')) {
      val value = alphabet.indexOf(character)
      require(value >= 0)
      pending = (pending shl 5) or value
      bits += 5
      if (bits >= 8) { bits -= 8; bytes.add((pending shr bits).toByte()) }
    }
    val mac = Mac.getInstance("HmacSHA1")
    mac.init(SecretKeySpec(bytes.toByteArray(), "HmacSHA1"))
    val digest = mac.doFinal(ByteBuffer.allocate(8).putLong(System.currentTimeMillis() / 30_000).array())
    val offset = digest.last().toInt() and 15
    val value = ByteBuffer.wrap(digest, offset, 4).int and 0x7fffffff
    return (value % 1_000_000).toString().padStart(6, '0')
  }
}
