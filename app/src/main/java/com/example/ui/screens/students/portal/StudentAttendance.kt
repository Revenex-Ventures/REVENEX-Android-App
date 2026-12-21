package com.example.ui.screens.students.portal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.data.repository.ErpDataRepository
import com.example.ui.components.*
import com.example.ui.theme.*
import java.time.*
import java.time.format.DateTimeFormatter

internal data class StudentRegisterEntry(val date: LocalDate, val session: String, val status: AttendanceStatus)

internal fun studentAttendanceEntries(
  student: Student,
  records: List<ClassAttendanceRecord>,
  today: LocalDate = studentToday()
): List<StudentRegisterEntry> = records.filter {
  it.schoolId == student.schoolId &&
    it.sessionId == student.sessionId &&
    it.classGrade == student.classGrade &&
    it.division == student.division
}.mapNotNull { record ->
  val day = studentDate(record.date) ?: return@mapNotNull null
  if (day.isAfter(today)) return@mapNotNull null
  record.studentList.firstOrNull { it.studentId == student.id }?.let {
    StudentRegisterEntry(day, record.sessionSlot, it.status)
  }
}.distinctBy { it.date to it.session }.sortedByDescending { it.date }

/**
 * Schedule-caliber Attendance screen (Light & Dark):
 *  - Full-bleed curved parabolic Mint header band with live ring & 3-stat pills
 *  - Month navigation arrows right inside the band
 *  - Elevated rounded calendar with circular status badges & today indicator ring
 *  - Airy session timeline rail underneath
 */
