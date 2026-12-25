package com.example.data.push

import android.content.Context
import com.example.BuildConfig
import com.example.data.datasource.SupabaseProvider
import com.google.firebase.messaging.FirebaseMessaging
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

enum class PushRegistrationStage {
  IDLE,
  SESSION_CHECK,
  TOKEN_FETCH,
  RPC_REGISTER,
  REGISTERED,
  RPC_UNREGISTER,
  UNREGISTERED,
}

data class PushRegistrationStatus(
  val stage: PushRegistrationStage = PushRegistrationStage.IDLE,
  val succeeded: Boolean = false,
  val errorCategory: String? = null,
  val errorCode: String? = null,
)

/**
 * Extracts only safe error categories/codes; never stores raw exception messages,
 * FCM tokens, JWTs, emails, or device identifiers.
 */
internal fun sanitizePushFailure(stage: PushRegistrationStage, error: Throwable): PushRegistrationStatus {
  val code = when {
    error is TimeoutCancellationException -> return PushRegistrationStatus(stage, false, "TIMEOUT", null)
    error is IOException -> return PushRegistrationStatus(stage, false, "NETWORK", error::class.simpleName?.take(40))
    else -> {
      val msg = error.message.orEmpty()
      listOf("42501", "22023", "23505", "PGRST202", "401", "403", "404", "500",
        "FIS_AUTH_ERROR", "MISSING_INSTANCEID_SERVICE", "SERVICE_NOT_AVAILABLE")
        .firstOrNull { msg.contains(it, ignoreCase = true) }
    }
  }
  val category = when (code) {
    "42501", "401", "403" -> "UNAUTHORIZED"
    "22023" -> "INVALID_ARGUMENT"
    "PGRST202", "404" -> "RPC_MISSING"
    "FIS_AUTH_ERROR", "MISSING_INSTANCEID_SERVICE", "SERVICE_NOT_AVAILABLE" -> "FIREBASE_UNAVAILABLE"
    else -> if (stage == PushRegistrationStage.TOKEN_FETCH) "FIREBASE_FAILED" else "RPC_FAILED"
  }
  return PushRegistrationStatus(
    stage = stage,
    succeeded = false,
    errorCategory = category,
    errorCode = code ?: error::class.simpleName?.take(40),
  )
}

// Registers this install with the shared push_devices table. Device push is opt-in at the
// account level: registration only runs for an authenticated Supabase session, and the
// database inbox stays the source of truth. Every failure is best-effort so a missing Play
// services or a network blip never blocks sign-in or sign-out.
object PushRegistrar {
  const val CHANNEL_ID = "revenex_default"
  private const val PREFS = "revenex_push"
  private const val DEVICE_KEY = "device_id"
  private const val TOKEN_KEY = "last_token"
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val mutableStatus = MutableStateFlow(PushRegistrationStatus())
  val status: StateFlow<PushRegistrationStatus> = mutableStatus.asStateFlow()

  @Volatile private var appContext: Context? = null

  fun init(context: Context) {
    appContext = context.applicationContext
  }

  fun deviceId(context: Context): String {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    return prefs.getString(DEVICE_KEY, null) ?: UUID.randomUUID().toString().also {
      prefs.edit().putString(DEVICE_KEY, it).apply()
    }
  }

  fun saveToken(context: Context, token: String) {
    if (token.isBlank()) return
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(TOKEN_KEY, token).apply()
  }

  fun lastToken(context: Context): String? =
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(TOKEN_KEY, null)

  fun registerAsync() {
    scope.launch { register() }
  }

  suspend fun register(): Boolean {
    val context = appContext ?: run {
      mutableStatus.value = PushRegistrationStatus(PushRegistrationStage.SESSION_CHECK, false, "NO_CONTEXT")
      return false
    }
    var currentStage = PushRegistrationStage.SESSION_CHECK
    val result = withTimeoutOrNull(15_000) {
      if (SupabaseProvider.client.auth.currentSessionOrNull() == null) {
        mutableStatus.value = PushRegistrationStatus(PushRegistrationStage.SESSION_CHECK, false, "NO_SESSION")
        return@withTimeoutOrNull false
      }
      currentStage = PushRegistrationStage.TOKEN_FETCH
      val token = try {
        FirebaseMessaging.getInstance().token.await()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        mutableStatus.value = sanitizePushFailure(PushRegistrationStage.TOKEN_FETCH, e)
        return@withTimeoutOrNull false
      }
      if (token.isBlank()) {
        mutableStatus.value = PushRegistrationStatus(PushRegistrationStage.TOKEN_FETCH, false, "BLANK_TOKEN")
        return@withTimeoutOrNull false
      }
      saveToken(context, token)
      currentStage = PushRegistrationStage.RPC_REGISTER
      try {
        SupabaseProvider.client.postgrest.rpc("register_push_device", buildJsonObject {
          put("p_device_id", deviceId(context))
          put("p_platform", "ANDROID")
          put("p_app", BuildConfig.APPLICATION_ID)
          put("p_token", token)
          put("p_label", "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}".trim().take(120))
        })
        mutableStatus.value = PushRegistrationStatus(PushRegistrationStage.REGISTERED, true)
        true
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        mutableStatus.value = sanitizePushFailure(PushRegistrationStage.RPC_REGISTER, e)
        false
      }
    }
    if (result == null) {
      mutableStatus.value = PushRegistrationStatus(currentStage, false, "TIMEOUT")
      return false
    }
    return result
  }

  suspend fun unregister(): Boolean {
    val context = appContext ?: return false
    val result = withTimeoutOrNull(5_000) {
      if (SupabaseProvider.client.auth.currentSessionOrNull() == null) return@withTimeoutOrNull false
      try {
        SupabaseProvider.client.postgrest.rpc("unregister_push_device", buildJsonObject {
          put("p_device_id", deviceId(context))
        })
        mutableStatus.value = PushRegistrationStatus(PushRegistrationStage.UNREGISTERED, true)
        true
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        mutableStatus.value = sanitizePushFailure(PushRegistrationStage.RPC_UNREGISTER, e)
        false
      }
    }
    if (result == null) {
      mutableStatus.value = PushRegistrationStatus(PushRegistrationStage.RPC_UNREGISTER, false, "TIMEOUT")
      return false
    }
    return result
  }
}
