package com.example.ui.screens.dashboard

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.data.model.LeaveStatus
import java.util.Calendar
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AttendanceStatus
import com.example.data.repository.ErpDataRepository
import com.example.ui.components.*
import com.example.ui.navigation.Screen
import com.example.ui.theme.*

@Composable
fun TeacherDashboardScreen(
  repository: ErpDataRepository,
  onNavigateTo: (String) -> Unit,
  onShowCreateAssignment: () -> Unit,
  onShowApplyLeave: () -> Unit
) {
  val currentUser by repository.currentUser.collectAsState()
  val students by repository.students.collectAsState()
  val teachers by repository.teachers.collectAsState()
  val assignments by repository.assignments.collectAsState()
  val timetable by repository.timetable.collectAsState()
  val classAttendanceMap by repository.classAttendance.collectAsState()
  val leaveRequests by repository.leaveRequests.collectAsState()

  val matchedTeacher = remember(teachers, currentUser) {
    teachers.firstOrNull { it.email.equals(currentUser.email, ignoreCase = true) || it.name.equals(currentUser.name, ignoreCase = true) }
  }

  val mentorClass = matchedTeacher?.assignedClasses?.firstOrNull() ?: currentUser.associatedClass.ifBlank { "10-A" }
  val mentorClassGrade = mentorClass.substringBefore("-")
  val mentorClassDiv = mentorClass.substringAfter("-")

  val classStudents = remember(students, mentorClassGrade, mentorClassDiv) {
    students.filter { it.classGrade == mentorClassGrade && it.division == mentorClassDiv }
  }

  val todayDayOfWeek = remember {
    val sdf = java.text.SimpleDateFormat("EEEE", java.util.Locale.US)
    sdf.timeZone = java.util.TimeZone.getTimeZone("Asia/Kolkata")
    sdf.format(java.util.Date())
  }

  val todaySlots = remember(timetable, currentUser, todayDayOfWeek) {
    timetable.filter {
      it.teacherName.equals(currentUser.name, ignoreCase = true) &&
      it.dayOfWeek.equals(todayDayOfWeek, ignoreCase = true)
    }
  }

  val listState = rememberLazyListState()
  LaunchedEffect(key1 = Unit) {
    listState.scrollToItem(0)
  }

  var nowMinutes by remember { mutableIntStateOf(currentMinutesOfDay()) }
  LaunchedEffect(Unit) {
    while (true) {
      delay(20_000)
      nowMinutes = currentMinutesOfDay()
    }
  }

  // Everything on this screen comes off the signed-in teacher's own record.
  val myClasses = remember(matchedTeacher, mentorClass) {
    matchedTeacher?.assignedClasses?.takeIf { it.isNotEmpty() } ?: listOf(mentorClass)
  }
  val registerToday = classAttendanceMap["${mentorClass}_today"]
  val unmarkedClass = remember(myClasses, classAttendanceMap) {
    myClasses.firstOrNull { classAttendanceMap["${it}_today"] == null }
  }
  val toGrade = remember(assignments, currentUser) {
    assignments.firstOrNull {
      it.teacherName.equals(currentUser.name, ignoreCase = true) &&
        it.submissionStatus.equals("Submitted", ignoreCase = true)
    }
  }
  val studentLeave = remember(leaveRequests, mentorClass) {
    leaveRequests.firstOrNull {
      it.status == LeaveStatus.PENDING && it.classOrDept.equals(mentorClass, ignoreCase = true)
    }
  }
  val thingsToDo = listOfNotNull(unmarkedClass, toGrade, studentLeave).size

  val running = todaySlots.firstOrNull {
    val start = panelMinutesOf(it.startTime)
    val end = panelMinutesOf(it.endTime)
    nowMinutes >= start && nowMinutes < end
  }
  val nextPeriod = todaySlots.firstOrNull { panelMinutesOf(it.startTime) > nowMinutes }
  val focus = running ?: nextPeriod
  val focusStrength = remember(focus, students) {
    if (focus == null) 0 else students.count {
      it.classGrade == focus.classGrade && it.division == focus.division
    }
  }
  val absentToday = registerToday?.studentList?.firstOrNull { it.status == AttendanceStatus.ABSENT }

  val displayName = remember(currentUser.name) {
    currentUser.name.trim()
      .split(" ")
      .filterNot { it.endsWith(".") }
      .joinToString(" ")
      .ifBlank { currentUser.name.trim() }
  }
  val greeting = remember {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    when {
      hour < 12 -> "Morning"
      hour < 17 -> "Afternoon"
      else -> "Evening"
    }
  }

  LazyColumn(
    state = listState,
    modifier = Modifier
      .fillMaxSize()
      .background(PanelColors.Canvas)
      .testTag("teacher_dashboard_list"),
    contentPadding = PaddingValues(bottom = Spacing.xl24)
  ) {
    // 0. THE PERIOD SHE IS IN, WITH HER OWN FIGURE IN THE HERO
    item {
      PanelHero(
        ground = PanelColors.Plum,
        blobColor = PanelColors.PlumBlob,
        figure = painterResource(id = R.drawable.teacher_hero),
        figureWidth = 132.dp
      ) {
        Text(
          text = if (focus != null) {
            "PERIOD ${focus.periodNumber} OF ${todaySlots.size} · CLASS ${focus.classGrade}-${focus.division}"
          } else {
            "TODAY · ${todayDayOfWeek.uppercase()}"
          },
          color = PanelColors.Cream.copy(alpha = 0.62f),
          fontSize = 8.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 1.3.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "$greeting,",
          color = PanelColors.Cream,
          fontSize = 24.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = (-0.9).sp,
          lineHeight = 25.sp
        )
        Text(
          text = displayName,
          color = PanelColors.Cream,
          fontSize = 24.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = (-0.9).sp,
          lineHeight = 27.sp,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(end = 92.dp)
        )
        if (focus != null) {
          Spacer(modifier = Modifier.height(14.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = focus.subject,
              color = PanelColors.Cream,
              fontSize = 16.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = (-0.4).sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false)
            )
            if (registerToday != null) {
              Spacer(modifier = Modifier.width(8.dp))
              PanelChip(text = "register marked", ground = PanelColors.Mint, onGround = PanelColors.OnMint)
            }
          }
          Spacer(modifier = Modifier.height(5.dp))
          Text(
            text = "${focus.roomNumber} · ${focus.startTime} to ${focus.endTime} · ${if (focusStrength == 1) "1 student" else "$focusStrength students"}",
            color = PanelColors.Cream.copy(alpha = 0.66f),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2
          )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          PanelGhostPill(
            text = "Update register",
            ground = PanelColors.Yellow,
            onGround = PanelColors.OnYellow,
            onClick = { onNavigateTo(Screen.Attendance.route) }
          )
          if (running != null) {
            PanelGhostPill(
              text = "${panelMinutesOf(running.endTime) - nowMinutes} min left",
              ground = PanelColors.Cream.copy(alpha = 0.10f),
              onGround = PanelColors.Cream.copy(alpha = 0.8f)
            )
          }
        }
      }
    }

    // 1. WHAT IS WAITING ON HER TODAY
    item {
      Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
        PanelCard(ground = PanelColors.Yellow) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
          ) {
            Text(
              text = "$thingsToDo",
              color = PanelColors.Ink,
              fontSize = 34.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = (-1.4).sp,
              lineHeight = 34.sp
            )
            Column(modifier = Modifier.padding(start = 12.dp)) {
              Text(
                text = if (thingsToDo == 1) "thing needs you today" else "things need you today",
                color = PanelColors.Ink,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                lineHeight = 19.sp
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = if (thingsToDo == 1) "1 record, all here" else "$thingsToDo records, all here",
                color = PanelColors.OnYellowSoft,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
              )
            }
          }

          if (unmarkedClass != null) {
            val grade = unmarkedClass.substringBefore("-")
            val division = unmarkedClass.substringAfter("-", "")
            val count = students.count { it.classGrade == grade && it.division == division }
            PanelDutyRow(
              index = "01",
              label = "Register",
              title = "$unmarkedClass register not marked",
              meta = if (count == 1) "1 student" else "$count students",
              actionText = "Mark register",
              onAction = { onNavigateTo(Screen.Attendance.route) }
            )
          }
          if (toGrade != null) {
            PanelDutyRow(
              index = if (unmarkedClass != null) "02" else "01",
              label = "To grade",
              title = toGrade.title,
              meta = "${toGrade.classGrade}-${toGrade.division} · due ${toGrade.dueDate}",
              actionText = null,
              ground = PanelColors.YellowWash
            )
          }
          if (studentLeave != null) {
            PanelDutyRow(
              index = when {
                unmarkedClass != null && toGrade != null -> "03"
                unmarkedClass != null || toGrade != null -> "02"
                else -> "01"
              },
              label = "Leave",
              title = "${studentLeave.applicantName}'s ${studentLeave.leaveType.lowercase()} leave",
              meta = "${studentLeave.classOrDept} · ${studentLeave.startDate} to ${studentLeave.endDate}",
              actionText = "Acknowledge",
              onAction = { onNavigateTo(Screen.Attendance.route) },
              ground = PanelColors.YellowWash
            )
          }
        }
      }
    }

    // 2. THE REGISTER SHE ALREADY TOOK
    if (registerToday != null) {
      item {
        Box(modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
          PanelCard(ground = PanelColors.Mint) {
            PanelSectionLabel(
              label = "${registerToday.classGrade}-${registerToday.division} register · today",
              trailing = "${registerToday.presentCount} of ${registerToday.totalStudents}",
              color = PanelColors.OnMint.copy(alpha = 0.75f),
              trailingColor = PanelColors.OnMint.copy(alpha = 0.75f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = "${registerToday.presentCount}",
                color = PanelColors.OnMint,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1.2).sp,
                lineHeight = 34.sp
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = "of ${registerToday.totalStudents} present",
                  color = PanelColors.OnMint,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold
                )
                if (absentToday != null) {
                  Text(
                    text = buildString {
                      append(absentToday.studentName)
                      append(" absent")
                      if (absentToday.remark.isNotBlank()) {
                        append(" · ")
                        append(absentToday.remark)
                      }
                    },
                    color = PanelColors.OnMint.copy(alpha = 0.72f),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
            }
            Spacer(modifier = Modifier.height(11.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              registerToday.studentList.take(8).forEach { mark ->
                val inRoom = mark.status == AttendanceStatus.PRESENT || mark.status == AttendanceStatus.LATE
                Box(
                  modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (inRoom) PanelColors.OnMint else Color.Transparent),
                  contentAlignment = Alignment.Center
                ) {
                  Text(
                    text = if (inRoom) "\u2713" else "\u2013",
                    color = if (inRoom) PanelColors.Mint else PanelColors.OnMint.copy(alpha = 0.5f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                  )
                }
              }
            }
          }
        }
      }
    }

    // 3. THE CLASSES SHE OWNS
    item {
      Box(modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 8.dp)) {
        PanelCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "Your classes",
              color = PanelColors.Ink,
              fontSize = 14.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = (-0.3).sp
            )
            Text(
              text = if (myClasses.size == 1) "1 CLASS" else "${myClasses.size} CLASSES",
              color = PanelColors.MutedSoft,
              fontSize = 8.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.9.sp
            )
          }
          myClasses.forEach { cls ->
            val grade = cls.substringBefore("-")
            val division = cls.substringAfter("-", "")
            val count = students.count { it.classGrade == grade && it.division == division }
            val marked = classAttendanceMap["${cls}_today"] != null
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = cls,
                  color = PanelColors.Ink,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = if (count == 1) "1 student" else "$count students",
                  color = PanelColors.Muted,
                  fontSize = 9.5.sp,
                  fontWeight = FontWeight.Medium
                )
              }
              PanelChip(
                text = if (marked) "marked" else "not marked",
                ground = if (marked) PanelColors.MintWash else PanelColors.YellowWash,
                onGround = if (marked) PanelColors.OnMintSoft else PanelColors.OnYellowSoft
              )
            }
          }
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            PanelGhostPill(
              text = "Add homework",
              ground = PanelColors.HairlineSoft,
              onGround = PanelColors.Ink,
              onClick = onShowCreateAssignment
            )
            PanelGhostPill(
              text = "Apply for leave",
              ground = PanelColors.HairlineSoft,
              onGround = PanelColors.Ink,
              onClick = onShowApplyLeave
            )
          }
        }
      }
    }
  }
}

