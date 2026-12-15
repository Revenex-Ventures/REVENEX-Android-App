package com.example.ui.screens.academics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.data.repository.ErpDataRepository
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

// ============================================================================
// ACADEMIC SCHEDULE & GRADEBOOK WORKSPACE
// Segmented sub-tabs: "Timetable & Slots" â†” "Gradebook & GPA"
// ============================================================================
@Composable
fun TimetableScreen(
  repository: ErpDataRepository
) {
  val currentUser by repository.currentUser.collectAsState()
  val timetable by repository.timetable.collectAsState()
  val gradebookEntries by repository.gradebookEntries.collectAsState()
  val students by repository.students.collectAsState()
  val classAttendance by repository.classAttendance.collectAsState()

  var selectedSubTab by remember { mutableStateOf(0) } // 0 = Timetable & Slots, 1 = Gradebook & GPA

  val todayName = remember { currentDayOfWeekName() }
  val strip = remember { stripDatesAroundToday() }
  var selectedIndex by remember {
    mutableIntStateOf(strip.indexOfFirst { it.date.isToday }.coerceAtLeast(0))
  }
  val selectedDay = strip[selectedIndex].fullDay
  val isTeacher = currentUser.role == UserRole.TEACHER

  var nowMinutes by remember { mutableIntStateOf(currentMinutesOfDay()) }
  LaunchedEffect(Unit) {
    while (true) {
      delay(20_000)
      nowMinutes = currentMinutesOfDay()
    }
  }

  // The signed-in person's own schedule: a teacher's own periods, or the
  // timetable of the class a student sits in. Nothing is shown that is not theirs.
  val scopedSlots = remember(timetable, currentUser, isTeacher) {
    if (isTeacher) {
      timetable.filter { it.teacherName.equals(currentUser.name, ignoreCase = true) }
    } else {
      val grade = currentUser.associatedClass.substringBefore("-").trim()
      val division = currentUser.associatedClass.substringAfter("-", "").trim()
      timetable.filter {
        (grade.isBlank() || it.classGrade == grade) && (division.isBlank() || it.division == division)
      }
    }
  }

  val daySlots = remember(scopedSlots, selectedDay) {
    scopedSlots
      .filter { it.dayOfWeek.equals(selectedDay, ignoreCase = true) }
      .sortedBy { it.periodNumber }
  }

  val dates = remember(strip, scopedSlots) {
    strip.map { day ->
      day.date.copy(
        hasClass = scopedSlots.any { it.dayOfWeek.equals(day.fullDay, ignoreCase = true) }
      )
    }
  }

  val bandGround = if (isTeacher) PanelColors.Plum else PanelColors.Lavender
  val bandOn = if (isTeacher) PanelColors.Cream else PanelColors.OnLavender

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(PanelColors.Canvas)
      .testTag("timetable_screen"),
    contentPadding = PaddingValues(bottom = Spacing.xl24)
  ) {
    item {
      PanelScheduleBand(
        dates = dates,
        selectedIndex = selectedIndex,
        onSelect = { selectedIndex = it },
        ground = bandGround,
        onGround = bandOn,
        selectedGround = PanelColors.Yellow,
        onSelected = PanelColors.OnYellow,
        header = {
          Text(
            text = if (isTeacher) "YOUR TEACHING DAY" else "YOUR WEEK",
            color = bandOn.copy(alpha = 0.62f),
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp
          )
          Spacer(modifier = Modifier.height(7.dp))
          Text(
            text = strip[selectedIndex].monthTitle,
            color = bandOn,
            fontSize = 27.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-1).sp
          )
        }
      )
    }

    // The gradebook keeps its own tab, in the panel's own language.
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 20.dp, end = 20.dp, top = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        listOf("Timetable", "Gradebook").forEachIndexed { index, title ->
          val isSelected = selectedSubTab == index
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .background(if (isSelected) PanelColors.Ink else PanelColors.CardWhite)
              .clickable { selectedSubTab = index }
              .padding(horizontal = 14.dp, vertical = 8.dp)
          ) {
            Text(
              text = title,
              color = if (isSelected) PanelColors.Cream else PanelColors.MutedDeep,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }
    }

    if (selectedSubTab == 0) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 4.dp)
        ) {
          PanelSectionLabel(
            label = if (selectedDay.equals(todayName, ignoreCase = true)) "Today · $selectedDay" else selectedDay,
            trailing = if (daySlots.size == 1) "1 class" else "${daySlots.size} classes"
          )
        }
      }

      if (daySlots.isEmpty()) {
        item {
          Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            PanelCard(ground = PanelColors.CardWhite) {
              Text(
                text = "Nothing scheduled",
                color = PanelColors.Ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "No periods are scheduled for $selectedDay.",
                color = PanelColors.Muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
              )
            }
          }
        }
      } else {
        items(daySlots, key = { it.id }) { slot ->
          val grade = slot.classGrade
          val division = slot.division
          val strength = students.count { it.classGrade == grade && it.division == division }
          val registerKey = "$grade-$division" + "_today"
          PanelScheduleCard(
            slot = slot,
            isToday = selectedDay.equals(todayName, ignoreCase = true),
            nowMinutes = nowMinutes,
            teacherView = isTeacher,
            classStrength = strength,
            registerMarked = classAttendance.containsKey(registerKey)
          )
        }
      }
    } else {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 4.dp)
        ) {
          PanelSectionLabel(label = "Published scores", trailing = "${gradebookEntries.size} entries")
        }
      }
      items(gradebookEntries, key = { it.id }) { entry ->
        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
          PanelCard(ground = PanelColors.CardWhite) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = entry.assessmentTitle,
                  color = PanelColors.Ink,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                  text = "${entry.studentName} · ${entry.cohort} · ${entry.subject}",
                  color = PanelColors.Muted,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Medium
                )
              }
              Text(
                text = "${entry.score} / ${entry.maxScore}",
                color = PanelColors.OnCoral,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
      }
    }
  }
}

