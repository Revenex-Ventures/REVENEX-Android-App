package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
// Functional colour only.
//
// Everything brand-facing lives in PanelPalette.kt: one palette, one meaning per
// colour, used by every role. What stays here is status, because a success or a
// danger tone is a function of the data and not a part of the brand.
// ============================================================================

val StatusSuccessBg = Color(0xFFEAF7F0)
val StatusSuccessText = Color(0xFF14543A)
val StatusWarningBg = Color(0xFFFFF4CF)
val StatusWarningText = Color(0xFF7A5A00)
val StatusDangerBg = Color(0xFFFFF1EC)
val StatusDangerText = Color(0xFF8C3418)
val StatusNeutralBg = Color(0xFFF4EDE2)
val StatusNeutralText = Color(0xFF6B6154)
val StatusInfoBg = Color(0xFFFFF3E4)
val StatusInfoText = Color(0xFF6B6154)

// Aliases the rest of the app reads.
val StatusSuccess = StatusSuccessText
val StatusSuccessContainer = StatusSuccessBg
val StatusWarning = StatusWarningText
val StatusWarningContainer = StatusWarningBg
val StatusError = StatusDangerText
val StatusErrorContainer = StatusDangerBg
val StatusErrorText = StatusDangerText
val StatusInfo = StatusInfoText
val StatusInfoContainer = StatusInfoBg
