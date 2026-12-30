package com.example.ui.screens.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.datasource.DataMode
import com.example.data.model.UserRole
import com.example.data.repository.ErpDataRepository
import com.example.ui.components.*
import com.example.ui.navigation.Screen
import com.example.ui.theme.*

@Composable
fun ProfileScreen(repository: ErpDataRepository, onBack: () -> Unit, onNavigateTo: (String) -> Unit) {
  val user by repository.currentUser.collectAsState()
  val locked by repository.isAppLockEnabled.collectAsState()
  val students by repository.students.collectAsState()
  val assignments by repository.assignments.collectAsState()
  val invoices by repository.invoices.collectAsState()
  val notifications by repository.notifications.collectAsState()
  val cloud = repository.dataMode.collectAsState().value == DataMode.SUPABASE_DEMO
  val session = if (cloud && user.id.isNotBlank()) runCatching { repository.supabaseDataSource.sessionId() }.getOrDefault("Not loaded") else "Local sample session"
  val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
  val palette = when (user.role) {
    UserRole.TEACHER -> teacherPanelPalette(dark)
    UserRole.PRINCIPAL -> principalPanelPalette(dark)
    UserRole.PARENT -> parentPanelPalette(dark)
    else -> panelPalette(dark)
  }

  var details by remember { mutableStateOf(false) }
  var help by remember { mutableStateOf(false) }
  var security by remember(user.id) { mutableStateOf(false) }
  var manageAuthenticators by remember(user.id, cloud) { mutableStateOf(false) }
  val canManageAuthenticators = cloud && !com.example.data.datasource.SupabaseProvider.configuration.localAcceptance && user.role == UserRole.PRINCIPAL && user.id.isNotBlank()
  if (canManageAuthenticators && manageAuthenticators) {
    AuthenticatorSettings(repository.supabaseDataSource, onBack = { manageAuthenticators = false })
    return
  }

  // Role-matched banner styling for Parent / Teacher / Student settings view
  val (bannerStart, bannerEnd, orb, accent) = when (user.role) {
    UserRole.TEACHER -> listOf(
      if (dark) Color(0xFF2B1424) else Color(0xFF4A2340),
      if (dark) Color(0xFF4A253F) else Color(0xFF7D3D6B),
      Color(0xFFF7BBD4),
      if (dark) Color(0xFFC468A3) else Color(0xFF7A3566)
    )
    UserRole.PARENT -> listOf(
      if (dark) Color(0xFF143627) else Color(0xFF1E704D),
      if (dark) Color(0xFF225740) else Color(0xFF3DA678),
      Color(0xFFD2F7E5),
      if (dark) Color(0xFF4EC28D) else Color(0xFF1E7A54)
    )
    else -> listOf(
      if (dark) Color(0xFF2B1F54) else Color(0xFF6B4EBA),
      if (dark) Color(0xFF423278) else Color(0xFF9477E8),
      Color(0xFFEBC3FF),
      if (dark) Color(0xFF8C6CEB) else Color(0xFF7B52DE)
    )
  }

  val linkedChild = if (user.role == UserRole.PARENT) {
    students.firstOrNull {
      it.id == user.associatedStudentId || it.id in user.associatedChildNames ||
        (user.phone.isNotBlank() && it.parentPhone.filter(Char::isDigit).takeLast(10) == user.phone.filter(Char::isDigit).takeLast(10))
    } ?: students.firstOrNull()
  } else null

  val childWork = linkedChild?.let { c ->
    assignments.filter { it.classGrade == c.classGrade && it.division == c.division }
  }.orEmpty()
  val childWorkPct = if (childWork.isNotEmpty()) ((childWork.count { it.isCompletedByStudent } * 100) / childWork.size).coerceIn(0, 100) else 0
  val childInvoices = linkedChild?.let { c -> invoices.filter { it.studentId == c.id } }.orEmpty()
  val childPaid = childInvoices.sumOf { it.paidAmount }
  val childTotal = childInvoices.sumOf { it.totalAmount }
  val feePct = if (childTotal > 0L) ((childPaid * 100L) / childTotal).toInt().coerceIn(0, 100) else 0

  val focusItems = if (linkedChild != null) {
    listOf(
      ProfileFocusItem(
        title = linkedChild.name,
        pill = "Class ${linkedChild.fullClass}",
        status = "${linkedChild.attendancePercent.toInt()}% attendance",
        icon = Icons.Outlined.School,
        wash = palette.mintWash,
        tint = palette.onMint,
        onClick = { onNavigateTo(Screen.StudentDetail.createRoute(linkedChild.id)) }
      ),
      ProfileFocusItem(
        title = "Homework",
        pill = "${childWork.count { !it.isCompletedByStudent }} due",
        status = "view tasks",
        icon = Icons.Outlined.Assignment,
        wash = palette.lavenderWash,
        tint = palette.onLavender,
        onClick = { onNavigateTo(Screen.Homework.route) }
      ),
      ProfileFocusItem(
        title = "School Fees",
        pill = if (childInvoices.any { it.pendingAmount > 0L }) "due open" else "all paid",
        status = "view invoices",
        icon = Icons.Outlined.AccountBalanceWallet,
        wash = palette.coralWash,
        tint = palette.onCoral,
        onClick = { onNavigateTo(Screen.Fees.route) }
      )
    )
  } else {
    listOf(
      ProfileFocusItem(
        title = "Notifications",
        pill = "${notifications.count { !it.isRead }} unread",
        status = "school inbox",
        icon = Icons.Outlined.Notifications,
        wash = palette.lavenderWash,
        tint = palette.onLavender,
        onClick = { onNavigateTo(Screen.Notifications.route) }
      ),
      ProfileFocusItem(
        title = "Documents",
        pill = "resources",
        status = "open folder",
        icon = Icons.Outlined.Folder,
        wash = palette.yellowWash,
        tint = palette.onYellow,
        onClick = { onNavigateTo(Screen.StudyMaterial.route) }
      )
    )
  }

  val rings = if (linkedChild != null) {
    listOf(
      ProfileProgressRing("Attendance", linkedChild.attendancePercent.toInt(), "${linkedChild.attendancePercent.toInt()}%", if (dark) Color(0xFF8FE6B2) else Color(0xFF3CC464)),
      ProfileProgressRing("Homework", childWorkPct, if (childWork.isEmpty()) "—" else "$childWorkPct%", if (dark) Color(0xFFB39DFF) else Color(0xFF8348E0), isEmpty = childWork.isEmpty()),
      ProfileProgressRing("Fees", feePct, if (childTotal == 0L) "—" else "$feePct%", if (dark) Color(0xFFFFB299) else Color(0xFFE06342), isEmpty = childTotal == 0L)
    )
  } else emptyList()

  val noteItems = notifications.take(5).map { n ->
    ProfileNoteItem(
      date = n.timestamp,
      title = n.title,
      snippet = n.message,
      icon = Icons.Outlined.Campaign,
      badgeBg = palette.lavenderWash,
      badgeTint = palette.onLavender,
      onClick = { onNavigateTo(Screen.Notifications.route) }
    )
  }

  PanelProfileScaffold(
    name = user.name,
    badgePrimary = schoolRoleLabel(user.role),
    badgePrimaryIcon = if (user.role == UserRole.PARENT) Icons.Outlined.FamilyRestroom else Icons.Outlined.Person,
    badgeSecondary = if (cloud) "Verified" else "Local Demo",
    bannerStart = bannerStart,
    bannerEnd = bannerEnd,
    orbColor = orb,
    accentColor = accent,
    onAccent = Color.White,
    palette = palette,
    focusTitle = if (linkedChild != null) "Family Overview" else "Quick Access",
    focusItems = focusItems,
    progressTitle = "Progress",
    progressTag = "this session",
    rings = rings,
    notesTitle = "Updates",
    notes = noteItems,
    modifier = Modifier.testTag("profile_screen_list"),
    onBack = onBack,
    onEdit = { details = true },
    onNotesSeeAll = { onNavigateTo(Screen.Notifications.route) }
  ) {
    PanelSettingRowCard("Notifications", Icons.Outlined.Notifications, palette.lavenderWash, palette.onLavender, palette, value = "Your school inbox") { onNavigateTo(Screen.Notifications.route) }
    PanelSettingRowCard("Documents", Icons.Outlined.Folder, palette.yellowWash, palette.onYellow, palette, value = "Notes and shared resources") { onNavigateTo(Screen.StudyMaterial.route) }
    PanelSettingRowCard("Help", Icons.Outlined.HelpOutline, palette.mintWash, palette.onMint, palette, value = "School access and support") { help = true }

    PanelInfoCard(palette) {
      Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Appearance", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold, color = palette.ink)
        val appearance = LocalAppearance.current
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
          Appearance.entries.forEachIndexed { index, option ->
            SegmentedButton(
              selected = appearance?.selection == option,
              onClick = { appearance?.select(option) },
              shape = SegmentedButtonDefaults.itemShape(index, Appearance.entries.size),
              colors = SegmentedButtonDefaults.colors(
                activeContainerColor = MaterialTheme.colorScheme.primary,
                activeContentColor = MaterialTheme.colorScheme.onPrimary
              )
            ) { Text(option.label, fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold) }
          }
        }
      }
    }

    if (canManageAuthenticators) PanelSettingRowCard("Authenticators", Icons.Outlined.Security, palette.yellowWash, palette.onYellow, palette, value = "Manage verified factors") { manageAuthenticators = true }
    PanelSettingRowCard("App lock", Icons.Outlined.Fingerprint, palette.coralWash, palette.onCoral, palette, value = if (locked) "On" else "Off") { security = true }
    PanelSettingRowCard("School", Icons.Outlined.School, palette.lavenderWash, palette.onLavender, palette, value = if (cloud) "ID …${user.schoolId.takeLast(6)} · Session …${session.takeLast(6)}" else "Revenex Public School · sample") { details = true }

    Surface(
      onClick = { repository.logout(); onNavigateTo(Screen.Auth.route) },
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      color = palette.coralWash,
      border = BorderStroke(1.dp, palette.coral.copy(alpha = 0.45f))
    ) {
      Row(Modifier.padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        Icon(Icons.Outlined.Logout, null, Modifier.size(18.dp), tint = palette.onCoral)
        Spacer(Modifier.width(8.dp))
        Text("Sign out", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold, color = palette.onCoral)
      }
    }
  }

  if (security) AlertDialog(
    onDismissRequest = { security = false },
    title = { Text("App lock", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold) },
    text = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md12)) {
        Text("Require fingerprint or PIN when resuming", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = locked, onCheckedChange = { repository.setAppLockEnabled(it) })
      }
    },
    confirmButton = { TextButton(onClick = { security = false }) { Text("Done") } }
  )
  if (details) AlertDialog(
    onDismissRequest = { details = false },
    title = { Text(user.name, fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm8)) {
        Text(user.role.displayName)
        Text(user.email)
        Text("Phone: ${user.phone.ifBlank { "Not provided" }}")
        Text("School: ${user.schoolId}")
        Text("Session: $session")
      }
    },
    confirmButton = { TextButton(onClick = { details = false }) { Text("Done") } }
  )
  if (help) AlertDialog(
    onDismissRequest = { help = false },
    title = { Text("School support", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold) },
    text = { Text("Contact your school administrator for account access, school records and password recovery. Your signed-in account determines which school information is available. Device push notifications are not configured in this demo; use the in-app inbox.") },
    confirmButton = { TextButton(onClick = { help = false }) { Text("Done") } }
  )
}