@Composable fun StudentAttendance(repository: ErpDataRepository) {
  val dark = LocalStudentDark.current
  val palette = panelPalette(dark)
  val student = ownStudent(repository)
  val registers by repository.classAttendance.collectAsState()
  if (student == null) {
    EmptyStateView("Student link unavailable", "Attendance requires your verified student record.")
    return
  }

  var monthValue by rememberSaveable(student.id) { mutableStateOf(YearMonth.from(studentToday()).toString()) }
  val month = YearMonth.parse(monthValue)
  val all = studentAttendanceEntries(student, registers.values.toList())
  val entries = all.filter { YearMonth.from(it.date) == month }
  var selected by remember { mutableStateOf<LocalDate?>(null) }

  selected?.let { day ->
    AlertDialog(
      onDismissRequest = { selected = null },
      title = { Text(day.toString(), fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm8)) {
          val details = entries.filter { it.date == day }
          if (details.isEmpty()) Text("No recorded attendance.", fontFamily = PanelFontFamily)
          details.forEach { Text("${it.session}: ${it.status.label}", fontFamily = PanelFontFamily) }
        }
      },
      confirmButton = { TextButton(onClick = { selected = null }) { Text("Close") } }
    )
  }

  val present = entries.count { it.status in setOf(AttendanceStatus.PRESENT, AttendanceStatus.LATE, AttendanceStatus.EXCUSED) }
  val absent = entries.count { it.status == AttendanceStatus.ABSENT }
  val leave = entries.count { it.status == AttendanceStatus.LEAVE }
  val pct = if (entries.isEmpty()) 0 else (present * 100 / entries.size)
  val today = studentToday()
  val back = LocalWorkspaceBack.current

  val bandBg = if (dark) Color(0xFF163829) else Color(0xFFA8E6C1)
  val bandBlob = if (dark) Color(0xFF214E3A) else Color(0xFFC5F2D7)
  val bandInk = if (dark) Color(0xFFECFAF1) else Color(0xFF0E3924)
  val bandMuted = if (dark) Color(0xFFA9D9BF) else Color(0xFF1B5B3C)
  val ringTrack = if (dark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.50f)
  val ringFill = if (dark) PanelColors.Mint else Color(0xFF0E5E3A)

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .testTag("student_attendance"),
    contentPadding = PaddingValues(bottom = 116.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // 1. Curved parabolic Mint header band with live month selector & ring
    item {
      Box(modifier = Modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.matchParentSize()) {
          val sagitta = 26.dp.toPx()
          val w = size.width
          val h = size.height
          val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, h)
            quadraticTo(w / 2f, h - sagitta * 2f, 0f, h)
            close()
          }
          drawPath(path, color = bandBg)
          clipPath(path) {
            drawCircle(color = bandBlob.copy(alpha = 0.72f), radius = w * 0.34f, center = Offset(w * 0.88f, h * 0.16f))
          }
        }

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 36.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            if (back != null) {
              Surface(
                onClick = back,
                shape = RoundedCornerShape(12.dp),
                color = if (dark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.65f),
                modifier = Modifier.size(38.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", Modifier.size(19.dp), tint = bandInk)
                }
              }
            }
            Column(Modifier.weight(1f)) {
              Text("ATTENDANCE", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.5.sp, letterSpacing = 0.9.sp, color = bandMuted)
              Text("Showing up counts.", fontFamily = PanelFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = bandInk)
            }
          }

          // Centered month switcher pill
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = CircleShape,
            color = if (dark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.60f)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              IconButton(onClick = { monthValue = month.minusMonths(1).toString() }) {
                Icon(Icons.Outlined.ChevronLeft, "Previous month", tint = bandInk)
              }
              Text(
                month.format(DateTimeFormatter.ofPattern("MMMM uuuu")),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                color = bandInk
              )
              IconButton(onClick = { monthValue = month.plusMonths(1).toString() }) {
                Icon(Icons.Outlined.ChevronRight, "Next month", tint = bandInk)
              }
            }
          }

          // Live attendance ring + Present / Absent / Leave pills
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
          ) {
            Box(modifier = Modifier.size(92.dp), contentAlignment = Alignment.Center) {
              Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                val strokeW = 9.dp.toPx()
                val arcSize = Size(size.width - strokeW, size.height - strokeW)
                val topLeft = Offset(strokeW / 2f, strokeW / 2f)
                drawArc(ringTrack, 0f, 360f, false, topLeft, arcSize, style = Stroke(strokeW, cap = StrokeCap.Round))
                if (entries.isNotEmpty()) {
                  drawArc(ringFill, -90f, (360f * pct / 100f).coerceAtLeast(8f), false, topLeft, arcSize, style = Stroke(strokeW, cap = StrokeCap.Round))
                }
              }
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                  if (entries.isEmpty()) "—" else "$pct%",
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 21.sp,
                  color = bandInk
                )
                Text("PRESENT", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold, fontSize = 7.5.sp, letterSpacing = 0.5.sp, color = bandMuted)
              }
            }
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              AttendStatBox("PRESENT", present.toString(), bandInk, bandMuted, dark, Modifier.weight(1f))
              AttendStatBox("ABSENT", absent.toString(), bandInk, bandMuted, dark, Modifier.weight(1f))
              AttendStatBox("LEAVE", leave.toString(), bandInk, bandMuted, dark, Modifier.weight(1f))
            }
          }
        }
      }
    }

    // 2. Elevated floating calendar card
    item {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(22.dp),
          color = palette.card,
          border = BorderStroke(1.dp, palette.hairline)
        ) {
          Box(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 12.dp, horizontal = 8.dp)) {
            Column(Modifier.widthIn(min = 336.dp)) {
              Row(Modifier.padding(bottom = 6.dp)) {
                listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                  Text(
                    d,
                    modifier = Modifier.width(48.dp),
                    fontFamily = PanelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = palette.muted,
                    textAlign = TextAlign.Center
                  )
                }
              }
              val cells = (1 until month.atDay(1).dayOfWeek.value).map { 0 } + (1..month.lengthOfMonth()).toList()
              cells.chunked(7).forEach { week ->
                Row {
                  week.forEach { day ->
                    if (day == 0) Spacer(Modifier.size(48.dp)) else {
                      val date = month.atDay(day)
                      val isToday = date == today
                      val statuses = entries.filter { it.date == date }.map { it.status }
                      val status = when {
                        AttendanceStatus.ABSENT in statuses -> AttendanceStatus.ABSENT
                        AttendanceStatus.LEAVE in statuses -> AttendanceStatus.LEAVE
                        statuses.isNotEmpty() -> statuses.first()
                        else -> null
                      }
                      val circleBg = when (status) {
                        AttendanceStatus.ABSENT -> palette.coralWash
                        AttendanceStatus.LEAVE, AttendanceStatus.LATE -> palette.lavenderWash
                        null -> Color.Transparent
                        else -> palette.mintWash
                      }
                      val textInk = when (status) {
                        AttendanceStatus.ABSENT -> palette.onCoral
                        AttendanceStatus.LEAVE, AttendanceStatus.LATE -> palette.onLavender
                        null -> if (date.isAfter(today)) palette.mutedSoft else palette.ink
                        else -> palette.onMint
                      }
                      val ringBorder = when {
                        isToday -> BorderStroke(2.dp, if (dark) PanelColors.Yellow else Color(0xFF17161A))
                        status == AttendanceStatus.ABSENT -> BorderStroke(1.dp, palette.coral.copy(alpha = 0.6f))
                        status != null -> BorderStroke(1.dp, palette.mint.copy(alpha = 0.55f))
                        else -> null
                      }
                      Surface(
                        onClick = { selected = date },
                        enabled = !date.isAfter(today),
                        modifier = Modifier
                          .size(48.dp)
                          .semantics { contentDescription = "$date: ${status?.label ?: "No recorded attendance"}" },
                        shape = CircleShape,
                        color = Color.Transparent
                      ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                          Surface(
                            modifier = Modifier.size(36.dp),
                            shape = CircleShape,
                            color = circleBg,
                            border = ringBorder
                          ) {
                            Box(contentAlignment = Alignment.Center) {
                              Text(
                                day.toString(),
                                fontFamily = PanelFontFamily,
                                fontWeight = if (status != null || isToday) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp,
                                color = textInk
                              )
                            }
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }

        // Compact dot legend
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          LegendDot("Present", palette.mint, palette)
          LegendDot("Absent", palette.coral, palette)
          LegendDot("Leave", palette.lavender, palette)
        }
      }
    }

    // 3. Airy Recent Attendance Timeline (matching Home/Schedule rail rhythm)
    item {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        PanelSectionHeader(
          title = "Session log",
          palette = palette,
          actionLabel = if (entries.size == 1) "1 ENTRY" else "${entries.size} ENTRIES",
          onAction = {}
        )
        Text(
          "Read only · tap any date above for details.",
          fontFamily = PanelFontFamily,
          fontSize = 11.5.sp,
          color = palette.muted
        )
        Spacer(Modifier.height(4.dp))
        if (entries.isEmpty()) {
          PanelInfoCard(palette = palette) {
            Text(
              "No recorded attendance for this month.",
              modifier = Modifier.padding(16.dp),
              fontFamily = PanelFontFamily,
              fontSize = 13.sp,
              color = palette.muted
            )
          }
        }
      }
    }

    itemsIndexed(entries, key = { _, it -> "${it.date}_${it.session}" }) { index, entry ->
      val isFirst = index == 0
      val isLast = index == entries.lastIndex
      val isAbsent = entry.status == AttendanceStatus.ABSENT
      val isLeave = entry.status == AttendanceStatus.LEAVE || entry.status == AttendanceStatus.LATE
      val dotColor = when {
        isAbsent -> palette.coral
        isLeave -> palette.lavender
        else -> palette.mint
      }
      val badgeBg = when {
        isAbsent -> palette.coralWash
        isLeave -> palette.lavenderWash
        else -> palette.mintWash
      }
      val badgeInk = when {
        isAbsent -> palette.onCoral
        isLeave -> palette.onLavender
        else -> palette.onMint
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp)
          .height(IntrinsicSize.Min)
          .drawBehind {
            val x = 14.dp.toPx()
            val cy = size.height / 2f
            val strokeW = 1.8.dp.toPx()
            val gap = 7.dp.toPx()
            if (!isFirst && cy - gap > 0f) {
              drawLine(palette.railLine, Offset(x, 0f), Offset(x, cy - gap), strokeWidth = strokeW, cap = StrokeCap.Round)
            }
            if (!isLast && cy + gap < size.height) {
              drawLine(palette.railLine, Offset(x, cy + gap), Offset(x, size.height), strokeWidth = strokeW, cap = StrokeCap.Round)
            }
            drawCircle(dotColor, radius = 5.dp.toPx(), center = Offset(x, cy))
          },
        verticalAlignment = Alignment.CenterVertically
      ) {
        Spacer(Modifier.width(30.dp))
        Surface(
          modifier = Modifier.weight(1f).padding(vertical = 4.dp),
          shape = RoundedCornerShape(16.dp),
          color = palette.card,
          border = BorderStroke(1.dp, palette.hairline)
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
              Text(
                entry.date.format(DateTimeFormatter.ofPattern("EEE, d MMM uuuu")),
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                color = palette.ink
              )
              Text(entry.session, fontFamily = PanelFontFamily, fontSize = 11.5.sp, color = palette.muted)
            }
            Surface(shape = CircleShape, color = badgeBg) {
              Text(
                entry.status.label,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = badgeInk
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AttendStatBox(
  label: String,
  value: String,
  ink: Color,
  muted: Color,
  dark: Boolean,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = if (dark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.56f)
  ) {
    Column(
      modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
      Text(value, fontFamily = PanelFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = ink)
      Text(label, fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold, fontSize = 7.5.sp, letterSpacing = 0.4.sp, color = muted, maxLines = 1)
    }
  }
}

@Composable
private fun LegendDot(label: String, color: Color, palette: PanelThemePalette) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    Box(Modifier.size(8.dp).clip(CircleShape).background(color))
    Text(label, fontFamily = PanelFontFamily, fontWeight = FontWeight.Medium, fontSize = 11.5.sp, color = palette.muted)
  }
}
