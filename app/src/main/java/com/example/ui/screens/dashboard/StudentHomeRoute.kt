package com.example.ui.screens.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import com.example.data.model.HomeworkAssignment
import com.example.data.model.Student
import com.example.data.model.TimetableSlot
import com.example.data.repository.ErpDataRepository
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Student home route. The screen itself is [StudentHomePanel]; this composable only
 * turns repository data into that panel's model, so the design stays in one file and
 * nothing is hardcoded per student. The parent route still uses StudentDashboardScreen.
 */
@Composable
fun StudentHomeRoute(
  repository: ErpDataRepository,
  onNavigateTo: (String) -> Unit,
  // The moment the panel is drawn for. Defaults to now; a fixed value lets the screen be
  // rendered against her reference file, which is dated 31 Aug.
  now: Date = Date()
) {
  val students by repository.students.collectAsState()
  val assignments by repository.assignments.collectAsState()
  val timetable by repository.timetable.collectAsState()
  val selectedStudentId by repository.selectedStudentId.collectAsState()

  val currentStudent = remember(students, selectedStudentId) {
    if (selectedStudentId.isNotBlank()) students.firstOrNull { it.id == selectedStudentId }
    else students.firstOrNull()
  }

  if (currentStudent == null) {
    StudentHomePanel(emptyStudentHomeModel())
    return
  }

  val model = remember(currentStudent, assignments, timetable) {
    buildStudentHomeModel(currentStudent, assignments, timetable, now)
  }
  StudentHomePanel(model, Modifier.testTag("student_dashboard_list"))
}

private fun buildStudentHomeModel(
  student: Student,
  assignments: List<HomeworkAssignment>,
  timetable: List<TimetableSlot>,
  now: Date
): StudentHomeModel {
  val dayName = SimpleDateFormat("EEEE", Locale.US).format(now)
  val today = timetable
    .filter {
      it.classGrade == student.classGrade &&
        it.division == student.division &&
        it.dayOfWeek.equals(dayName, ignoreCase = true)
    }
    .sortedBy { it.periodNumber }

  val nowMinutes = Calendar.getInstance().apply { time = now }
    .let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }

  fun minutesOf(hhmm: String): Int {
    val parts = hhmm.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
    val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
    return h * 60 + m
  }

  // Her rail reads the clock in 24 hours with no meridiem: 08:40, not 08:40 AM.
  fun clockOf(raw: String): String {
    val m = Regex("^(\\d{1,2}):(\\d{2})\\s*([AaPp][Mm])?$").find(raw.trim()) ?: return raw.trim()
    var h = m.groupValues[1].toIntOrNull() ?: return raw.trim()
    val min = m.groupValues[2]
    when (m.groupValues[3].uppercase()) {
      "PM" -> if (h != 12) h += 12
      "AM" -> if (h == 12) h = 0
    }
    return "%02d:%s".format(h, min)
  }

  var runningIndex = -1
  var minutesLeft = 0
  today.forEachIndexed { index, slot ->
    val start = minutesOf(slot.startTime)
    val end = minutesOf(slot.endTime)
    if (nowMinutes in start until end && runningIndex < 0) {
      runningIndex = index
      minutesLeft = end - nowMinutes
    }
  }

  val periods = today.mapIndexed { index, slot ->
    val state = when {
      index == runningIndex -> "NOW"
      runningIndex >= 0 && index == runningIndex + 1 -> "NEXT"
      runningIndex < 0 && index == 0 -> "NEXT"
      else -> ""
    }
    HomePeriod(
      start = clockOf(slot.startTime),
      subject = slot.subject,
      teacher = slot.teacherName,
      room = slot.roomNumber,
      state = state,
      minutesLeft = if (index == runningIndex) minutesLeft else 0
    )
  }

  // The app stores due dates as "30 Aug 2026". Parsing only "yyyy-MM-dd" silently dropped
  // every assignment, which is why the strip under the hero was always empty.
  fun dueDateOf(assignment: HomeworkAssignment): Date? {
    for (pattern in listOf("dd MMM yyyy", "d MMM yyyy", "yyyy-MM-dd")) {
      val parsed = runCatching {
        SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }.parse(assignment.dueDate)
      }.getOrNull()
      if (parsed != null) return parsed
    }
    return null
  }

  val open = assignments
    .filter { it.classGrade == student.classGrade && !it.isCompletedByStudent }
    .mapNotNull { assignment -> dueDateOf(assignment)?.let { assignment to it } }

  val late = open
    .map { (assignment, dueDate) -> Triple(assignment, ((now.time - dueDate.time) / 86_400_000L).toInt(), dueDate) }
    .filter { it.second >= 0 }
    .sortedByDescending { it.second }

  // Her strip is the overdue one, then the next thing due peeking at its right edge.
  val upcoming = open
    .map { (assignment, dueDate) -> Triple(assignment, ((dueDate.time - now.time) / 86_400_000L).toInt(), dueDate) }
    .filter { it.second in 1..3 }
    .sortedBy { it.second }

  val lateWork = late.map { (assignment, days, _) ->
    HomeLateWork(
      subject = assignment.subject,
      title = assignment.title,
      badge = if (days <= 0) "DUE TODAY" else "$days ${if (days == 1) "DAY" else "DAYS"} LATE"
    )
  } + upcoming.map { (assignment, days, _) ->
    HomeLateWork(
      subject = assignment.subject,
      title = assignment.title,
      badge = if (days == 1) "DUE TOMORROW" else "DUE IN $days DAYS"
    )
  }

  val periodLabel = buildString {
    append("PERIOD ")
    append(if (runningIndex >= 0) runningIndex + 1 else 1)
    append(" OF ")
    append(today.size)
    append(" · CLASS ")
    append(student.classGrade)
    append("-")
    append(student.division)
  }

  return StudentHomeModel(
    dateLabel = SimpleDateFormat("EEE dd MMM", Locale.US).format(now).uppercase(Locale.US),
    periodLabel = periodLabel,
    firstName = student.name.trim().substringBefore(" ").ifBlank { student.name.trim() },
    roll = student.rollNumber.toString(),
    attendance = String.format(Locale.US, "%.1f%%", student.attendancePercent),
    inClass = ordinal(student.rank),
    lateWork = lateWork.firstOrNull(),
    lateWorkMore = lateWork.drop(1).take(2),
    periods = periods,
    periodCount = today.size
  )
}

private fun ordinal(n: Int): String {
  val suffix = when {
    n % 100 in 11..13 -> "th"
    n % 10 == 1 -> "st"
    n % 10 == 2 -> "nd"
    n % 10 == 3 -> "rd"
    else -> "th"
  }
  return "$n$suffix"
}

private fun emptyStudentHomeModel() = StudentHomeModel(
  dateLabel = "",
  periodLabel = "",
  firstName = "",
  roll = "—",
  attendance = "—",
  inClass = "—",
  lateWork = null,
  lateWorkMore = emptyList(),
  periods = emptyList(),
  periodCount = 0
)
