package com.example.data.datasource

import io.github.jan.supabase.auth.SignOutScope
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.net.URI

/**
 * Password recovery link contract (PROPOSED, pending Admin Dashboard approval and Supabase
 * redirect allow-list registration; see docs/ANDROID_SHARED_ERP_READINESS.md).
 *
 * Only the PKCE `code` is accepted. Links carrying tokens in the URL fragment are rejected so
 * access/refresh tokens are never read from, or logged from, a link.
 */
object PasswordRecoveryLink {
  const val SCHEME = "revenex"
  const val HOST = "auth"
  const val PATH = "/reset-password"
  const val REDIRECT_URL = "$SCHEME://$HOST$PATH"
  /** Production web callback so recovery emails always land on the unified 3-screen reset flow. */
  const val WEB_RECOVERY_URL = "https://erp-admin-panel-tawny.vercel.app/auth/account"
  const val INVALID_LINK = "This reset link is invalid or has expired. Request a new one."

  sealed interface Parsed {
    data class Code(val code: String) : Parsed {
      override fun toString() = "Code(redacted)"
    }
    data class Failure(val message: String) : Parsed
  }

  /** Returns null when [raw] is not addressed to the recovery route at all. */
  fun parse(raw: String?): Parsed? {
    if (raw == null || raw.length > 2048) return null
    val uri = runCatching { URI(raw) }.getOrNull() ?: return null
    if (uri.scheme != SCHEME || uri.host != HOST || uri.path != PATH) return null
    if (uri.rawAuthority != HOST || uri.rawFragment != null) return Parsed.Failure(INVALID_LINK)
    val params = uri.rawQuery.orEmpty().split('&')
    val code = params.singleOrNull()?.removePrefix("code=")
      ?.takeIf { params[0].startsWith("code=") }.orEmpty()
    val valid = code.length in 8..512 && code.all { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' || it == '-' || it == '_' }
    return if (valid) Parsed.Code(code) else Parsed.Failure(INVALID_LINK)
  }
}

object PasswordPolicy {
  /** Client-side convenience only. The Supabase Auth project policy is authoritative. */
  const val MIN_LENGTH = 8
  fun validate(password: String, confirmation: String): String? = when {
    password.length < MIN_LENGTH -> "Use at least $MIN_LENGTH characters."
    password != confirmation -> "The two passwords do not match."
    else -> null
  }
  fun validEmail(email: String) = email.trim().let { it.length in 5..254 && Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(it) }
}

sealed interface RecoveryState {
  data object Idle : RecoveryState
  data object Verifying : RecoveryState
  data object NewPassword : RecoveryState
  data object Updated : RecoveryState
  data class LinkProblem(val message: String) : RecoveryState
}

/**
 * Supabase Auth is the only credential store. This object never sees a stored password and
 * never touches school data: the recovery session is discarded locally after the update, so
 * the user must sign in normally afterwards.
 */
object PasswordRecovery {
  private val mutableState = MutableStateFlow<RecoveryState>(RecoveryState.Idle)
  val state: StateFlow<RecoveryState> = mutableState.asStateFlow()
  private val lock = Mutex()
  private var accountId: String? = null

  /** Sends the recovery email. Supabase answers the same way for unknown addresses. */
  suspend fun requestEmail(email: String) {
    require(PasswordPolicy.validEmail(email)) { "Enter the email address registered with your school account." }
    SupabaseProvider.configuration.validate()
    try {
      withTimeout(15_000) { SupabaseProvider.recoveryClient.auth.resetPasswordForEmail(email.trim(), PasswordRecoveryLink.WEB_RECOVERY_URL) }
    } catch (_: TimeoutCancellationException) {
      error("The reset email could not be requested. Check your connection and try again shortly.")
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      throw IllegalStateException("The reset email could not be requested. Check your connection and try again shortly.")
    }
  }

  /**
   * [schoolSessionActive] must be true when a school session is open; a recovery link must not
   * replace that session's credential, so the link is refused until the user signs out.
   */
  fun onLink(raw: String?, scope: CoroutineScope, schoolSessionActive: () -> Boolean): Boolean {
    val parsed = PasswordRecoveryLink.parse(raw) ?: return false
    if (mutableState.value == RecoveryState.Verifying || mutableState.value == RecoveryState.NewPassword) return true
    if (schoolSessionActive()) {
      mutableState.value = RecoveryState.LinkProblem("Sign out of your school account, then open the reset link again.")
      return true
    }
    when (parsed) {
      is PasswordRecoveryLink.Parsed.Failure -> mutableState.value = RecoveryState.LinkProblem(parsed.message)
      is PasswordRecoveryLink.Parsed.Code -> {
        mutableState.value = RecoveryState.Verifying
        scope.launch {
          lock.withLock {
            var verified = false
            try {
              val auth = SupabaseProvider.recoveryClient.auth
              check(!schoolSessionActive())
              withTimeout(15_000) { auth.exchangeCodeForSession(parsed.code) }
              check(!schoolSessionActive())
              accountId = requireNotNull(auth.currentUserOrNull()).id
              mutableState.value = RecoveryState.NewPassword
              verified = true
            } catch (_: TimeoutCancellationException) {
              mutableState.value = RecoveryState.LinkProblem(PasswordRecoveryLink.INVALID_LINK)
            } catch (e: CancellationException) {
              mutableState.value = RecoveryState.Idle
              throw e
            } catch (_: Exception) {
              mutableState.value = RecoveryState.LinkProblem(PasswordRecoveryLink.INVALID_LINK)
            } finally {
              if (!verified) discardSession()
            }
          }
        }
      }
    }
    return true
  }

  suspend fun updatePassword(password: String, confirmation: String) = lock.withLock {
    PasswordPolicy.validate(password, confirmation)?.let { throw IllegalArgumentException(it) }
    check(mutableState.value == RecoveryState.NewPassword) { PasswordRecoveryLink.INVALID_LINK }
    try {
      val auth = SupabaseProvider.recoveryClient.auth
      check(accountId != null && auth.currentUserOrNull()?.id == accountId)
      withTimeout(15_000) { auth.updateUser { this.password = password } }
    } catch (_: TimeoutCancellationException) {
      error("The password update was not confirmed. Check your connection before retrying.")
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      error("The password was not updated. It may not meet the school password rules, or the link expired.")
    }
    discardSession()
    mutableState.value = RecoveryState.Updated
  }

  /** Only the isolated recovery credential is discarded, even if a school session is open. */
  suspend fun finish() = lock.withLock {
    if (accountId != null) discardSession()
    mutableState.value = RecoveryState.Idle
  }

  private suspend fun discardSession() = withContext(NonCancellable) {
    accountId = null
    runCatching { withTimeout(5_000) { SupabaseProvider.recoveryClient.auth.signOut(SignOutScope.LOCAL) } }
    runCatching { SupabaseProvider.recoveryClient.auth.clearSession() }
    Unit
  }
}
