package com.example.ui.screens.students.portal

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.example.data.model.UserRole
import com.example.ui.components.PanelLiquidNavBar
import com.example.ui.components.PanelNavEntry
import com.example.ui.navigation.NavConfig
import com.example.ui.navigation.Screen
import com.example.ui.theme.panelPalette

/**
 * Contextual secondary shortcuts relevant to the current Student screen,
 * appended smoothly inside the scrollable floating bar.
 */
private fun contextualStudentNavEntries(currentRoute: String?): List<PanelNavEntry> {
  val exams = PanelNavEntry(Screen.Exams.route, "Exams", Icons.Outlined.EditNote, false)
  val notices = PanelNavEntry(Screen.Notices.route, "Notices", Icons.Outlined.Notifications, false)
  val assignments = PanelNavEntry(Screen.Homework.route, "Tasks", StudentIcons.Clipboard, false)
  val results = PanelNavEntry(Screen.ReportCard.route, "Results", StudentIcons.Results, false)
  val attendance = PanelNavEntry(Screen.Attendance.route, "Attend", StudentIcons.Calendar, false)
  val fees = PanelNavEntry(Screen.Fees.route, "Fees", StudentIcons.Wallet, false)
  val library = PanelNavEntry(Screen.Library.route, "Library", StudentIcons.Book, false)
  val resources = PanelNavEntry(Screen.StudyMaterial.route, "Notes", Icons.Outlined.FolderOpen, false)
  return when (currentRoute) {
    Screen.Dashboard.route -> listOf(assignments, exams, notices, results, attendance, fees, library, resources)
    Screen.StudentLearn.route, Screen.Homework.route, Screen.StudentAssignment.route,
    Screen.ReportCard.route, Screen.StudentReport.route, Screen.Exams.route,
    Screen.Library.route, Screen.StudyMaterial.route -> listOf(assignments, results, exams, library, resources, attendance)
    Screen.Timetable.route, Screen.Attendance.route -> listOf(attendance, exams, assignments, notices)
    Screen.Notifications.route, Screen.Notices.route, Screen.StudentNotice.route -> listOf(notices, fees, assignments, exams)
    else -> listOf(fees, library, resources, results, attendance, notices)
  }
}

/**
 * Floating dark ink navbar with a true-cutout liquid concave cradle notch that
 * glides smoothly under the active yellow circle, powered by shared [PanelLiquidNavBar].
 */
@Composable
fun StudentFloatingNavbar(
  selectedPrimaryRoute: String?,
  currentScreenRoute: String? = selectedPrimaryRoute,
  dark: Boolean,
  navigate: (String) -> Unit
) {
  val palette = panelPalette(dark)
  val prefix = if (dark) "student_dark_nav_" else "student_light_nav_"
  val primaryEntries = remember {
    NavConfig.getBottomNavItems(UserRole.STUDENT).map { item ->
      val isYou = item.route == Screen.OperationsHub.route
      PanelNavEntry(
        route = item.route,
        label = if (isYou) "You" else item.label,
        icon = if (isYou) Icons.Outlined.Person else item.unselectedIcon,
        isPrimary = true,
        targetRoute = if (isYou) Screen.Profile.route else item.route
      )
    }
  }
  val contextualEntries = remember(currentScreenRoute) { contextualStudentNavEntries(currentScreenRoute) }

  PanelLiquidNavBar(
    primaryEntries = primaryEntries,
    contextualEntries = contextualEntries,
    selectedPrimaryRoute = selectedPrimaryRoute,
    currentScreenRoute = currentScreenRoute,
    palette = palette,
    primaryTagPrefix = prefix,
    contextualTagPrefix = "student_ctx_nav_",
    barTestTag = "student_floating_navbar",
    navigate = navigate
  )
}
