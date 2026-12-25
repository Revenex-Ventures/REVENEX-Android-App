package com.example.ui.screens.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import com.example.data.datasource.PasswordPolicy
import com.example.data.datasource.PasswordRecovery
import com.example.data.datasource.RecoveryState
import com.example.ui.components.RevenexBrand
import com.example.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
private fun RecoveryFrame(title: String, body: String, content: @Composable ColumnScope.() -> Unit) {
  Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding(), contentAlignment = Alignment.TopCenter) {
      Column(Modifier.widthIn(max = EntryTokens.formWidth).fillMaxWidth().verticalScroll(rememberScrollState()).padding(Spacing.xl20),
        verticalArrangement = Arrangement.spacedBy(Spacing.xl24)) {
        RevenexBrand(Modifier.align(Alignment.CenterHorizontally).padding(top = Spacing.sm8), stacked = true)
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm8)) {
          Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
          Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        content()
      }
    }
  }
}

@Composable
private fun ErrorText(message: String?) {
  message?.let {
    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(Radius.sm)) {
      Text(it, Modifier.padding(Spacing.md12), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
    }
  }
}

/** Forgot Password, then Email sent confirmation. Reachable from the school sign-in form. */
@Composable
fun ForgotPasswordScreen(initialEmail: String, onBack: () -> Unit) {
  var email by rememberSaveable { mutableStateOf(initialEmail) }
  var sent by rememberSaveable { mutableStateOf(false) }
  var busy by remember { mutableStateOf(false) }
  var error by remember { mutableStateOf<String?>(null) }
  val scope = rememberCoroutineScope()
  BackHandler(!busy) { onBack() }
  val submit: () -> Unit = {
    if (!busy && PasswordPolicy.validEmail(email)) {
      busy = true; error = null
      scope.launch {
        try { PasswordRecovery.requestEmail(email); sent = true }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { error = e.message }
        finally { busy = false }
      }
    }
  }
  if (sent) {
    RecoveryFrame("Check your email", "If an account exists for ${email.trim()}, a reset link has been sent. Open it on this device. The link expires, so request a new one if it stops working.") {
      Icon(Icons.Default.MarkEmailRead, null, Modifier.size(48.dp).align(Alignment.CenterHorizontally), tint = MaterialTheme.colorScheme.primary)
      Button(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = Spacing.xxxl48).testTag("recovery_back_to_sign_in"), shape = RoundedCornerShape(Radius.input)) { Text("Back to sign in") }
      TextButton(onClick = { sent = false }, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Use a different email") }
    }
  } else {
    RecoveryFrame("Forgot password?", "Enter the email address registered with your school account. We will send a secure link to reset your password.") {
      OutlinedTextField(email, { email = it; error = null }, Modifier.fillMaxWidth().testTag("recovery_email"), label = { Text("Email") }, singleLine = true, enabled = !busy,
        leadingIcon = { Icon(Icons.Default.AlternateEmail, null) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { submit() }),
        shape = RoundedCornerShape(Radius.input))
      ErrorText(error)
      Button(onClick = submit, enabled = !busy && PasswordPolicy.validEmail(email), modifier = Modifier.fillMaxWidth().heightIn(min = Spacing.xxxl48).testTag("recovery_send"), shape = RoundedCornerShape(Radius.input)) {
        if (busy) { CircularProgressIndicator(Modifier.size(Spacing.xl20), strokeWidth = 2.dp); Spacer(Modifier.width(Spacing.sm8)) }
        Text(if (busy) "Sending…" else "Send reset link")
      }
      TextButton(onClick = onBack, enabled = !busy, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Back to sign in") }
    }
  }
}

/** Link handling, new password + confirmation, and updated confirmation. Shown over the app. */
@Composable
fun PasswordRecoveryHost(state: RecoveryState) {
  if (state is RecoveryState.Idle) return
  val scope = rememberCoroutineScope()
  val close: () -> Unit = { scope.launch { PasswordRecovery.finish() } }
  when (state) {
    RecoveryState.Verifying -> RecoveryFrame("Checking your link", "One moment while we verify the reset link.") {
      CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
    }
    is RecoveryState.LinkProblem -> RecoveryFrame("Reset link problem", state.message) {
      Button(onClick = close, modifier = Modifier.fillMaxWidth().heightIn(min = Spacing.xxxl48).testTag("recovery_link_close"), shape = RoundedCornerShape(Radius.input)) { Text("Back to sign in") }
    }
    RecoveryState.NewPassword -> NewPasswordForm(onCancel = close)
    RecoveryState.Updated -> RecoveryFrame("Password updated", "Your password was changed. Sign in with your new password.") {
      Icon(Icons.Default.CheckCircle, null, Modifier.size(48.dp).align(Alignment.CenterHorizontally), tint = MaterialTheme.colorScheme.primary)
      Button(onClick = close, modifier = Modifier.fillMaxWidth().heightIn(min = Spacing.xxxl48).testTag("recovery_done"), shape = RoundedCornerShape(Radius.input)) { Text("Continue to sign in") }
    }
    RecoveryState.Idle -> Unit
  }
}

@Composable
private fun NewPasswordForm(onCancel: () -> Unit) {
  // Passwords are never saved across recreation.
  var password by remember { mutableStateOf("") }
  var confirm by remember { mutableStateOf("") }
  var visible by remember { mutableStateOf(false) }
  var busy by remember { mutableStateOf(false) }
  var error by remember { mutableStateOf<String?>(null) }
  val scope = rememberCoroutineScope()
  BackHandler(!busy) { onCancel() }
  val problem = PasswordPolicy.validate(password, confirm)
  val submit: () -> Unit = {
    if (!busy && problem == null) {
      busy = true; error = null
      scope.launch {
        try { PasswordRecovery.updatePassword(password, confirm); password = ""; confirm = "" }
        catch (e: CancellationException) { throw e }
        catch (e: Exception) { error = e.message }
        finally { busy = false }
      }
    }
  }
  RecoveryFrame("Set a new password", "Choose a password of at least ${PasswordPolicy.MIN_LENGTH} characters that you do not use elsewhere.") {
    val transform = if (visible) VisualTransformation.None else PasswordVisualTransformation()
    OutlinedTextField(password, { password = it; error = null }, Modifier.fillMaxWidth().testTag("new_password"), label = { Text("New password") }, singleLine = true, enabled = !busy,
      visualTransformation = transform, leadingIcon = { Icon(Icons.Default.Lock, null) },
      trailingIcon = { IconButton(onClick = { visible = !visible }, enabled = !busy) { Icon(if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility, if (visible) "Hide password" else "Show password") } },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next), shape = RoundedCornerShape(Radius.input))
    OutlinedTextField(confirm, { confirm = it; error = null }, Modifier.fillMaxWidth().testTag("confirm_password"), label = { Text("Confirm password") }, singleLine = true, enabled = !busy,
      visualTransformation = transform, leadingIcon = { Icon(Icons.Default.Lock, null) },
      isError = confirm.isNotEmpty() && password != confirm, supportingText = { if (confirm.isNotEmpty() && password != confirm) Text("The two passwords do not match.") },
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { submit() }),
      shape = RoundedCornerShape(Radius.input))
    ErrorText(error)
    Button(onClick = submit, enabled = !busy && problem == null, modifier = Modifier.fillMaxWidth().heightIn(min = Spacing.xxxl48).testTag("update_password"), shape = RoundedCornerShape(Radius.input)) {
      if (busy) { CircularProgressIndicator(Modifier.size(Spacing.xl20), strokeWidth = 2.dp); Spacer(Modifier.width(Spacing.sm8)) }
      Text(if (busy) "Updating…" else "Update password")
    }
    TextButton(onClick = onCancel, enabled = !busy, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Cancel") }
  }
}
