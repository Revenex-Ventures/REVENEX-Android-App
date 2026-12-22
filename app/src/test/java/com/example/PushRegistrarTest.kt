package com.example

import com.example.data.push.PushRegistrationStage
import com.example.data.push.sanitizePushFailure
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PushRegistrarTest {
  @Test fun sanitizePushFailureNeverLeaksTokensOrMessages() {
    val secretToken = "fcm_secret_token_abc123_xyz"
    val email = "principal@revenex.demo"
    val err = IllegalStateException("42501 permission denied for token=$secretToken user=$email")
    val status = sanitizePushFailure(PushRegistrationStage.RPC_REGISTER, err)
    assertFalse(status.succeeded)
    assertEquals(PushRegistrationStage.RPC_REGISTER, status.stage)
    assertEquals("UNAUTHORIZED", status.errorCategory)
    assertEquals("42501", status.errorCode)
    assertFalse(status.toString().contains(secretToken))
    assertFalse(status.toString().contains(email))
  }

  @Test fun sanitizePushFailureMapsKnownSqlAndFirebaseCodes() {
    assertEquals(
      "INVALID_ARGUMENT",
      sanitizePushFailure(PushRegistrationStage.RPC_REGISTER, RuntimeException("22023 Unknown push platform")).errorCategory,
    )
    assertEquals(
      "RPC_MISSING",
      sanitizePushFailure(PushRegistrationStage.RPC_REGISTER, RuntimeException("PGRST202 Could not find function")).errorCategory,
    )
    assertEquals(
      "FIREBASE_UNAVAILABLE",
      sanitizePushFailure(PushRegistrationStage.TOKEN_FETCH, RuntimeException("FIS_AUTH_ERROR")).errorCategory,
    )
    val net = sanitizePushFailure(PushRegistrationStage.RPC_REGISTER, IOException("https://secret-host/path"))
    assertEquals("NETWORK", net.errorCategory)
    assertEquals("IOException", net.errorCode)
    assertTrue(net.errorCode?.contains("secret-host") != true)
  }

  @Test fun sanitizePushFailureFallsBackToStageCategoryWithoutRawText() {
    val tokenFetch = sanitizePushFailure(PushRegistrationStage.TOKEN_FETCH, IllegalArgumentException("raw-secret-msg"))
    assertEquals("FIREBASE_FAILED", tokenFetch.errorCategory)
    assertEquals("IllegalArgumentException", tokenFetch.errorCode)
    assertFalse(tokenFetch.toString().contains("raw-secret-msg"))

    val rpcFail = sanitizePushFailure(PushRegistrationStage.RPC_UNREGISTER, IllegalStateException("other-secret"))
    assertEquals("RPC_FAILED", rpcFail.errorCategory)
    assertEquals("IllegalStateException", rpcFail.errorCode)
    assertNull(sanitizePushFailure(PushRegistrationStage.RPC_REGISTER, IOException()).errorCode?.let { if (it == "IOException") null else it })
  }
}
