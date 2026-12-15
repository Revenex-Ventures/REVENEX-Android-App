package com.example.ui.screens.dashboard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserRole
import com.example.data.repository.ErpDataRepository
import com.example.ui.components.*
import com.example.ui.navigation.Screen
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun StudentDashboardScreen(
  repository: ErpDataRepository,
  onNavigateTo: (String) -> Unit
) {
  val students by repository.students.collectAsState()
  val assignments by repository.assignments.collectAsState()
  val timetable by repository.timetable.collectAsState()
  val selectedStudentId by repository.selectedStudentId.collectAsState()
  val cloudDemo = repository.dataMode.collectAsState().value == com.example.data.datasource.DataMode.SUPABASE_DEMO

  val currentStudent = remember(students, selectedStudentId) {
    if (selectedStudentId.isNotBlank()) {
      students.firstOrNull { it.id == selectedStudentId }
    } else {
      students.firstOrNull()
    }
  }

  if (currentStudent == null) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(Spacing.s4),
      contentAlignment = Alignment.Center
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Default.School, contentDescription = null, tint = PanelColors.MutedDeep, modifier = Modifier.size(48.dp))
        Spacer(modifier = Modifier.height(Spacing.s4))
        Text("No Student Profile Found", style = MaterialTheme.typography.titleMedium, color = PanelColors.Ink)
        Spacer(modifier = Modifier.height(Spacing.s2))
        Text(
          "Your account is not linked to an active student record. Enrollment is managed by the school administrator.",
          style = MaterialTheme.typography.bodySmall,
          color = PanelColors.MutedDeep,
          textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
      }
    }
    return
  }

  val todayDayOfWeek = remember {
    SimpleDateFormat("EEEE", Locale.US).format(Date())
  }

  val todayClasses = remember(timetable, currentStudent, todayDayOfWeek) {
    timetable
      .filter {
        it.classGrade == currentStudent.classGrade &&
        it.division == currentStudent.division &&
        it.dayOfWeek.equals(todayDayOfWeek, ignoreCase = true)
      }
      .sortedBy { it.periodNumber }
  }

  var nowMinutes by remember { mutableIntStateOf(currentMinutesOfDay()) }
  LaunchedEffect(Unit) {
    while (true) {
      delay(20_000)
      nowMinutes = currentMinutesOfDay()
    }
  }

  val activeAssignments = remember(assignments, currentStudent.classGrade) {
    assignments.filter { it.classGrade == currentStudent.classGrade }
  }

  val listState = rememberLazyListState()

  LazyColumn(
    state = listState,
    modifier = Modifier
      .fillMaxSize()
      .testTag("student_dashboard_list"),
    contentPadding = PaddingValues(bottom = 96.dp)
  ) {
    // 0. THE LIVE DAY
    item {
      val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
      val greeting = remember(hour) {
        when {
          hour < 12 -> "Good morning"
          hour < 17 -> "Good afternoon"
          else -> "Good evening"
        }
      }
      val firstName = currentStudent.name.trim().substringBefore(" ").ifBlank { currentStudent.name.trim() }
      val running = todayClasses.firstOrNull {
        val start = panelMinutesOf(it.startTime)
        val end = panelMinutesOf(it.endTime)
        nowMinutes >= start && nowMinutes < end
      }
      val next = todayClasses.firstOrNull { panelMinutesOf(it.startTime) > nowMinutes }
      val focus = running ?: next
      val dueSoon = activeAssignments.count { !it.isCompletedByStudent }

      PanelHero(ground = PanelColors.Lavender, blobColor = PanelColors.LavenderBlob) {
        Text(
          text = if (focus != null) {
            "PERIOD ${focus.periodNumber} OF ${todayClasses.size} \u00b7 CLASS ${focus.classGrade}-${focus.division}"
          } else {
            "TODAY \u00b7 ${todayDayOfWeek.uppercase()}"
          },
          color = PanelColors.OnLavender.copy(alpha = 0.6f),
          fontSize = 8.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 1.3.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "$greeting,",
          color = PanelColors.OnLavender,
          fontSize = 25.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = (-1).sp,
          lineHeight = 26.sp
        )
        Text(
          text = firstName,
          color = PanelColors.OnLavender,
          fontSize = 25.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = (-1).sp,
          lineHeight = 28.sp,
          maxLines = 2,
          overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
          modifier = Modifier.padding(end = 12.dp)
        )
        if (focus != null) {
          Spacer(modifier = Modifier.height(14.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = focus.subject,
              color = PanelColors.OnLavender,
              fontSize = 17.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = (-0.4).sp,
              maxLines = 1,
              overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false)
            )
            if (running != null) {
              Spacer(modifier = Modifier.width(8.dp))
              PanelChip(text = "in class", ground = PanelColors.Mint, onGround = PanelColors.OnMint)
            }
          }
          Spacer(modifier = Modifier.height(5.dp))
          Text(
            text = "${focus.roomNumber} \u00b7 ${focus.startTime} to ${focus.endTime} \u00b7 ${focus.teacherName}",
            color = PanelColors.OnLavender.copy(alpha = 0.68f),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2
          )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          PanelInkPill(
            text = "Attendance ${currentStudent.attendancePercent}%",
            onClick = { onNavigateTo(Screen.Attendance.route) }
          )
          PanelGhostPill(
            text = if (dueSoon == 1) "1 due" else "$dueSoon due",
            ground = PanelColors.OnLavender.copy(alpha = 0.08f),
            onGround = PanelColors.OnLavender.copy(alpha = 0.8f),
            onClick = { onNavigateTo(Screen.Homework.route) }
          )
        }
      }
    }

    // 1. TODAY'S OWN PERIODS
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 2.dp)
      ) {
        PanelSectionLabel(
          label = "Today \u00b7 $todayDayOfWeek",
          trailing = if (todayClasses.size == 1) "1 class" else "${todayClasses.size} classes"
        )
      }
    }

    if (todayClasses.isEmpty()) {
      item {
        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
          PanelCard {
            Text("Nothing scheduled", color = PanelColors.Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "No periods are scheduled for today.",
              color = PanelColors.Muted,
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium
            )
          }
        }
      }
    } else {
      items(todayClasses, key = { it.id }) { slot ->
        PanelScheduleCard(
          slot = slot,
          isToday = true,
          nowMinutes = nowMinutes,
          teacherView = false,
          classStrength = 0,
          registerMarked = false
        )
      }
    }

    // 2. HOMEWORK SET FOR THIS CLASS
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 2.dp)
      ) {
        PanelSectionLabel(
          label = "Homework",
          trailing = if (activeAssignments.isEmpty()) "none" else "${activeAssignments.size} set"
        )
      }
    }

    if (activeAssignments.isEmpty()) {
      item {
        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
          PanelCard {
            Text(
              text = "Nothing set for this class.",
              color = PanelColors.Muted,
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium
            )
          }
        }
      }
    } else {
      items(activeAssignments.take(3), key = { it.id }) { hw ->
        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
          PanelCard(modifier = Modifier.clickable { onNavigateTo(Screen.Homework.route) }) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = hw.title,
                  color = PanelColors.Ink,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 2,
                  overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                  text = "${hw.subject} \u00b7 due ${hw.dueDate}",
                  color = PanelColors.Muted,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Medium
                )
              }
              Spacer(modifier = Modifier.width(10.dp))
              if (hw.isCompletedByStudent) {
                PanelChip(text = "done", ground = PanelColors.MintWash, onGround = PanelColors.OnMintSoft)
              } else {
                PanelChip(text = "pending", ground = PanelColors.YellowWash, onGround = PanelColors.OnYellowSoft)
              }
            }
          }
        }
      }
    }
  }
}
