package com.example.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import java.util.Calendar
import java.util.Locale
import com.example.data.model.AttendanceStatus
import com.example.data.model.FeeStatus
import com.example.data.model.LeaveStatus
import com.example.data.model.Student
import com.example.data.model.UserRole
import com.example.data.repository.ErpDataRepository
import com.example.ui.components.*
import com.example.ui.navigation.Screen
import com.example.ui.theme.*

@Composable
fun ParentDashboardScreen(
  repository: ErpDataRepository,
  onNavigateTo: (String) -> Unit,
  onShowPaymentDialog: (studentName: String, amountDue: Long) -> Unit,
  onShowApplyLeave: () -> Unit
) {
  val currentUser by repository.currentUser.collectAsState()
  val selectedStudentId by repository.selectedStudentId.collectAsState()
  val students by repository.students.collectAsState()
  val feeRecords by repository.feeRecords.collectAsState()
  val leaveRequests by repository.leaveRequests.collectAsState()
  val classAttendanceMap by repository.classAttendance.collectAsState()
  val notices by repository.notices.collectAsState()

  val children = remember(students, currentUser) {
    students.filter { st ->
      st.parentPhone.replace("+91", "").trim().replace(" ", "") == currentUser.phone.replace("+91", "").trim().replace(" ", "") ||
      st.id == currentUser.associatedStudentId ||
      currentUser.associatedChildNames.any { name -> st.name.contains(name.substringBefore(" (").trim(), ignoreCase = true) }
    }
  }

  val activeChild = remember(children, selectedStudentId) {
    children.firstOrNull { it.id == selectedStudentId }
      ?: children.firstOrNull()
  }

  if (activeChild == null) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(Spacing.s4),
      contentAlignment = Alignment.Center
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Default.School, contentDescription = null, tint = PanelColors.MutedDeep, modifier = Modifier.size(48.dp))
        Spacer(modifier = Modifier.height(Spacing.s4))
        Text("No Linked Student Found", style = MaterialTheme.typography.titleMedium, color = PanelColors.Ink)
        Spacer(modifier = Modifier.height(Spacing.s2))
        Text(
          "No student record is linked to your parent account in this session. Parent-student relationships are established by school administrators.",
          style = MaterialTheme.typography.bodySmall,
          color = PanelColors.MutedDeep,
          textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
      }
    }
    return
  }

  val childFee = feeRecords.firstOrNull { it.studentId == activeChild.id }
  val childPendingFee = childFee?.pendingAmount ?: activeChild.feePendingAmount

  // Dynamic today's attendance check
  val childTodayAttendance = remember(classAttendanceMap, activeChild.id) {
    repository.getStudentTodayAttendance(activeChild.id)
  }

  val isPresent = childTodayAttendance == AttendanceStatus.PRESENT || childTodayAttendance == AttendanceStatus.LATE
  val attendanceLabel = childTodayAttendance.label
  val attendanceSublabel = when (childTodayAttendance) {
    AttendanceStatus.PRESENT -> "Recorded in Morning Register"
    AttendanceStatus.ABSENT -> "Reported Absent by Class Teacher"
    AttendanceStatus.LATE -> "Marked Late Entry (08:45 AM)"
    AttendanceStatus.EXCUSED -> "Officially Excused Absence"
    AttendanceStatus.LEAVE -> "Approved Medical Leave"
  }

  val childLeaves = leaveRequests.filter { it.applicantName.contains(activeChild.name, ignoreCase = true) || it.applicantId == activeChild.id }

  val openFees = remember(children) { children.filter { it.feePendingAmount > 0 } }
  val pendingLeave = remember(leaveRequests) { leaveRequests.firstOrNull { it.status == LeaveStatus.PENDING } }
  val settledLeave = remember(leaveRequests) { leaveRequests.firstOrNull { it.status == LeaveStatus.APPROVED } }
  val needsCount = openFees.size + (if (pendingLeave != null) 1 else 0)
  val displayName = remember(currentUser.name) { currentUser.name.trim() }
  val greeting = remember {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    when {
      hour < 12 -> "Good morning"
      hour < 17 -> "Good afternoon"
      else -> "Good evening"
    }
  }
  val latestNotices = remember(notices) { notices.take(2) }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(PanelColors.Canvas)
      .testTag("parent_dashboard_list"),
    contentPadding = PaddingValues(bottom = Spacing.xl24)
  ) {
    // 0. THE HOUSEHOLD, AT A GLANCE
    item {
      PanelHero(ground = PanelColors.Lavender, blobColor = PanelColors.LavenderBlob) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(PanelColors.CardWhite)
            .clickable { onNavigateTo(Screen.GlobalSearch.route) }
            .padding(horizontal = 15.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            Icons.Default.Search,
            contentDescription = null,
            tint = PanelColors.Muted,
            modifier = Modifier.size(15.dp)
          )
          Spacer(modifier = Modifier.width(9.dp))
          Text(
            text = "Search fees, notices, teachers",
            color = PanelColors.Muted,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
          text = "$displayName · ${children.size} ${if (children.size == 1) "CHILD" else "CHILDREN"}".uppercase(),
          color = PanelColors.OnLavender.copy(alpha = 0.6f),
          fontSize = 8.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 1.3.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "$greeting, ${displayName.substringBefore(" ")}",
          color = PanelColors.OnLavender,
          fontSize = 25.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = (-1).sp,
          lineHeight = 28.sp,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          children.take(2).forEach { child ->
            val mark = classAttendanceMap["${child.classGrade}-${child.division}_today"]
              ?.studentList?.firstOrNull { it.studentId == child.id }
            Column(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(PanelColors.CardWhite)
                .padding(13.dp)
            ) {
              Text(
                text = child.name,
                color = PanelColors.Ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Spacer(modifier = Modifier.height(3.dp))
              Text(
                text = "${child.classGrade}-${child.division} · ROLL ${child.rollNumber}",
                color = PanelColors.Muted,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
              )
              Spacer(modifier = Modifier.height(8.dp))
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (mark?.status == AttendanceStatus.PRESENT) PanelColors.OnMint else PanelColors.MutedSoft)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = when {
                    mark == null -> "Register not marked"
                    mark.status == AttendanceStatus.PRESENT -> "Present today"
                    mark.status == AttendanceStatus.ABSENT -> "Absent today"
                    else -> mark.status.label
                  },
                  color = PanelColors.OnMint,
                  fontSize = 9.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1
                )
              }
            }
          }
        }
      }
    }

    // 1. WHAT NEEDS THE PARENT
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 2.dp)
      ) {
        PanelSectionLabel(
          label = "Needs you",
          trailing = if (needsCount == 1) "1 open" else "$needsCount open"
        )
      }
    }
    item {
      LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        items(openFees, key = { it.id }) { child ->
          val due = feeRecords.firstOrNull { it.studentId == child.id && it.pendingAmount > 0L }?.dueDate
          ParentNeedCard(
            ground = PanelColors.CoralWash,
            icon = Icons.Default.AccountBalanceWallet,
            iconGround = PanelColors.Coral,
            iconTint = PanelColors.OnCoral,
            label = "${child.name.substringBefore(" ").uppercase()} · FEES",
            labelColor = PanelColors.OnCoral.copy(alpha = 0.8f),
            pill = due?.takeIf { it.isNotBlank() }?.let { "DUE ${it.uppercase()}" },
            pillGround = PanelColors.Coral,
            pillTint = PanelColors.OnCoral,
            title = "${parentRupee(child.feePendingAmount)} outstanding for ${child.name.substringBefore(" ")}",
            subtitle = null,
            onClick = { onShowPaymentDialog(child.name, child.feePendingAmount) }
          )
        }
        if (pendingLeave != null) {
          item(key = "pending_leave") {
            ParentNeedCard(
              ground = PanelColors.YellowWash,
              icon = Icons.Default.EventBusy,
              iconGround = PanelColors.Yellow,
              iconTint = PanelColors.OnYellow,
              label = "LEAVE · ${firstNameOf(pendingLeave.applicantName)}",
              labelColor = PanelColors.OnYellowSoft,
              pill = "PENDING",
              pillGround = PanelColors.Yellow,
              pillTint = PanelColors.OnYellow,
              title = "${leaveTypeWord(pendingLeave.leaveType)} leave awaiting approval",
              subtitle = "${pendingLeave.startDate} to ${pendingLeave.endDate}",
              onClick = { onNavigateTo(Screen.Leaves.route) }
            )
          }
        }
      }
    }

    // 2. ALREADY SETTLED
    if (settledLeave != null) {
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 2.dp)
        ) {
          PanelSectionLabel(label = "Settled", trailing = settledLeave.leaveType)
        }
        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
          PanelCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(26.dp)
                  .clip(RoundedCornerShape(9.dp))
                  .background(PanelColors.MintWash),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  Icons.Default.Check,
                  contentDescription = null,
                  tint = PanelColors.OnMintSoft,
                  modifier = Modifier.size(14.dp)
                )
              }
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "LEAVE · ${firstNameOf(settledLeave.applicantName)}",
                color = PanelColors.Muted,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp,
                maxLines = 1,
                modifier = Modifier.weight(1f)
              )
              PanelChip(text = "approved", ground = PanelColors.MintWash, onGround = PanelColors.OnMintSoft)
              Spacer(modifier = Modifier.width(4.dp))
              Icon(
                Icons.Default.KeyboardArrowRight,
                contentDescription = null,
                tint = PanelColors.MutedSoft,
                modifier = Modifier.size(16.dp)
              )
            }
            Spacer(modifier = Modifier.height(7.dp))
            Text(
              text = "${leaveTypeWord(settledLeave.leaveType)} leave approved",
              color = PanelColors.Ink,
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
              text = if (settledLeave.approverRemark.isNotBlank()) settledLeave.approverRemark else "${settledLeave.startDate} to ${settledLeave.endDate}",
              color = PanelColors.Muted,
              fontSize = 9.5.sp,
              fontWeight = FontWeight.Medium,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }
    }


    // 3. SELF SERVICE
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 2.dp)
      ) {
        PanelSectionLabel(label = "Self service", trailing = "four")
      }
      Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          ParentTile("Fee ledger", PanelColors.CoralWash, PanelColors.OnCoral, Icons.Default.AccountBalanceWallet, PanelColors.Coral, PanelColors.OnCoral, Modifier.weight(1f)) {
            onNavigateTo(Screen.Fees.route)
          }
          ParentTile("Apply leave", PanelColors.LavenderWash, PanelColors.OnLavender, Icons.Default.CalendarMonth, PanelColors.Lavender, PanelColors.OnLavender, Modifier.weight(1f), onShowApplyLeave)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          ParentTile("Report card", PanelColors.YellowWash, PanelColors.OnYellowSoft, Icons.Default.FactCheck, PanelColors.Yellow, PanelColors.OnYellow, Modifier.weight(1f)) {
            onNavigateTo(Screen.ReportCard.route)
          }
          ParentTile("Timetable", PanelColors.MintWash, PanelColors.OnMintSoft, Icons.Default.DateRange, PanelColors.Mint, PanelColors.OnMintSoft, Modifier.weight(1f)) {
            onNavigateTo(Screen.Timetable.route)
          }
        }
      }
    }

    // 4. FROM SCHOOL
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 2.dp)
      ) {
        PanelSectionLabel(
          label = "From school",
          trailing = if (latestNotices.size == 1) "1 notice" else "${latestNotices.size} notices"
        )
      }
    }
    if (latestNotices.isEmpty()) {
      item {
        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
          PanelCard {
            Text(
              text = "Nothing from school yet.",
              color = PanelColors.Muted,
              fontSize = 11.sp,
              fontWeight = FontWeight.Medium
            )
          }
        }
      }
    } else {
      items(latestNotices, key = { it.id }) { notice ->
        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
          PanelCard {
            Text(
              text = notice.title,
              color = PanelColors.Ink,
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
              text = "${notice.publishedDate} · ${notice.authorName}",
              color = PanelColors.Muted,
              fontSize = 9.5.sp,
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

/** One of the four things a parent can do for themselves. */
@Composable
private fun ParentTile(
  label: String,
  ground: Color,
  onGround: Color,
  icon: ImageVector,
  iconGround: Color,
  iconTint: Color,
  modifier: Modifier = Modifier,
  onClick: () -> Unit
) {
  Row(
    modifier = modifier
      .clip(RoundedCornerShape(20.dp))
      .background(ground)
      .clickable(onClick = onClick)
      .padding(horizontal = 11.dp, vertical = 11.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(34.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(iconGround),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(17.dp)
      )
    }
    Spacer(modifier = Modifier.width(9.dp))
    Text(
      text = label,
      color = onGround,
      fontSize = 11.5.sp,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f)
    )
    Icon(
      Icons.Default.KeyboardArrowRight,
      contentDescription = null,
      tint = onGround.copy(alpha = 0.45f),
      modifier = Modifier.size(15.dp)
    )
  }
}

/** One card of the needs deck: icon, label, pill, chevron, title. */
@Composable
private fun ParentNeedCard(
  ground: Color,
  icon: ImageVector,
  iconGround: Color,
  iconTint: Color,
  label: String,
  labelColor: Color,
  pill: String?,
  pillGround: Color,
  pillTint: Color,
  title: String,
  subtitle: String?,
  onClick: () -> Unit
) {
  Column(
    modifier = Modifier
      .width(300.dp)
      .clip(RoundedCornerShape(24.dp))
      .background(ground)
      .clickable(onClick = onClick)
      .padding(16.dp)
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier = Modifier
          .size(24.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(iconGround),
        contentAlignment = Alignment.Center
      ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(13.dp))
      }
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = label,
        color = labelColor,
        fontSize = 7.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.9.sp,
        maxLines = 1,
        modifier = Modifier.weight(1f)
      )
      if (pill != null) {
        PanelChip(text = pill, ground = pillGround, onGround = pillTint)
        Spacer(modifier = Modifier.width(4.dp))
      }
      Icon(
        Icons.Default.KeyboardArrowRight,
        contentDescription = null,
        tint = labelColor,
        modifier = Modifier.size(16.dp)
      )
    }
    Spacer(modifier = Modifier.height(9.dp))
    Text(
      text = title,
      color = PanelColors.Ink,
      fontSize = 15.sp,
      fontWeight = FontWeight.Bold,
      letterSpacing = (-0.5).sp,
      maxLines = 2,
      overflow = TextOverflow.Ellipsis
    )
    if (subtitle != null) {
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = subtitle,
        color = PanelColors.Muted,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

/** "Mrs. Sharma" -> "SHARMA", "Aarav Patel" -> "AARAV". */
private fun firstNameOf(full: String): String {
  val honorifics = setOf("mr.", "mrs.", "ms.", "dr.", "miss", "master")
  val parts = full.trim().substringBefore(" (").split(" ").filter { it.isNotBlank() }
  val name = parts.firstOrNull { it.lowercase() !in honorifics } ?: parts.firstOrNull() ?: full.trim()
  return name.uppercase()
}

/** Leave types already end in "Leave"; adding the word again reads wrong. */
private fun leaveTypeWord(type: String): String =
  type.replace(Regex("(?i)\\s*leave\\s*$"), "").trim().ifBlank { "Leave" }

/** Fees are stored in paise, the same as the rest of the ledger. */
private fun parentRupee(amount: Long): String =
  "₹" + String.format(Locale.US, "%,d", amount / 100)
