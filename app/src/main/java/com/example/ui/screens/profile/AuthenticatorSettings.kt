package com.example.ui.screens.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.data.datasource.AuthenticatorChoice
import com.example.data.datasource.AuthenticatorEnrollment
import com.example.data.datasource.PrincipalMfaPrompt
import com.example.data.datasource.SupabaseDataSource
import com.example.ui.screens.auth.PrincipalMfaScreen
import com.example.ui.theme.Spacing
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AuthenticatorSettings(source: SupabaseDataSource, onBack: () -> Unit) {
  val scope = rememberCoroutineScope()
  var factors by remember { mutableStateOf<List<AuthenticatorChoice>?>(null) }
  var enrollment by remember { mutableStateOf<AuthenticatorEnrollment?>(null) }
  var removal by remember { mutableStateOf<AuthenticatorChoice?>(null) }
  var busy by remember { mutableStateOf(true) }
  var error by remember { mutableStateOf<String?>(null) }
  var status by remember { mutableStateOf<String?>(null) }

  suspend fun perform(failure: String, action: suspend () -> Unit) {
    busy = true
    error = null
    try {
      action()
    } catch (_: TimeoutCancellationException) {
      error = failure
    } catch (exception: CancellationException) {
      throw exception
    } catch (_: Exception) {
      error = failure
    } finally {
      busy = false
    }
  }

  suspend fun loadFactors() {
    perform("Could not read your authenticators. Check your connection or sign in again.") {
      factors = source.listAuthenticators()
    }
  }

  LaunchedEffect(source) { loadFactors() }
  val active = enrollment
  if (active != null) {
    LaunchedEffect(source, active) {
      try {
        awaitCancellation()
      } finally {
        withContext(NonCancellable) { source.cancelAddAuthenticator(active.factorId) }
      }
    }
    val prompt = remember(active) {
      PrincipalMfaPrompt(listOf(AuthenticatorChoice(active.factorId, "New authenticator")), active.setupKey, active.setupUri)
    }
    PrincipalMfaScreen(
      prompt, busy, error,
      onCancel = {
        error = null
        enrollment = null
        scope.launch {
          source.cancelAddAuthenticator(active.factorId)
          loadFactors()
        }
      },
      onVerify = { id, code ->
        scope.launch {
          perform("Verification could not be confirmed. Try a fresh code or reopen authenticators.") {
            source.confirmAddAuthenticator(id, code)
            enrollment = null
            status = "Authenticator verified."
            loadFactors()
          }
        }
      },
      verifyLabel = "Verify authenticator",
      cancelLabel = "Cancel setup",
    )
    return
  }

  BackHandler { if (!busy) onBack() }
  Scaffold(topBar = {
    TopAppBar(title = { Text("Authenticators") }, navigationIcon = {
      TextButton(onClick = onBack, enabled = !busy) { Text("Back") }
    })
  }) { padding ->
    Column(
      Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(Spacing.xl20),
      verticalArrangement = Arrangement.spacedBy(Spacing.lg16),
    ) {
      Text("Set up a second authenticator on a separate device so you can still sign in if you lose one.")
      status?.let { Text(it) }
      error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
      if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
      val listed = factors
      if (listed != null) {
        if (listed.isEmpty()) Text("No verified authenticators were found.")
        listed.forEach { factor ->
          ListItem(
            headlineContent = { Text(factor.label) },
            supportingContent = { Text("Verified") },
            trailingContent = {
              TextButton(onClick = { removal = factor }, enabled = !busy && listed.size > 1) {
                Text("Remove")
              }
            },
          )
        }
        if (listed.size == 1) Text("Verify a second authenticator before removing this one.")
        Button(
          onClick = {
            scope.launch {
              status = null
              perform("Could not start authenticator setup. Check your session and try again.") {
                enrollment = source.beginAddAuthenticator()
              }
            }
          },
          enabled = !busy,
        ) { Text("Add authenticator") }
      }
      if (error != null) TextButton(onClick = { scope.launch { loadFactors() } }, enabled = !busy) { Text("Refresh") }
    }
  }

  removal?.let { factor ->
    AlertDialog(
      onDismissRequest = { removal = null },
      title = { Text("Remove ${factor.label}?") },
      text = { Text("Use your other verified authenticator the next time you sign in.") },
      dismissButton = { TextButton(onClick = { removal = null }) { Text("Cancel") } },
      confirmButton = {
        TextButton(onClick = {
          removal = null
          scope.launch {
            status = null
            perform("Removal could not be confirmed. Refresh the list before trying again.") {
              source.removeAuthenticator(factor.id)
              factors = factors?.filterNot { it.id == factor.id }
              status = "Authenticator removed."
              loadFactors()
            }
          }
        }) { Text("Remove authenticator") }
      },
    )
  }
}