/** A date in the strip, with the full weekday name the repository filters on. */
private data class StripDate(
  val date: PanelDate,
  val fullDay: String,
  val monthTitle: String
)

private fun stripDatesAroundToday(): List<StripDate> {
  val zone = TimeZone.getTimeZone("Asia/Kolkata")
  val calendar = Calendar.getInstance(zone)
  val full = SimpleDateFormat("EEEE", Locale.US).apply { timeZone = zone }
  val short = SimpleDateFormat("EEE", Locale.US).apply { timeZone = zone }
  val number = SimpleDateFormat("d", Locale.US).apply { timeZone = zone }
  val month = SimpleDateFormat("MMMM yyyy", Locale.US).apply { timeZone = zone }
  return (-2..2).map { offset ->
    val day = (calendar.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, offset) }
    val date = day.time
    StripDate(
      date = PanelDate(
        dayNumber = number.format(date),
        weekday = short.format(date).uppercase(),
        isToday = offset == 0
      ),
      fullDay = full.format(date),
      monthTitle = month.format(date)
    )
  }
}



// Homework Screen
@Composable
fun HomeworkScreen(
  repository: ErpDataRepository,
  onShowCreateAssignment: () -> Unit
) {
  val assignments by repository.assignments.collectAsState()
  val currentUser by repository.currentUser.collectAsState()

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Transparent),
    contentPadding = PaddingValues(start = Spacing.s4, end = Spacing.s4, top = Spacing.s2, bottom = Spacing.xl24),
    verticalArrangement = Arrangement.spacedBy(Spacing.s3)
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text("Active Homework Tasks", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (currentUser.role == UserRole.TEACHER || currentUser.role == UserRole.PRINCIPAL || currentUser.role == UserRole.ADMIN) {
          Button(onClick = onShowCreateAssignment, colors = ButtonDefaults.buttonColors(containerColor = PanelColors.Ink)) {
            Text("Assign", fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    if (assignments.isEmpty()) {
      item { EmptyStateView(title = "No Homework Assigned", message = "No pending assignments.") }
    } else {
      items(assignments, key = { it.id }) { hw ->
        AppCard(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(hw.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text("${hw.subject} · Class ${hw.classGrade}-${hw.division} · Due ${hw.dueDate}", style = MaterialTheme.typography.bodySmall, color = PanelColors.MutedSoft)
              Spacer(modifier = Modifier.height(4.dp))
              Text(hw.instructions, style = MaterialTheme.typography.bodyMedium, color = PanelColors.MutedDeep)
            }
            ScholaPillBadge(status = hw.submissionStatus)
          }
          if(hw.attachmentUrl.isNotBlank()) SchoolDocumentButton(hw.attachmentUrl,hw.attachmentName.ifBlank { "Open attachment" })
          if(currentUser.role==UserRole.STUDENT) {
            TextButton(onClick={repository.toggleAssignmentCompletion(hw.id)}) {
              Text(if(hw.isCompletedByStudent) "Undo submission" else "Mark submitted")
            }
          }
        }
      }
    }
  }
}

// Study Material Screen
@Composable
fun StudyMaterialScreen(repository: ErpDataRepository) {
  val materials by repository.studyMaterials.collectAsState()

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Transparent),
    contentPadding = PaddingValues(start = Spacing.s4, end = Spacing.s4, top = Spacing.s2, bottom = Spacing.xl24),
    verticalArrangement = Arrangement.spacedBy(Spacing.s3)
  ) {
    item {
      Text("Academic Study Materials", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }

    items(materials, key = { it.id }) { mat ->
      AppCard(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(mat.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("${mat.subject} · ${mat.chapter} · By ${mat.teacherName}", style = MaterialTheme.typography.bodySmall, color = PanelColors.MutedSoft)
          }
          Surface(shape = RoundedCornerShape(Radius.pill), color = PanelColors.HairlineSoft) {
            Text(mat.fileType, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
          }
        }
        if(mat.attachmentUrl.isNotBlank()) SchoolDocumentButton(mat.attachmentUrl,mat.attachmentName.ifBlank { "Open material" })
      }
    }
  }
}

// Exams Screen
@Composable
fun ExamsScreen(repository: ErpDataRepository) {
  val schedules by repository.examSchedules.collectAsState()

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Transparent),
    contentPadding = PaddingValues(start = Spacing.s4, end = Spacing.s4, top = Spacing.s2, bottom = Spacing.xl24),
    verticalArrangement = Arrangement.spacedBy(Spacing.s3)
  ) {
    item {
      Text("Examination Schedules", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }

    schedules.forEach { sched ->
      item {
        SectionHeader(title = "${sched.title} (${sched.term})")
      }
      items(sched.subjects) { subj ->
        AppCard(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column {
              Text(subj.subjectName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text("Room: ${subj.room} · Max Marks: ${subj.maxMarks}", style = MaterialTheme.typography.bodySmall, color = PanelColors.MutedSoft)
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(subj.date, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = PanelColors.OnYellowSoft)
              Text(subj.time, style = MaterialTheme.typography.labelSmall, color = PanelColors.MutedSoft, fontSize = 12.sp)
            }
          }
        }
      }
    }
  }
}