/** One thing waiting on her: an index, what it is, and the single action it offers. */
@Composable
private fun PanelDutyRow(
  index: String,
  label: String,
  title: String,
  meta: String,
  actionText: String?,
  ground: Color = PanelColors.CardWhite,
  onAction: (() -> Unit)? = null
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 10.dp)
      .clip(RoundedCornerShape(18.dp))
      .background(ground)
      .padding(14.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = index,
      color = PanelColors.MutedSoft,
      fontSize = 10.sp,
      fontWeight = FontWeight.Bold
    )
    Spacer(modifier = Modifier.width(10.dp))
    Column(modifier = Modifier.weight(1f)) {
      if (label.isNotBlank()) {
        Text(
          text = label.uppercase(),
          color = PanelColors.MutedSoft,
          fontSize = 7.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.9.sp
        )
        Spacer(modifier = Modifier.height(3.dp))
      }
      Text(
        text = title,
        color = PanelColors.Ink,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
      )
      if (meta.isNotBlank()) {
        Spacer(modifier = Modifier.height(3.dp))
        Text(
          text = meta,
          color = PanelColors.Muted,
          fontSize = 9.5.sp,
          fontWeight = FontWeight.Medium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
    if (actionText != null && onAction != null) {
      Spacer(modifier = Modifier.width(10.dp))
      PanelInkPill(text = actionText, onClick = onAction)
    }
  }
}
