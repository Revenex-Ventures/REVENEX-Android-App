package com.example.ui.screens.students.portal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.Student
import com.example.data.model.TimetableSlot
import com.example.ui.navigation.Screen
import com.example.ui.theme.PanelDims
import com.example.ui.theme.PanelFontFamily
import com.example.ui.theme.PanelThemePalette
import com.example.ui.theme.panelPalette
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

internal data class StudentPanelTask(
  val id: String,
  val title: String,
  val subject: String,
  val dueDate: String
)

internal data class StudentPanelNotice(
  val id: String,
  val title: String,
  val publishedDate: String
)

private data class PanelShortcutItem(
  val title: String,
  val icon: ImageVector,
  val route: String,
  val wash: Color,
  val badge: Color,
  val iconTint: Color,
  val tag: String
)

/**
 * Redesigned Student Home built on PanelPalette (supporting both Light and Dark).
 * Strictly uses real authorized student data — never invents ranks, teachers, or counts.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun StudentPanelHome(
  student: Student,
  attendanceRate: String,
  pending: List<StudentPanelTask>,
  todaySlots: List<TimetableSlot>,
  notice: StudentPanelNotice?,
  today: LocalDate,
  now: ZonedDateTime,
  dark: Boolean,
  navigate: (String) -> Unit
) {
  val palette = panelPalette(dark)
  val fontScale = LocalDensity.current.fontScale
  val firstName = student.name.substringBefore(' ')
  val sortedSlots = todaySlots.sortedWith(
    compareBy<TimetableSlot> { studentLessonTime(it.startTime) ?: LocalTime.MAX }.thenBy { it.periodNumber }
  )
  val liveIndex = sortedSlots.indexOfFirst {
    studentLessonProgress(today, now, it.startTime, it.endTime)?.phase == StudentLessonPhase.LIVE
  }
  val nextIndex = if (liveIndex >= 0) {
    (liveIndex + 1).takeIf { it < sortedSlots.size } ?: -1
  } else {
    sortedSlots.indexOfFirst {
      studentLessonProgress(today, now, it.startTime, it.endTime)?.phase == StudentLessonPhase.UPCOMING
    }
  }
  val overline = if (liveIndex >= 0) {
    "PERIOD ${liveIndex + 1} OF ${sortedSlots.size}  ·  CLASS ${student.fullClass}"
  } else if (sortedSlots.isNotEmpty()) {
    "${sortedSlots.size} PERIODS TODAY  ·  CLASS ${student.fullClass}"
  } else {
    "CLASS ${student.fullClass}  ·  ROLL ${student.rollNumber}"
  }

  val shortcuts = listOf(
    PanelShortcutItem("Assignments", StudentIcons.Clipboard, Screen.Homework.route, palette.lavenderWash, palette.lavender, palette.onLavender, "student_module_assignments"),
    PanelShortcutItem("Exams", Icons.Outlined.Description, Screen.Exams.route, palette.yellowWash, palette.yellow, Color(0xFF3A2A00), "student_module_exams"),
    PanelShortcutItem("Notices", Icons.Outlined.Notifications, Screen.Notices.route, palette.lavenderWash, palette.lavender, palette.onLavender, "student_module_notices"),
    PanelShortcutItem("Results", StudentIcons.Results, Screen.ReportCard.route, palette.mintWash, palette.mint, Color(0xFF0F3B26), "student_module_results"),
    PanelShortcutItem("Library", StudentIcons.Book, Screen.Library.route, palette.mintWash, palette.mint, Color(0xFF0F3B26), "student_module_library"),
    PanelShortcutItem("Fees", StudentIcons.Wallet, Screen.Fees.route, palette.coralWash, palette.coral, Color(0xFF7D2A10), "family_fee_accounts"),
    PanelShortcutItem("Attendance", StudentIcons.Calendar, Screen.Attendance.route, palette.yellowWash, palette.yellow, Color(0xFF3A2A00), "student_module_attendance"),
    PanelShortcutItem("Resources", Icons.Outlined.FolderOpen, Screen.StudyMaterial.route, palette.coralWash, palette.coral, Color(0xFF7D2A10), "student_module_resources")
  )

  val density = LocalDensity.current
  val navClearancePx = remember(density) { with(density) { 112.dp.toPx() } }
  val bringIntoViewSpec = remember(navClearancePx) {
    object : BringIntoViewSpec {
      override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val visibleBottom = (containerSize - navClearancePx).coerceAtLeast(0f)
        val trailingEdge = offset + size
        return when {
          offset >= 0f && trailingEdge <= visibleBottom -> 0f
          size > visibleBottom -> offset
          trailingEdge > visibleBottom -> trailingEdge - visibleBottom
          else -> offset
        }
      }
    }
  }

  CompositionLocalProvider(LocalBringIntoViewSpec provides bringIntoViewSpec) {
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .testTag("student_dashboard_list"),
    contentPadding = PaddingValues(bottom = 114.dp)
  ) {
    // Keep the fixed five-section home layout composed together so scrolling and
    // accessibility/focus navigation can always reach shortcuts regardless of class count.
    item {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
    // 1. Full-bleed Lavender Hero with organic blob, search pill, greeting & real stats.
      StudentHeroHeader(
        dateLabel = today.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.US)).uppercase(Locale.US),
        overline = overline,
        greeting = "${panelGreeting(now)}, $firstName",
        rollNumber = student.rollNumber,
        attendanceRate = attendanceRate,
        pendingCount = pending.size,
        palette = palette,
        onSearch = { navigate(Screen.GlobalSearch.route) },
        onOpenCard = { navigate(Screen.StudentIdentity.route) },
        onOpenAttendance = { navigate(Screen.Attendance.route) },
        onOpenTasks = { navigate(Screen.Homework.route) }
      )

    // 2. Horizontal scrollable assignment alert strip (real overdue/due-soon items).
      if (pending.isEmpty()) {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
          shape = RoundedCornerShape(18.dp),
          color = palette.mintWash,
          border = BorderStroke(1.dp, palette.mint.copy(alpha = 0.45f))
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Surface(shape = CircleShape, color = palette.mint) {
              Icon(
                Icons.Outlined.CheckCircle,
                contentDescription = null,
                modifier = Modifier.padding(6.dp).size(18.dp),
                tint = Color(0xFF0F3B26)
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                "ALL CAUGHT UP",
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.8.sp,
                color = palette.onMint
              )
              Text(
                "No pending assignments right now.",
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = palette.ink
              )
            }
          }
        }
      } else {
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          itemsIndexed(pending, key = { _, item -> item.id }) { _, assignment ->
            val due = studentDate(assignment.dueDate)
            val daysUntil = due?.let { ChronoUnit.DAYS.between(today, it) }
            val isVeryUrgent = daysUntil != null && daysUntil <= 1L
            val isMediumUrgent = daysUntil != null && daysUntil in 2L..4L

            // Solid urgency palette: coral-red only when overdue or very near due (<= 1 day),
            // warm orange for 2-4 days left, signature yellow when there is more time.
            val bg = when {
              isVeryUrgent -> if (palette.isDark) Color(0xFFA63D31) else Color(0xFFE05A47)
              isMediumUrgent -> if (palette.isDark) Color(0xFFB8661B) else Color(0xFFF69E3D)
              else -> if (palette.isDark) Color(0xFFD0A320) else Color(0xFFFFD84D)
            }
            val blobColor = when {
              isVeryUrgent -> if (palette.isDark) Color(0xFFBE4D3F) else Color(0xFFEC7462)
              isMediumUrgent -> if (palette.isDark) Color(0xFFCF7B2C) else Color(0xFFFFB45C)
              else -> if (palette.isDark) Color(0xFFE1B73B) else Color(0xFFFFE57D)
            }
            val titleInk = when {
              isVeryUrgent -> Color.White
              isMediumUrgent -> if (palette.isDark) Color(0xFFFFF6ED) else Color(0xFF331800)
              else -> Color(0xFF2E2100)
            }
            val metaInk = when {
              isVeryUrgent -> Color(0xFFFFE5E0)
              isMediumUrgent -> if (palette.isDark) Color(0xFFFFE3C2) else Color(0xFF5C2D00)
              else -> Color(0xFF5C4300)
            }
            val buttonBg = if (isVeryUrgent) Color(0xFF17161A) else Color(0xFF17161A)
            val buttonInk = Color.White

            val statusLabel = when {
              daysUntil == null -> "DUE SOON"
              daysUntil < -1L -> "${-daysUntil} DAYS LATE"
              daysUntil == -1L -> "1 DAY LATE"
              daysUntil == 0L -> "DUE TODAY"
              daysUntil == 1L -> "DUE TOMORROW"
              else -> "DUE IN $daysUntil DAYS"
            }

            Surface(
              onClick = { navigate(Screen.StudentAssignment.createRoute(assignment.id)) },
              modifier = Modifier.widthIn(min = 304.dp, max = 330.dp).clip(RoundedCornerShape(20.dp)),
              shape = RoundedCornerShape(20.dp),
              color = bg,
              shadowElevation = if (palette.isDark) 0.dp else 2.dp
            ) {
              Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))) {
                // Hero-style soft organic background blobs inside the solid task card.
                Canvas(modifier = Modifier.matchParentSize()) {
                  drawCircle(
                    color = blobColor.copy(alpha = 0.72f),
                    radius = size.height * 0.95f,
                    center = Offset(size.width * 0.88f, size.height * 0.18f)
                  )
                  drawCircle(
                    color = blobColor.copy(alpha = 0.45f),
                    radius = size.height * 0.65f,
                    center = Offset(size.width * 0.16f, size.height * 1.1f)
                  )
                }
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                  Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                  ) {
                    Text(
                      "${assignment.subject.uppercase(Locale.US)}  ·  $statusLabel",
                      fontFamily = PanelFontFamily,
                      fontWeight = FontWeight.Bold,
                      fontSize = 10.sp,
                      letterSpacing = 0.7.sp,
                      color = metaInk,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Text(
                      assignment.title,
                      fontFamily = PanelFontFamily,
                      fontWeight = FontWeight.ExtraBold,
                      fontSize = 14.5.sp,
                      color = titleInk,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                  Surface(
                    shape = CircleShape,
                    color = buttonBg
                  ) {
                    Text(
                      "Open",
                      modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                      fontFamily = PanelFontFamily,
                      fontWeight = FontWeight.SemiBold,
                      fontSize = 12.sp,
                      color = buttonInk
                    )
                  }
                }
              }
            }
          }
        }
      }

    // 3. Today's Timeline
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            "Today",
            fontFamily = PanelFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 18.sp,
            color = palette.ink
          )
          Text(
            if (sortedSlots.isNotEmpty()) "${sortedSlots.size} PERIODS" else "VIEW TIMETABLE",
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .clickable { navigate(Screen.Timetable.route) }
              .padding(horizontal = 4.dp, vertical = 2.dp),
            fontFamily = PanelFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 0.8.sp,
            color = palette.muted
          )
        }

        if (sortedSlots.isEmpty()) {
          Surface(
            onClick = { navigate(Screen.Timetable.route) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = palette.card,
            border = BorderStroke(1.dp, palette.hairline)
          ) {
            Row(
              modifier = Modifier.padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Surface(shape = CircleShape, color = palette.lavenderWash) {
                Icon(
                  StudentIcons.Calendar,
                  contentDescription = null,
                  modifier = Modifier.padding(10.dp).size(20.dp),
                  tint = palette.onLavender
                )
              }
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  "No classes scheduled today",
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 15.sp,
                  color = palette.ink
                )
                Text(
                  "Tap to view your full weekly timetable",
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.Normal,
                  fontSize = 13.sp,
                  color = palette.muted
                )
              }
              Icon(Icons.Outlined.ChevronRight, null, tint = palette.muted)
            }
          }
        } else {
          // Show every period of the day directly on Home with generous breathing room.
          Column(modifier = Modifier.fillMaxWidth()) {
            sortedSlots.forEachIndexed { index, slot ->
              val progress = studentLessonProgress(today, now, slot.startTime, slot.endTime)
              val isLive = index == liveIndex
              val isNext = index == nextIndex
              val isEnded = progress?.phase == StudentLessonPhase.ENDED
              val minutesLeft = if (isLive) {
                studentLessonTime(slot.endTime)?.let { endTime ->
                  val endInstant = today.atTime(endTime).atZone(ZoneId.of("Asia/Kolkata")).toInstant()
                  Duration.between(now.toInstant(), endInstant).toMinutes().coerceAtLeast(1L)
                }
              } else null
              val startLabel = studentLessonTime(slot.startTime)
                ?.format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))
                ?: slot.startTime

              StudentHomeTimelineRow(
                timeLabel = startLabel,
                slot = slot,
                isFirst = index == 0,
                isLast = index == sortedSlots.lastIndex,
                isLive = isLive,
                isNext = isNext,
                isEnded = isEnded,
                progressFraction = progress?.fraction ?: 0f,
                minutesLeft = minutesLeft,
                palette = palette,
                onClick = { navigate(Screen.Timetable.route) }
              )
            }
          }
        }
      }

    // 4. Short cuts 2-column tinted grid
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Text(
          "Short cuts",
          fontFamily = PanelFontFamily,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 17.sp,
          color = palette.ink
        )
        val columns = if (fontScale > 1.35f) 1 else 2
        shortcuts.chunked(columns).forEach { row ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            row.forEach { item ->
              Surface(
                onClick = { navigate(item.route) },
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 58.dp)
                  .testTag(item.tag)
                  .semantics { role = Role.Button },
                shape = RoundedCornerShape(16.dp),
                color = item.wash,
                border = BorderStroke(1.dp, item.badge.copy(alpha = if (palette.isDark) 0.25f else 0.35f))
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = item.badge
                  ) {
                    Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                      Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = item.iconTint
                      )
                    }
                  }
                  Text(
                    item.title,
                    modifier = Modifier.weight(1f),
                    fontFamily = PanelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                  Icon(
                    Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = palette.muted
                  )
                }
              }
            }
            if (columns == 2 && row.size == 1) Spacer(Modifier.weight(1f))
          }
        }
      }

    // 5. Latest School Notice
    if (notice != null) {
        Surface(
          onClick = { navigate(Screen.StudentNotice.createRoute(notice.id)) },
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
          shape = RoundedCornerShape(18.dp),
          color = palette.card,
          border = BorderStroke(1.dp, palette.hairline)
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Surface(shape = RoundedCornerShape(12.dp), color = palette.yellowWash) {
              Icon(
                Icons.Outlined.Campaign,
                contentDescription = null,
                modifier = Modifier.padding(9.dp).size(20.dp),
                tint = palette.onYellow
              )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                "LATEST NOTICE",
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.7.sp,
                color = palette.muted
              )
              Text(
                notice.title,
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                notice.publishedDate,
                fontFamily = PanelFontFamily,
                fontSize = 12.sp,
                color = palette.muted
              )
            }
            Icon(Icons.Outlined.ChevronRight, null, tint = palette.muted)
          }
        }
      }
      }
    }
  }
  }
}

@Composable
private fun StudentHeroHeader(
  dateLabel: String,
  overline: String,
  greeting: String,
  rollNumber: Int,
  attendanceRate: String,
  pendingCount: Int,
  palette: PanelThemePalette,
  onSearch: () -> Unit,
  onOpenCard: () -> Unit,
  onOpenAttendance: () -> Unit,
  onOpenTasks: () -> Unit
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(bottomStart = PanelDims.heroBottomRadius, bottomEnd = PanelDims.heroBottomRadius))
      .background(palette.hero)
  ) {
    // Decorative soft geometric blobs matching the approved panel hero aesthetic.
    Canvas(modifier = Modifier.matchParentSize()) {
      drawCircle(
        color = palette.heroBlob,
        radius = size.width * 0.42f,
        center = Offset(size.width * 0.88f, size.height * 0.14f)
      )
      drawCircle(
        color = palette.heroBlob.copy(alpha = 0.65f),
        radius = size.width * 0.34f,
        center = Offset(size.width * 0.82f, size.height * 0.92f)
      )
      drawCircle(
        color = palette.heroBlob.copy(alpha = 0.40f),
        radius = size.width * 0.20f,
        center = Offset(size.width * 0.08f, size.height * 0.28f)
      )
    }

    // Transparent student characters illustration anchored cleanly on the bottom-right.
    Image(
      painter = painterResource(id = R.drawable.student_hero_characters),
      contentDescription = null,
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(end = 8.dp, bottom = 2.dp)
        .width(166.dp)
        .height(108.dp),
      contentScale = ContentScale.Fit
    )

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 12.dp),
      verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
      // Top-right date label
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
      ) {
        Text(
          dateLabel,
          fontFamily = PanelFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 10.sp,
          letterSpacing = 0.9.sp,
          color = palette.onHeroMuted
        )
      }

      // Rounded pill search bar
      Surface(
        onClick = onSearch,
        modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp),
        shape = RoundedCornerShape(24.dp),
        color = palette.searchBg,
        shadowElevation = if (palette.isDark) 0.dp else 2.dp
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Icon(
            Icons.Outlined.Search,
            contentDescription = "Search",
            modifier = Modifier.size(18.dp),
            tint = palette.searchIcon
          )
          Text(
            "Search homework, timetable, notices",
            fontFamily = PanelFontFamily,
            fontSize = 13.sp,
            color = palette.searchText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      // Overline + Greeting + Action Pill
      Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
          overline,
          fontFamily = PanelFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 9.5.sp,
          letterSpacing = 0.9.sp,
          color = palette.onHeroMuted
        )
        Text(
          greeting,
          fontFamily = PanelFontFamily,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 26.sp,
          lineHeight = 29.sp,
          letterSpacing = (-0.6).sp,
          color = palette.onHero
        )
      }

      // Dark/yellow ID card pill button
      Surface(
        onClick = onOpenCard,
        shape = CircleShape,
        color = palette.heroButtonBg
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
          Icon(
            Icons.Outlined.Badge,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = palette.heroButtonText
          )
          Text(
            "View my card",
            fontFamily = PanelFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.5.sp,
            color = palette.heroButtonText
          )
        }
      }

      // Real stats row (Roll, Attendance, Tasks due — zero invented rank)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.Bottom
      ) {
        HeroStat(value = rollNumber.toString(), label = "ROLL", palette = palette)
        HeroStat(
          value = attendanceRate,
          label = "ATTENDANCE",
          palette = palette,
          onClick = onOpenAttendance
        )
        HeroStat(
          value = pendingCount.toString(),
          label = "TASKS DUE",
          palette = palette,
          onClick = onOpenTasks
        )
      }
    }
  }
}

@Composable
private fun HeroStat(
  value: String,
  label: String,
  palette: PanelThemePalette,
  onClick: (() -> Unit)? = null
) {
  val mod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
  Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(1.dp)) {
    Text(
      value,
      fontFamily = PanelFontFamily,
      fontWeight = FontWeight.ExtraBold,
      fontSize = 23.sp,
      lineHeight = 25.sp,
      color = palette.onHero
    )
    Text(
      label,
      fontFamily = PanelFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 9.sp,
      letterSpacing = 0.8.sp,
      color = palette.onHeroMuted
    )
  }
}

@Composable
private fun StudentHomeTimelineRow(
  timeLabel: String,
  slot: TimetableSlot,
  isFirst: Boolean,
  isLast: Boolean,
  isLive: Boolean,
  isNext: Boolean,
  isEnded: Boolean,
  progressFraction: Float,
  minutesLeft: Long?,
  palette: PanelThemePalette,
  onClick: () -> Unit
) {
  val timeWidth = 48.dp
  val railWidth = 26.dp
  val upcomingLine = palette.railLine
  val activeLine = if (palette.isDark) palette.lavender.copy(alpha = 0.7f) else palette.lavender
  val endedLine = palette.mint

  // Whisper-soft borderless highlight wash for the live class.
  val liveBlockBg = if (palette.isDark) Color(0xFF231E38) else Color(0xFFF2ECFF)
  val liveTitleInk = if (palette.isDark) Color(0xFFF5F1FF) else palette.onLavender
  val liveMetaInk = if (palette.isDark) Color(0xFFB7ACE0) else Color(0xFF6B5D99)
  val liveAccent = if (palette.isDark) palette.yellow else Color(0xFF6E56CF)
  val liveTrackBg = if (palette.isDark) Color.White.copy(alpha = 0.10f) else Color(0xFFDCD2FA)

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(IntrinsicSize.Min)
      .clickable(onClick = onClick)
      .drawBehind {
        val x = (timeWidth + railWidth / 2f).toPx()
        val cy = size.height / 2f
        val strokeW = 1.8.dp.toPx()
        val gapR = 7.5.dp.toPx()

        // Calm, slender rail segments broken cleanly around each node.
        if (!isFirst && cy - gapR > 0f) {
          drawLine(
            color = if (isEnded || isLive) endedLine.copy(alpha = 0.85f) else upcomingLine,
            start = Offset(x, 0f),
            end = Offset(x, cy - gapR),
            strokeWidth = strokeW,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
          )
        }
        if (!isLast && cy + gapR < size.height) {
          drawLine(
            color = when {
              isEnded -> endedLine.copy(alpha = 0.85f)
              isLive -> activeLine.copy(alpha = 0.7f)
              else -> upcomingLine
            },
            start = Offset(x, cy + gapR),
            end = Offset(x, size.height),
            strokeWidth = strokeW,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
          )
        }

        // Restrained, editorial milestone nodes.
        when {
          isLive -> {
            drawCircle(palette.yellow.copy(alpha = 0.24f), radius = 9.dp.toPx(), center = Offset(x, cy))
            drawCircle(palette.yellow, radius = 4.8.dp.toPx(), center = Offset(x, cy))
          }
          isEnded -> {
            drawCircle(palette.mint, radius = 5.5.dp.toPx(), center = Offset(x, cy))
            val checkInk = Color(0xFF0F3B26)
            val checkW = 1.4.dp.toPx()
            drawLine(checkInk, Offset(x - 2.3.dp.toPx(), cy + 0.1.dp.toPx()), Offset(x - 0.5.dp.toPx(), cy + 1.9.dp.toPx()), strokeWidth = checkW, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(checkInk, Offset(x - 0.5.dp.toPx(), cy + 1.9.dp.toPx()), Offset(x + 2.4.dp.toPx(), cy - 1.7.dp.toPx()), strokeWidth = checkW, cap = androidx.compose.ui.graphics.StrokeCap.Round)
          }
          isNext -> {
            drawCircle(
              color = if (palette.isDark) palette.lavender else Color(0xFF7B63D6),
              radius = 5.dp.toPx(),
              center = Offset(x, cy),
              style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.8.dp.toPx())
            )
            drawCircle(if (palette.isDark) palette.lavender else Color(0xFF7B63D6), radius = 2.dp.toPx(), center = Offset(x, cy))
          }
          else -> {
            drawCircle(
              color = palette.railDot,
              radius = 4.2.dp.toPx(),
              center = Offset(x, cy),
              style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6.dp.toPx())
            )
          }
        }
      },
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      timeLabel,
      modifier = Modifier.width(timeWidth),
      fontFamily = PanelFontFamily,
      fontWeight = if (isLive || isNext) FontWeight.Bold else FontWeight.Medium,
      fontSize = 12.sp,
      color = when {
        isLive -> liveTitleInk
        isNext -> palette.ink
        else -> palette.muted
      }
    )
    Spacer(Modifier.width(railWidth))
    if (isLive) {
      Surface(
        modifier = Modifier
          .weight(1f)
          .padding(vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        color = liveBlockBg
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
              ) {
                Text(
                  slot.subject,
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 14.5.sp,
                  lineHeight = 17.sp,
                  color = liveTitleInk,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  "• NOW",
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 9.sp,
                  letterSpacing = 0.7.sp,
                  color = liveAccent
                )
              }
              val meta = listOfNotNull(
                slot.roomNumber.takeIf { it.isNotBlank() },
                slot.teacherName.takeIf { it.isNotBlank() }
              ).joinToString("  ·  ")
              if (meta.isNotBlank()) {
                Text(
                  meta,
                  fontFamily = PanelFontFamily,
                  fontSize = 11.sp,
                  lineHeight = 14.sp,
                  color = liveMetaInk,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
            if (minutesLeft != null) {
              Column(horizontalAlignment = Alignment.End) {
                Text(
                  "${minutesLeft}m",
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 15.sp,
                  lineHeight = 17.sp,
                  color = liveAccent
                )
                Text(
                  "LEFT",
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 8.sp,
                  letterSpacing = 0.5.sp,
                  color = liveMetaInk
                )
              }
            }
          }
          // Ultra-subtle 2.dp progress hairline resting softly along the bottom edge.
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(2.dp)
              .background(liveTrackBg)
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth(progressFraction.coerceIn(0.04f, 1f))
                .fillMaxHeight()
                .background(liveAccent)
            )
          }
        }
      }
    } else {
      Row(
        modifier = Modifier
          .weight(1f)
          .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Text(
              slot.subject,
              fontFamily = PanelFontFamily,
              fontWeight = if (isNext) FontWeight.ExtraBold else FontWeight.Bold,
              fontSize = 15.sp,
              lineHeight = 19.sp,
              color = if (isEnded) palette.muted else palette.ink,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            if (isNext) {
              Surface(
                shape = CircleShape,
                color = palette.lavenderWash
              ) {
                Text(
                  "NEXT",
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 8.5.sp,
                  letterSpacing = 0.6.sp,
                  color = palette.onLavender
                )
              }
            }
          }
          val meta = listOfNotNull(
            slot.roomNumber.takeIf { it.isNotBlank() },
            slot.teacherName.takeIf { it.isNotBlank() }
          ).joinToString("  ·  ")
          if (meta.isNotBlank()) {
            Text(
              meta,
              fontFamily = PanelFontFamily,
              fontSize = 11.5.sp,
              lineHeight = 14.sp,
              color = palette.muted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
        Icon(
          Icons.Outlined.ChevronRight,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
          tint = palette.mutedSoft
        )
      }
    }
  }
}

private fun panelGreeting(now: ZonedDateTime): String = when (now.hour) {
  in 5..11 -> "Morning"
  in 12..16 -> "Afternoon"
  else -> "Evening"
}

