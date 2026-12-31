package com.example.ui.screens.teachers

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.datasource.DataMode
import com.example.data.repository.ErpDataRepository
import com.example.ui.components.*
import com.example.ui.navigation.Screen
import com.example.ui.theme.*
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class TeacherShortcut(
  val label: String,
  val icon: ImageVector,
  val route: String,
  val wash: Color,
  val badge: Color,
  val tint: Color
)

/**
 * Redesigned Teacher Home built on the approved Deep Plum PanelPalette.
 * Plug the morning illustration drawable into [characterRes] once received.
 */
@Composable
fun TeacherHome(
  repository: ErpDataRepository,
  navigate: (String) -> Unit,
  create: () -> Unit,
  apply: () -> Unit,
  @DrawableRes characterRes: Int? = R.drawable.teacher_hero_character
) {
  val actor by repository.currentUser.collectAsState()
  val timetable by repository.timetable.collectAsState()
  val notices by repository.notices.collectAsState()
  val teacher = teacherAllocation(repository)
  val submissions by repository.assignmentSubmissions.collectAsState()
  val mode by repository.dataMode.collectAsState()
  val capabilities by repository.backendCapabilities.collectAsState()
  val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
  val palette = teacherPanelPalette(dark)
  val fontScale = LocalDensity.current.fontScale

  val submissionBackendReady = mode == DataMode.SUPABASE_DEMO && capabilities.loaded && capabilities.submissions
  val pendingReview = submissions.count { it.reviewStatus == "SUBMITTED" }
  val zone = ZoneId.of("Asia/Kolkata")
  val nowZdt = ZonedDateTime.now(zone)
  val today = nowZdt.toLocalDate()
  val now = nowZdt.toLocalTime()

  val assignedClasses = teacher?.assignedClasses.orEmpty()
  val firstCohort = assignedClasses.firstOrNull().orEmpty()
  val lessons = timetable.filter {
    it.teacherName.equals(actor.name, true) &&
      "${it.classGrade}-${it.division}" in assignedClasses &&
      it.dayOfWeek.equals(today.dayOfWeek.name, true)
  }.sortedBy { it.periodNumber }

  fun parseTime(value: String): LocalTime? = listOf("h:mm a", "hh:mm a", "HH:mm").firstNotNullOfOrNull { pattern ->
    runCatching { LocalTime.parse(value.uppercase(Locale.US), DateTimeFormatter.ofPattern(pattern, Locale.US)) }.getOrNull()
  }

  val liveIndex = lessons.indexOfFirst { slot ->
    val s = parseTime(slot.startTime)
    val e = parseTime(slot.endTime)
    s != null && e != null && !now.isBefore(s) && now.isBefore(e)
  }
  val nextIndex = if (liveIndex >= 0) {
    (liveIndex + 1).takeIf { it < lessons.size } ?: -1
  } else {
    lessons.indexOfFirst { parseTime(it.endTime)?.isAfter(now) == true }
  }

  var contextOpen by remember { mutableStateOf(false) }
  val year = teacher?.sessionId.orEmpty().let {
    Regex("(20\\d{2})[^0-9]+(20\\d{2}|\\d{2})").find(it)?.let { m -> "${m.groupValues[1]}–${m.groupValues[2].takeLast(2)}" }
      ?: "Current session"
  }
  if (contextOpen) {
    AlertDialog(
      onDismissRequest = { contextOpen = false },
      title = { Text("Teaching context", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold) },
      text = {
        Text(
          "${teacher?.subjects.orEmpty().joinToString()}\n${assignedClasses.joinToString()}\n$year\nYour verified school allocation controls available records.",
          fontFamily = PanelFontFamily
        )
      },
      confirmButton = { TextButton(onClick = { contextOpen = false }) { Text("Close") } }
    )
  }

  val firstName = actor.name.split(' ')
    .filter { it.isNotBlank() && it.lowercase() !in listOf("prof.", "dr.", "mr.", "mrs.", "ms.") }
    .firstOrNull().orEmpty()

  val shortcuts = listOf(
    TeacherShortcut("My classes", Icons.Outlined.Groups, Screen.TeacherClasses.route, palette.lavenderWash, palette.lavender, palette.onLavender),
    TeacherShortcut(
      "Attendance",
      Icons.Outlined.EventAvailable,
      if (firstCohort.isBlank()) Screen.Attendance.route else Screen.Attendance.createRoute(firstCohort.substringBeforeLast('-'), firstCohort.substringAfterLast('-')),
      palette.mintWash,
      palette.mint,
      Color(0xFF0F3B26)
    ),
    TeacherShortcut("Assignments", Icons.Outlined.Description, Screen.Homework.route, palette.yellowWash, palette.yellow, Color(0xFF3A2A00)),
    TeacherShortcut("Marks", Icons.Outlined.BarChart, Screen.ReportCard.route, palette.coralWash, palette.coral, Color(0xFF7D2A10)),
    TeacherShortcut("Timetable", Icons.Outlined.CalendarMonth, Screen.Timetable.route, palette.lavenderWash, palette.lavender, palette.onLavender),
    TeacherShortcut("Leave", Icons.Outlined.Eco, Screen.Leaves.route, palette.mintWash, palette.mint, Color(0xFF0F3B26))
  )

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .testTag("teacher_dashboard_list"),
    contentPadding = PaddingValues(bottom = 114.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // 1. Full-bleed Deep Plum Hero with optional morning character slot
    item {
      PanelHeroCard(
        dateLabel = today.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.US)).uppercase(Locale.US),
        overline = "TEACHER  ·  ${assignedClasses.size} ${if (assignedClasses.size == 1) "CLASS" else "CLASSES"}",
        greeting = "${panelGreeting(nowZdt)}, $firstName",
        palette = palette,
        characterRes = characterRes,
        characterWidth = 172.dp,
        characterHeight = 152.dp,
        characterEndPadding = 4.dp,
        characterBottomPadding = 0.dp,
        actionLabel = "Add assignment",
        actionIcon = Icons.Outlined.Add,
        onAction = create,
        topLeadingSlot = {
          Surface(
            onClick = { contextOpen = true },
            shape = CircleShape,
            color = palette.searchBg
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
              Text(
                year,
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                color = palette.onHero
              )
              Icon(
                Icons.Outlined.ExpandMore,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = palette.onHeroMuted
              )
            }
          }
        },
        metrics = listOf(
          PanelHeroMetric(assignedClasses.size.toString(), if (assignedClasses.size == 1) "CLASS" else "CLASSES") { navigate(Screen.TeacherClasses.route) },
          PanelHeroMetric(if (submissionBackendReady) submissions.size.toString() else "N/A", "SUBMISSIONS") { navigate(Screen.Homework.route) },
          PanelHeroMetric(notices.size.toString(), "NOTICES") { navigate(Screen.Notices.route) }
        )
      )
    }

    // 2. Needs attention urgency card (coral if pending reviews, mint/yellow otherwise)
    item {
      Box(Modifier.padding(horizontal = 16.dp)) {
        val tone = when {
          submissionBackendReady && pendingReview > 0 -> PanelUrgencyTone.CORAL_URGENT
          submissionBackendReady -> PanelUrgencyTone.MINT_CLEAR
          else -> PanelUrgencyTone.YELLOW_PENDING
        }
        PanelUrgencyCard(
          overline = if (submissionBackendReady) "NEEDS ATTENTION" else "SUBMISSIONS",
          title = if (submissionBackendReady) "$pendingReview to review" else "School submission inbox",
          subtitle = when {
            submissionBackendReady -> "Confirmed submissions awaiting feedback"
            mode == DataMode.SUPABASE_DEMO -> "Submission setup or reconciliation required."
            else -> "Sign in to review shared school submissions."
          },
          tone = tone,
          palette = palette,
          buttonLabel = "Open",
          onClick = { navigate(Screen.Homework.route) }
        )
      }
    }

    // 3. Today's teaching timeline (all lessons directly on Home)
    item {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        PanelSectionHeader(
          title = "Today",
          palette = palette,
          actionLabel = "VIEW ALL",
          onAction = { navigate(Screen.Timetable.route) }
        )
        if (lessons.isEmpty()) {
          PanelInfoCard(palette = palette, onClick = { navigate(Screen.Timetable.route) }) {
            Row(
              modifier = Modifier.padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Surface(shape = CircleShape, color = palette.lavenderWash) {
                Icon(Icons.Outlined.Schedule, null, Modifier.padding(9.dp).size(20.dp), tint = palette.onLavender)
              }
              Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("No lessons scheduled today.", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = palette.ink)
                Text("Tap to view your full weekly timetable", fontFamily = PanelFontFamily, fontSize = 12.5.sp, color = palette.muted)
              }
              Icon(Icons.Outlined.ChevronRight, null, tint = palette.mutedSoft)
            }
          }
        } else {
          Column(Modifier.fillMaxWidth()) {
            lessons.forEachIndexed { index, slot ->
              val start = parseTime(slot.startTime)
              val end = parseTime(slot.endTime)
              val isLive = index == liveIndex
              val isNext = index == nextIndex
              val isEnded = end != null && !end.isAfter(now)
              val progress = if (isLive && start != null && end != null) {
                val total = Duration.between(start, end).toMinutes().coerceAtLeast(1L).toFloat()
                (Duration.between(start, now).toMinutes().toFloat() / total).coerceIn(0f, 1f)
              } else 0f
              val minutesLeft = if (isLive && end != null) Duration.between(now, end).toMinutes().coerceAtLeast(1L) else null
              val startLabel = start?.format(DateTimeFormatter.ofPattern("HH:mm", Locale.US)) ?: slot.startTime

              PanelTimelineRow(
                timeLabel = startLabel,
                title = slot.subject,
                meta = "Class ${slot.classGrade}-${slot.division}" + (slot.roomNumber.takeIf { it.isNotBlank() }?.let { "  ·  $it" } ?: ""),
                isFirst = index == 0,
                isLast = index == lessons.lastIndex,
                isLive = isLive,
                isNext = isNext,
                isEnded = isEnded,
                palette = palette,
                progressFraction = progress,
                minutesLeft = minutesLeft,
                onClick = { navigate(Screen.TeacherClass.createRoute("${slot.classGrade}-${slot.division}")) }
              )
            }
          }
        }
      }
    }

    // 4. My workspace 2-column tinted shortcut tiles
    item {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        PanelSectionHeader(title = "My workspace", palette = palette)
        val columns = if (fontScale > 1.35f) 1 else 2
        shortcuts.chunked(columns).forEach { row ->
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { item ->
              PanelShortcutTile(
                title = item.label,
                icon = item.icon,
                wash = item.wash,
                badge = item.badge,
                iconTint = item.tint,
                palette = palette,
                tag = "teacher_module_${item.label.lowercase().replace(' ', '_')}",
                modifier = Modifier.weight(1f),
                onClick = { navigate(item.route) }
              )
            }
            if (columns == 2 && row.size == 1) Spacer(Modifier.weight(1f))
          }
        }
      }
    }

    // 5. Quick Actions
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Button(
          onClick = create,
          modifier = Modifier.weight(1f).heightIn(min = 48.dp),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = palette.hero, contentColor = palette.onHero)
        ) {
          Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Add assignment", fontFamily = PanelFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }
        OutlinedButton(
          onClick = apply,
          modifier = Modifier.weight(1f).heightIn(min = 48.dp),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, palette.hairline),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.ink)
        ) {
          Icon(Icons.Outlined.Eco, null, Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Request leave", fontFamily = PanelFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }
      }
    }
  }
}
