package com.example.ui.screens.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.datasource.PrincipalMfaPrompt
import com.example.data.datasource.isAuthenticatorCode
import com.example.ui.theme.Spacing
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlin.math.floor

@Composable
internal fun PrincipalMfaScreen(
  prompt: PrincipalMfaPrompt,
  busy: Boolean,
  error: String?,
  onCancel: () -> Unit,
  onVerify: (String, String) -> Unit,
  verifyLabel: String = "Verify and continue",
  cancelLabel: String = "Cancel sign-in",
) {
  var factor by remember(prompt) { mutableStateOf(prompt.factors.first().id) }
  var code by remember(prompt) { mutableStateOf("") }
  var showKey by remember(prompt) { mutableStateOf(false) }
  val window = LocalContext.current.findActivity()?.window
  DisposableEffect(window) {
    val secure = WindowManager.LayoutParams.FLAG_SECURE
    val alreadySecure = window?.let { it.attributes.flags and secure == secure } ?: true
    if (!alreadySecure) window?.addFlags(secure)
    onDispose { if (!alreadySecure) window?.clearFlags(secure) }
  }
  BackHandler { if (!busy) onCancel() }

  Surface(Modifier.fillMaxSize()) {
    Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding(), contentAlignment = Alignment.TopCenter) {
      Column(
        Modifier.widthIn(max = 460.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(Spacing.xl20),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg16),
      ) {
        Text(
          if (prompt.setupKey != null) "Set up your authenticator" else "Verify your authenticator",
          style = MaterialTheme.typography.headlineSmall,
        )
        if (prompt.setupKey != null) {
          Text("Scan this QR code with an authenticator app, or enter the setup key manually on the same device.")
          prompt.setupUri?.let { uri -> AuthenticatorQr(uri, Modifier.align(Alignment.CenterHorizontally)) }
          TextButton(onClick = { showKey = !showKey }) {
            Text(if (showKey) "Hide setup key" else "Show setup key")
          }
          if (showKey) Text(prompt.setupKey, fontFamily = FontFamily.Monospace)
        }
        if (prompt.setupKey == null) {
          Text("If you lost your authenticator, use a verified backup or contact your school's recovery team.")
        }
        if (prompt.factors.size > 1) {
          Text("Choose an authenticator")
          prompt.factors.forEach { option ->
            Row(verticalAlignment = Alignment.CenterVertically) {
              RadioButton(selected = factor == option.id, onClick = { factor = option.id; code = "" }, enabled = !busy)
              Text(option.label)
            }
          }
        }
        OutlinedTextField(
          value = code,
          onValueChange = { code = it.filter { digit -> digit in '0'..'9' }.take(6) },
          label = { Text("Six-digit code") },
          singleLine = true,
          enabled = !busy,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
          visualTransformation = PasswordVisualTransformation(),
          modifier = Modifier.fillMaxWidth(),
        )
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(
          enabled = !busy && isAuthenticatorCode(code),
          modifier = Modifier.fillMaxWidth(),
          onClick = { val submitted = code; code = ""; onVerify(factor, submitted) },
        ) { Text(if (busy) "Verifying…" else verifyLabel) }
        TextButton(onClick = onCancel, enabled = !busy) { Text(cancelLabel) }
      }
    }
  }
}

@Composable
private fun AuthenticatorQr(uri: String, modifier: Modifier) {
  val matrix = remember(uri) { runCatching { QRCodeWriter().encode(uri, BarcodeFormat.QR_CODE, 1, 1) }.getOrNull() }
  if (matrix == null) return
  Canvas(modifier.size(220.dp).background(Color.White).semantics { contentDescription = "Authenticator enrollment QR code" }) {
    val unit = floor(size.minDimension / matrix.width)
    val inset = (size.width - matrix.width * unit) / 2
    for (y in 0 until matrix.height) for (x in 0 until matrix.width) {
      if (matrix[x, y]) drawRect(Color.Black, Offset(inset + x * unit, inset + y * unit), Size(unit, unit))
    }
  }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}
