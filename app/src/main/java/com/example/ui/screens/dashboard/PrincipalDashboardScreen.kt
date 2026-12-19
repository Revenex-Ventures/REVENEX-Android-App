package com.example.ui.screens.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.example.R
import java.text.SimpleDateFormat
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.data.repository.ErpDataRepository
import com.example.ui.components.*
import com.example.ui.navigation.Screen
import com.example.ui.theme.*
import java.util.Calendar
import java.util.Locale

@Composable
fun PrincipalDashboardScreen(
  repository: ErpDataRepository,
  onNavigateTo: (String) -> Unit,
  onShowAddStudent: () -> Unit,
  onShowAddTeacher: () -> Unit,
  onShowCreateNotice: () -> Unit
) {
  val currentUser by repository.currentUser.collectAsState()
  val students by repository.students.collectAsState()
  val teachers by repository.teachers.collectAsState()
  val invoices by repository.invoices.collectAsState()
  val auditLogs by repository.auditLogs.collectAsState()
  val classAttendanceMap by repository.classAttendance.collectAsState()
  val notices by repository.notices.collectAsState()
  val leaveRequests by repository.leaveRequests.collectAsState()
  val examSchedules by repository.examSchedules.collectAsState()

  val totalStudents = students.size
  val totalFaculty = teachers.size

  val totalBilled = invoices.sumOf { it.totalAmount }
  val totalCollected = invoices.sumOf { it.paidAmount }
  val totalReceivables = invoices.sumOf { it.pendingAmount }
  val overdueInvoices = invoices.filter { it.status == FeeStatus.OVERDUE }

  val overallAttendance = remember(classAttendanceMap, students) {
    repository.getOverallSchoolAttendanceRate()
  }
  val formattedAttendance = String.format(Locale.US, "%.1f", overallAttendance)

  val pendingLeave = remember(leaveRequests) {
    leaveRequests.firstOrNull { it.status == LeaveStatus.PENDING }
  }
  val largestUnpaid = remember(invoices) {
    invoices.filter { it.pendingAmount > 0 }.maxByOrNull { it.pendingAmount }
  }
  val thingsToDo = listOfNotNull(pendingLeave, largestUnpaid).size
  val collectedShare = if (totalBilled > 0) (totalCollected.toFloat() / totalBilled.toFloat()) else 0f
  val markedClasses = remember(classAttendanceMap) { classAttendanceMap.values.toList() }
  val todayRegister = markedClasses.firstOrNull()
  val absentFromRegister = todayRegister?.studentList?.firstOrNull { it.status == AttendanceStatus.ABSENT }
  val latestNotice = remember(notices) { notices.firstOrNull() }
  val comingUp = remember(examSchedules) { examSchedules.take(2) }

  val displayName = remember(currentUser.name) { currentUser.name.trim() }
  val initials = remember(currentUser) {
    currentUser.avatarInitials.ifBlank {
      displayName.split(" ").filter { it.isNotBlank() }.take(2)
        .map { it.first().uppercaseChar() }.joinToString("")
    }
  }
  val greeting = remember {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    when {
      hour < 12 -> "Morning"
      hour < 17 -> "Afternoon"
      else -> "Evening"
    }
  }
  val todayLabel = remember { SimpleDateFormat("EEEE, d MMMM", Locale.US).format(java.util.Date()) }
  val openInvoices = remember(invoices) { invoices.count { it.pendingAmount > 0 } }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(PanelColors.Canvas)
      .testTag("principal_dashboard_list"),
    contentPadding = PaddingValues(bottom = Spacing.xl24)
  ) {
    // 0. WHO IS READING THIS
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(PanelColors.Ink),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = initials,
            color = PanelColors.Cream,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
          )
        }
        Spacer(modifier = Modifier.width(11.dp))
        Column {
          Text(
            text = "$greeting, $displayName",
            color = PanelColors.Ink,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.6).sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = todayLabel,
            color = PanelColors.Muted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
          )
        }
      }
    }

    // 1. WHAT NEEDS HIS NAME TODAY, WITH HIM IN THE CARD
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp)
          .clip(RoundedCornerShape(30.dp))
          .background(PanelColors.Yellow)
      ) {
        Image(
          painter = painterResource(id = R.drawable.principal_hero),
          contentDescription = null,
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .offset(x = 18.dp, y = 10.dp)
            .width(135.dp)
        )
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 18.dp)
        ) {
          Row(verticalAlignment = Alignment.Top) {
            Text(
              text = "$thingsToDo",
              color = PanelColors.Ink,
              fontSize = 42.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = (-2).sp,
              lineHeight = 40.sp
            )
            Column(modifier = Modifier.padding(start = 12.dp)) {
              Text(
                text = if (thingsToDo == 1) "thing needs you today" else "things need you today",
                color = PanelColors.Ink,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                lineHeight = 19.sp,
                maxLines = 2
              )
              Spacer(modifier = Modifier.height(5.dp))
              Text(
                text = if (thingsToDo == 1) "1 RECORD, BOTH HERE" else "$thingsToDo RECORDS, BOTH HERE",
                color = PanelColors.OnYellowSoft,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
              )
            }
          }
          Spacer(modifier = Modifier.height(58.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (pendingLeave != null) {
              Column(
                modifier = Modifier
                  .weight(1.3f)
                  .clip(RoundedCornerShape(22.dp))
                  .background(PanelColors.CardWhite)
                  .padding(15.dp)
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(
                    text = "01",
                    color = PanelColors.Ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                  )
                  Spacer(modifier = Modifier.width(7.dp))
                  Text(
                    text = "LEAVE REQUEST",
                    color = PanelColors.MutedSoft,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp
                  )
                }
                Spacer(modifier = Modifier.height(7.dp))
                Text(
                  text = "${pendingLeave.applicantName}'s ${pendingLeave.leaveType.lowercase()} leave",
                  color = PanelColors.Ink,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = (-0.4).sp,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "${pendingLeave.classOrDept} \u00b7 ${pendingLeave.startDate} to ${pendingLeave.endDate}, asked ${pendingLeave.appliedDate}",
                  color = PanelColors.Muted,
                  fontSize = 9.5.sp,
                  fontWeight = FontWeight.Medium,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(11.dp))
                PanelInkPill(
                  text = "Approve leave",
                  onClick = { onNavigateTo(Screen.Attendance.route) }
                )
              }
            }
            if (largestUnpaid != null) {
              Column(
                modifier = Modifier
                  .weight(0.8f)
                  .clip(RoundedCornerShape(22.dp))
                  .background(PanelColors.YellowWash)
                  .padding(15.dp)
              ) {
                Text(
                  text = "02",
                  color = PanelColors.Ink,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(28.dp))
                Text(
                  text = "UNPAID FEES",
                  color = PanelColors.OnYellowSoft,
                  fontSize = 7.sp,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.9.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = rupee(largestUnpaid.pendingAmount),
                  color = PanelColors.Ink,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = (-0.4).sp
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                  text = largestUnpaid.studentName,
                  color = PanelColors.Muted,
                  fontSize = 9.sp,
                  fontWeight = FontWeight.Medium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          }
        }
      }
    }

    // 2. THE MONEY
    item {
      Box(modifier = Modifier.padding(horizontal = 20.dp).padding(top = 14.dp)) {
        PanelCard(ground = PanelColors.Coral) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              PanelSectionLabel(
                label = "Fees still owed",
                color = PanelColors.OnCoral.copy(alpha = 0.75f)
              )
              Spacer(modifier = Modifier.height(7.dp))
              Text(
                text = rupee(totalReceivables),
                color = PanelColors.OnCoral,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1.1).sp,
                lineHeight = 29.sp
              )
              Spacer(modifier = Modifier.height(5.dp))
              Text(
                text = buildString {
                  append(if (openInvoices == 1) "1 invoice open" else "$openInvoices invoices open")
                  if (overdueInvoices.isNotEmpty()) {
                    append(" \u00b7 ")
                    append(if (overdueInvoices.size == 1) "1 overdue" else "${overdueInvoices.size} overdue")
                  }
                },
                color = PanelColors.OnCoral.copy(alpha = 0.8f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
              )
              Spacer(modifier = Modifier.height(12.dp))
              PanelGhostPill(
                text = "Send reminders",
                ground = PanelColors.CardWhite,
                onGround = PanelColors.OnCoral,
                onClick = { onNavigateTo(Screen.Fees.route) }
              )
            }
            PanelRing(
              fraction = collectedShare,
              trackColor = PanelColors.OnCoral.copy(alpha = 0.22f),
              progressColor = PanelColors.OnCoral,
              label = "${(collectedShare * 100).toInt()}%\nCOLLECTED",
              labelColor = PanelColors.OnCoral
            )
          }
        }
      }
    }

    // 3. THE REGISTER, AND WHAT THE SCHOOL WAS TOLD
    item {
      Box(modifier = Modifier.padding(horizontal = 20.dp).padding(top = 14.dp)) {
        PanelCard(ground = PanelColors.Lavender) {
          PanelSectionLabel(
            label = "Today's register",
            color = PanelColors.OnLavender.copy(alpha = 0.72f)
          )
          Spacer(modifier = Modifier.height(7.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = if (todayRegister != null) "${todayRegister.presentCount}" else "0",
              color = PanelColors.OnLavender,
              fontSize = 30.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = (-1.2).sp,
              lineHeight = 32.sp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              if (todayRegister != null) {
                Text(
                  text = "of ${todayRegister.totalStudents} present, Class ${todayRegister.classGrade}-${todayRegister.division}",
                  color = PanelColors.OnLavender,
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = if (markedClasses.size <= 1) {
                    "No other class marked yet"
                  } else {
                    "${markedClasses.size} classes marked today"
                  },
                  color = PanelColors.OnLavender.copy(alpha = 0.7f),
                  fontSize = 9.5.sp,
                  fontWeight = FontWeight.Medium
                )
                if (absentFromRegister != null) {
                  Text(
                    text = "${absentFromRegister.studentName} absent",
                    color = PanelColors.OnLavender.copy(alpha = 0.7f),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              } else {
                Text(
                  text = "No register marked today",
                  color = PanelColors.OnLavender,
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }
          if (latestNotice != null) {
            Spacer(modifier = Modifier.height(13.dp))
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(PanelColors.Mint)
                .padding(12.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Box(
                modifier = Modifier
                  .size(20.dp)
                  .clip(RoundedCornerShape(7.dp))
                  .background(PanelColors.OnMint),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = "\u2713",
                  color = PanelColors.Mint,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold
                )
              }
              Spacer(modifier = Modifier.width(9.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = latestNotice.title,
                  color = PanelColors.OnMint,
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = "posted ${latestNotice.publishedDate}",
                  color = PanelColors.OnMintSoft.copy(alpha = 0.8f),
                  fontSize = 9.sp,
                  fontWeight = FontWeight.Medium
                )
              }
            }
          }
        }
      }
    }

    // 4. WHAT IS COMING
    item {
      Box(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 4.dp)) {
        PanelSectionLabel(
          label = "Coming up",
          trailing = if (comingUp.size == 1) "1 date" else "${comingUp.size} dates"
        )
      }
    }
    if (comingUp.isEmpty()) {
      item {
        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
          PanelCard {
            Text(
              text = "Nothing scheduled.",
              color = PanelColors.Muted,
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium
            )
          }
        }
      }
    } else {
      items(comingUp, key = { it.id }) { exam ->
        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
          PanelCard {
            Text(
              text = exam.title,
              color = PanelColors.Ink,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
              text = "${exam.startDate} to ${exam.endDate} \u00b7 Class ${exam.classGrade}",
              color = PanelColors.Muted,
              fontSize = 9.5.sp,
              fontWeight = FontWeight.Medium
            )
          }
        }
      }
    }
  }
}

/** Rupee amounts are stored in paise, the same as the rest of the ledger. */
private fun rupee(amount: Long): String =
  "\u20b9" + String.format(Locale.US, "%,d", amount / 100)
