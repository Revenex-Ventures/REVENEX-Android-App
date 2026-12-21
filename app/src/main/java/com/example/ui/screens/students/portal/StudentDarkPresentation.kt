package com.example.ui.screens.students.portal

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.PanelHeroSummaryBanner
import com.example.ui.components.PanelSubPageHeader
import com.example.ui.components.PanelUrgencyTone
import com.example.ui.navigation.BottomNavItem
import com.example.ui.navigation.Screen
import com.example.ui.theme.*

/** Shared editorial header across Student Light & Dark secondary screens. */
@Composable internal fun StudentPageHeader(title: String, actions: @Composable RowScope.() -> Unit = {}) {
  val palette = panelPalette(LocalStudentDark.current)
  val headline = when (title) {
    "Learn" -> "Your next chapter."
    "Assignments" -> "A little focus. A big leap."
    "Attendance" -> "Showing up is a superpower."
    "Results" -> "Look how far you’ve come."
    "Timetable" -> "Your day, in rhythm."
    "Fees" -> "A clear view of your fees."
    "Invoice" -> "Every detail, in one place."
    "Library" -> "Stay curious."
    "Inbox" -> "Good to know."
    "Profile" -> "Uniquely you."
    "Settings" -> "Uniquely you."
    "Resources" -> "Good things to learn from."
    else -> title
  }
  if (!LocalStudentDark.current) {
    PanelSubPageHeader(
      title = title,
      palette = palette,
      overline = "Student",
      actions = actions
    )
    return
  }
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    PanelSubPageHeader(
      title = title,
      palette = palette,
      overline = "Student",
      actions = actions
    )
    if (headline != title) {
      Text(
        headline,
        style = MaterialTheme.typography.headlineSmall,
        fontFamily = PanelFontFamily,
        fontWeight = FontWeight.ExtraBold,
        color = palette.ink
      )
    }
  }
}

@Composable internal fun StudentDarkDock(items: List<BottomNavItem>, route: String?, navigate: (String) -> Unit) {
  com.example.ui.components.PortalDarkDock(
    items.map { item ->
      val you = item.route == Screen.OperationsHub.route
      com.example.ui.components.PortalDockDestination(
        item.route,
        if (you) "You" else item.label,
        if (you) Icons.Outlined.Person else item.unselectedIcon
      )
    },
    route,
    { target -> navigate(if (target == Screen.OperationsHub.route) Screen.Profile.route else target) },
    "student_dark_nav_"
  )
}

@Composable internal fun StudentDarkFeature(
  title: String,
  subtitle: String,
  tone: StudentTone,
  icon: ImageVector,
  onClick: (() -> Unit)? = null,
  eyebrow: String? = null,
  compact: Boolean = false
) {
  val palette = panelPalette(LocalStudentDark.current)
  val urgencyTone = when (tone) {
    StudentTone.ORANGE -> PanelUrgencyTone.YELLOW_PENDING
    StudentTone.MINT -> PanelUrgencyTone.MINT_CLEAR
    StudentTone.ERROR -> PanelUrgencyTone.CORAL_URGENT
    else -> PanelUrgencyTone.LAVENDER_INFO
  }
  PanelHeroSummaryBanner(
    overline = eyebrow ?: if (compact) "SUMMARY" else "STUDENT",
    value = title,
    subtitle = subtitle,
    icon = icon,
    tone = urgencyTone,
    palette = palette
  )
}

@Composable internal fun StudentDarkAccountSummary(name: String, context: String) {
  val palette = panelPalette(LocalStudentDark.current)
  PanelHeroSummaryBanner(
    overline = "YOUR ACCOUNT",
    value = name,
    subtitle = context,
    icon = Icons.Outlined.Person,
    tone = PanelUrgencyTone.LAVENDER_INFO,
    palette = palette
  )
}
