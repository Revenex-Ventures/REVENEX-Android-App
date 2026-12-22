package com.example.ui.screens.students.portal

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.data.model.TimetableSlot
import com.example.data.repository.ErpDataRepository
import com.example.ui.components.EmptyStateView
import com.example.ui.components.LocalWorkspaceBack
import com.example.ui.theme.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.ResolverStyle
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private val indiaZone: ZoneId = ZoneId.of("Asia/Kolkata")
internal fun studentIndiaNow(clock: Clock): ZonedDateTime = clock.instant().atZone(indiaZone)
private val lessonTimeFormats = listOf("H:mm", "H:mm:ss", "h:mm a").map {
  DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern(it).toFormatter(Locale.US).withResolverStyle(ResolverStyle.STRICT)
}
internal fun studentLessonTime(value: String): LocalTime? {
  val text = value.trim().replace(Regex("(?i)(\\d)(AM|PM)$"), "$1 $2").replace(Regex("\\s+"), " ")
  return lessonTimeFormats.firstNotNullOfOrNull { runCatching { LocalTime.parse(text, it) }.getOrNull() }
}
internal enum class StudentLessonPhase(val label: String) { UPCOMING("Upcoming"), LIVE("Now"), ENDED("Ended") }
internal data class StudentLessonProgress(val phase: StudentLessonPhase, val fraction: Float)

/** Display-only schedule position. This never writes attendance or lesson completion. */
internal fun studentLessonProgress(date: LocalDate, now: ZonedDateTime, start: String, end: String): StudentLessonProgress? {
  val from = studentLessonTime(start) ?: return null
  val until = studentLessonTime(end) ?: return null
  if (!until.isAfter(from)) return null
  val schoolNow = now.withZoneSameInstant(indiaZone)
  val begins = date.atTime(from).atZone(indiaZone).toInstant()
  val ends = date.atTime(until).atZone(indiaZone).toInstant()
  val instant = schoolNow.toInstant()
  return when {
    instant < begins -> StudentLessonProgress(StudentLessonPhase.UPCOMING, 0f)
    instant >= ends -> StudentLessonProgress(StudentLessonPhase.ENDED, 1f)
    else -> StudentLessonProgress(
      StudentLessonPhase.LIVE,
      (Duration.between(begins, instant).toMillis().toDouble() / Duration.between(begins, ends).toMillis()).toFloat().coerceIn(0f, 1f)
    )
  }
}

@Composable internal fun rememberIndiaClock(clock: Clock = Clock.systemUTC()): State<ZonedDateTime> {
  val owner = LocalLifecycleOwner.current
  return key(owner, clock) {
    produceState(studentIndiaNow(clock), owner, clock) {
      owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
        while (isActive) {
          value = studentIndiaNow(clock)
          delay(1000L)
        }
      }
    }
  }
}

/**
 * Student Timetable redesigned with the convex parabolic date-arch header
 * (PanelDims.capsule* & archSagitta) and L-tabbed subject lesson cards.
 * Supports both Light and Dark modes while keeping every existing test tag.
 */
@Composable
fun StudentTimetable(repository: ErpDataRepository, clock: Clock = Clock.systemUTC()) {
  val dark = LocalStudentDark.current
  val palette = panelPalette(dark)
  val student = ownStudent(repository)
  val slots by repository.timetable.collectAsState()
  val now by rememberIndiaClock(clock)

  // Day offset relative to today (-14..+14). 0 follows the live Indian school day.
  var selectedDayOffset by rememberSaveable(student?.id) { mutableIntStateOf(0) }
  val today = now.toLocalDate()
  val selectedDate = today.plusDays(selectedDayOffset.toLong())
  val visible = slots.filter {
    student != null &&
      it.schoolId == student.schoolId &&
      it.sessionId == student.sessionId &&
      it.classGrade == student.classGrade &&
      it.division == student.division &&
      it.dayOfWeek.equals(selectedDate.dayOfWeek.name, true)
  }.sortedWith(compareBy<TimetableSlot> { studentLessonTime(it.startTime) ?: LocalTime.MAX }.thenBy { it.periodNumber })

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .testTag("student_timetable"),
    contentPadding = PaddingValues(bottom = 114.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // 1. Convex parabolic arch header with scrollable 5-date capsule strip
    item {
      ConvexArchDateHeader(
        today = today,
        selectedOffset = selectedDayOffset,
        selectedDate = selectedDate,
        palette = palette,
        onSelectOffset = { selectedDayOffset = it },
        onBack = LocalWorkspaceBack.current
      )
    }

    // 2. Live IST timestamp & class scope row
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
          Text(
            "India time · ${now.format(DateTimeFormatter.ofPattern("HH:mm:ss", Locale.US))} IST",
            modifier = Modifier.testTag("student_ist_clock"),
            fontFamily = PanelFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.5.sp,
            color = palette.mutedDeep
          )
          if (student != null) {
            Text(
              "Class ${student.fullClass}  ·  ${selectedDate.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.US)}",
              fontFamily = PanelFontFamily,
              fontSize = 12.sp,
              color = palette.muted
            )
          }
        }
        Text(
          "${visible.size} ${if (visible.size == 1) "LESSON" else "LESSONS"}",
          fontFamily = PanelFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 10.sp,
          letterSpacing = 0.8.sp,
          color = palette.muted
        )
      }
    }

    // 3. Notched-tab lesson cards + break gaps
    item {
      Box(modifier = Modifier.padding(horizontal = 16.dp)) {
        if (student == null) {
          EmptyStateView("Student link unavailable", "Your timetable requires your verified student record.")
        } else if (visible.isEmpty()) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = palette.card
          ) {
            Column(
              modifier = Modifier.padding(24.dp).fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Surface(shape = CircleShape, color = palette.lavenderWash) {
                Icon(
                  StudentIcons.Calendar,
                  contentDescription = null,
                  modifier = Modifier.padding(12.dp).size(22.dp),
                  tint = palette.onLavender
                )
              }
              Text(
                "No lessons scheduled",
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = palette.ink
              )
              Text(
                "No timetable has been provided for ${selectedDate.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.US)}.",
                fontFamily = PanelFontFamily,
                fontSize = 13.sp,
                color = palette.muted
              )
            }
          }
        } else {
          StudentScheduleTimeline(visible, selectedDate, now)
        }
      }
    }

    item {
      Text(
        "Time-based lesson status. Attendance is recorded separately.",
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
        fontFamily = PanelFontFamily,
        fontSize = 11.5.sp,
        color = palette.muted
      )
    }
  }
}

/**
 * Full-bleed header with parabolic convex arch bottom sweep and a horizontally
 * scrollable 5-date capsule strip where the active date rises tallest at center.
 */
@Composable
private fun ConvexArchDateHeader(
  today: LocalDate,
  selectedOffset: Int,
  selectedDate: LocalDate,
  palette: PanelThemePalette,
  onSelectOffset: (Int) -> Unit,
  onBack: (() -> Unit)?
) {
  val dayRange = remember { (-14..14).toList() }
  val centerStartIndex = dayRange.indexOf(selectedOffset).coerceAtLeast(0)
  val listState = rememberLazyListState(initialFirstVisibleItemIndex = centerStartIndex)
  val snapFling = rememberSnapFlingBehavior(lazyListState = listState)
  val scope = rememberCoroutineScope()

  val headerBg = if (palette.isDark) Color(0xFF21263E) else palette.hero
  val onHeader = if (palette.isDark) Color(0xFFF5F3FF) else palette.onHero
  val onHeaderMuted = if (palette.isDark) Color(0xFFA7B0CF) else palette.onHeroMuted
  val inactiveCapsuleBg = if (palette.isDark) Color(0xFF191D30) else Color.White.copy(alpha = 0.42f)
  val activeCapsuleBg = if (palette.isDark) palette.yellow else palette.card
  val activeCapsuleInk = if (palette.isDark) Color(0xFF17161A) else palette.ink
  val activeCapsuleSub = if (palette.isDark) Color(0xFF4A3600) else palette.mutedDeep

  val sagittaPx = with(LocalDensity.current) { PanelDims.archSagitta.toPx() }
  val capsuleWidth = PanelDims.capsuleWidth
  val capsuleGap = PanelDims.capsulePitch - PanelDims.capsuleWidth // 18.dp
  val density = LocalDensity.current

  LaunchedEffect(selectedOffset) {
    val idx = dayRange.indexOf(selectedOffset)
    if (idx >= 0) {
      listState.animateScrollToItem(idx)
    }
  }

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxWidth()
      .drawBehind {
        val w = size.width
        val h = size.height
        val path = Path().apply {
          moveTo(0f, 0f)
          lineTo(w, 0f)
          lineTo(w, h)
          // Convex quadratic curve: apex at center is (h - sagittaPx), edges at h.
          quadraticTo(w / 2f, h - sagittaPx * 2f, 0f, h)
          close()
        }
        drawPath(path = path, color = headerBg)
      }
  ) {
    val horizontalCenterPad = ((maxWidth - capsuleWidth) / 2f).coerceAtLeast(16.dp)
    val viewportWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
    val halfViewportPx = viewportWidthPx / 2f

    Column(
      modifier = Modifier
        .fillMaxWidth()
        // Sit snugly above the convex arch so the center capsule hugs the apex
        // and outer capsules drop straight along the exact lower curve.
        .padding(top = 12.dp, bottom = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      // Top navigation row
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        if (onBack != null) {
          IconButton(onClick = onBack) {
            Icon(Icons.Outlined.ArrowBack, contentDescription = "Back", tint = onHeader)
          }
        } else {
          Spacer(Modifier.size(48.dp))
        }
        Text(
          "Schedule",
          modifier = Modifier.weight(1f),
          fontFamily = PanelFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 17.sp,
          color = onHeader,
          textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        if (selectedOffset != 0) {
          Surface(
            onClick = { onSelectOffset(0) },
            shape = CircleShape,
            color = onHeader.copy(alpha = 0.14f)
          ) {
            Text(
              "Today",
              modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 11.sp,
              color = onHeader
            )
          }
        } else {
          Spacer(Modifier.size(48.dp))
        }
      }

      Spacer(Modifier.height(6.dp))

      // Centered month & year label
      Row(
        modifier = Modifier
          .clip(RoundedCornerShape(10.dp))
          .clickable { onSelectOffset(0) }
          .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Text(
          selectedDate.format(DateTimeFormatter.ofPattern("MMMM uuuu", Locale.US)),
          fontFamily = PanelFontFamily,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 22.sp,
          letterSpacing = (-0.4).sp,
          color = onHeader
        )
        Icon(
          Icons.Outlined.KeyboardArrowDown,
          contentDescription = "Jump to today",
          modifier = Modifier.size(20.dp),
          tint = if (palette.isDark) palette.yellow else onHeader
        )
      }

      Spacer(Modifier.height(14.dp))

      // Scrollable convex parabolic date capsule strip following the EXACT lower arch equation:
      // curve(u) = (h - sagitta) + sagitta * u^2  where u = (itemCenter - viewportCenter) / (width/2)
      LazyRow(
        state = listState,
        flingBehavior = snapFling,
        contentPadding = PaddingValues(horizontal = horizontalCenterPad),
        horizontalArrangement = Arrangement.spacedBy(capsuleGap),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier
          .fillMaxWidth()
          .height(PanelDims.capsuleHeightSelected + PanelDims.archSagitta + 6.dp)
      ) {
        itemsIndexed(dayRange, key = { _, offset -> offset }) { index, offset ->
          val date = today.plusDays(offset.toLong())
          val isSelected = offset == selectedOffset

          val normalizedDist by remember {
            derivedStateOf {
              val info = listState.layoutInfo
              val vpCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2f
              val itemInfo = info.visibleItemsInfo.firstOrNull { it.index == index }
              if (itemInfo != null) {
                val itemCenter = itemInfo.offset + itemInfo.size / 2f
                val pitchPx = with(density) { PanelDims.capsulePitch.toPx() }.coerceAtLeast(1f)
                abs(itemCenter - vpCenter) / pitchPx
              } else {
                abs(offset - selectedOffset).toFloat()
              }
            }
          }

          val t = normalizedDist.coerceIn(0f, 3f)
          val targetHeight = when {
            t <= 1f -> PanelDims.capsuleHeightSelected + (PanelDims.capsuleHeightBeside - PanelDims.capsuleHeightSelected) * t
            t <= 2f -> PanelDims.capsuleHeightBeside + (PanelDims.capsuleHeightOuter - PanelDims.capsuleHeightBeside) * (t - 1f)
            else -> PanelDims.capsuleHeightOuter + (capsuleWidth - PanelDims.capsuleHeightOuter) * (t - 2f)
          }
          val capsuleBg by animateColorAsState(
            targetValue = if (isSelected) activeCapsuleBg else inactiveCapsuleBg,
            animationSpec = tween(180),
            label = "capsuleBg"
          )
          val capsuleHeight by animateDpAsState(
            targetValue = targetHeight,
            animationSpec = spring(dampingRatio = 0.82f, stiffness = 460f),
            label = "capsuleH"
          )
          val weekdayAlpha = (1f - (t - 2.1f) * 1.4f).coerceIn(0f, 1f)

          Column(
            modifier = Modifier
              // Compute exact lower-curve vertical offset strictly on the GPU render layer!
              // Bottom alignment starts at (h - bottomPad). Moving UP by (sagitta * (1 - u^2))
              // hugs the EXACT quadratic curve at every scroll pixel.
              .graphicsLayer {
                val info = listState.layoutInfo
                val vpCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2f
                val itemInfo = info.visibleItemsInfo.firstOrNull { it.index == index }
                val u = if (itemInfo != null) {
                  val itemCenter = itemInfo.offset + itemInfo.size / 2f
                  ((itemCenter - vpCenter) / halfViewportPx).coerceIn(-1.25f, 1.25f)
                } else {
                  val approxX = (offset - selectedOffset) * with(density) { PanelDims.capsulePitch.toPx() }
                  (approxX / halfViewportPx).coerceIn(-1.25f, 1.25f)
                }
                val curveLiftPx = sagittaPx * (1f - u * u)
                translationY = -curveLiftPx
              }
              .width(capsuleWidth)
              .height(capsuleHeight)
              .clip(RoundedCornerShape(PanelDims.capsuleRadius))
              .background(capsuleBg)
              .clickable {
                onSelectOffset(offset)
                scope.launch { listState.animateScrollToItem(index) }
              },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
          ) {
            Text(
              date.dayOfMonth.toString(),
              fontFamily = PanelFontFamily,
              fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
              fontSize = if (isSelected) 19.sp else if (t > 2.2f) 14.5.sp else 16.sp,
              lineHeight = 20.sp,
              color = if (isSelected) activeCapsuleInk else onHeader.copy(alpha = (0.90f - t * 0.14f).coerceAtLeast(0.48f))
            )
            if (weekdayAlpha > 0.05f) {
              Spacer(Modifier.height(2.dp))
              Text(
                date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US),
                fontFamily = PanelFontFamily,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 11.5.sp,
                color = (if (isSelected) activeCapsuleSub else onHeaderMuted.copy(alpha = (0.95f - t * 0.12f).coerceAtLeast(0.55f))).copy(alpha = weekdayAlpha)
              )
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun StudentScheduleTimeline(slots: List<TimetableSlot>, date: LocalDate, now: ZonedDateTime) {
  val dark = LocalStudentDark.current
  val palette = panelPalette(dark)
  val clockFormat = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.US) }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("student_schedule_rail"),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    slots.forEachIndexed { index, slot ->
      val progress = studentLessonProgress(date, now, slot.startTime, slot.endTime)
      val startLabel = studentLessonTime(slot.startTime)?.format(clockFormat) ?: slot.startTime
      val endLabel = studentLessonTime(slot.endTime)?.format(clockFormat) ?: slot.endTime

      TabbedLessonTimelineRow(
        startLabel = startLabel,
        endLabel = endLabel,
        slot = slot,
        progress = progress,
        palette = palette,
        tag = "student_period_${slot.id}"
      )

      val next = slots.getOrNull(index + 1)
      val end = studentLessonTime(slot.endTime)
      val nextStart = next?.let { studentLessonTime(it.startTime) }
      if (end != null && nextStart != null && nextStart.isAfter(end)) {
        val gapProgress = studentLessonProgress(date, now, slot.endTime, next.startTime)
        val gapMins = Duration.between(end, nextStart).toMinutes()
        ScheduleBreakRow(
          startLabel = studentLessonTime(slot.endTime)?.format(clockFormat) ?: slot.endTime,
          endLabel = studentLessonTime(next.startTime)?.format(clockFormat) ?: next.startTime,
          minutes = gapMins,
          progress = gapProgress,
          palette = palette,
          tag = "student_gap_${slot.id}"
        )
      }

      if (index < slots.lastIndex) {
        // Subtle dashed horizontal separator matching the reference rhythm.
        Canvas(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 66.dp, top = 2.dp, bottom = 2.dp)
            .height(1.dp)
        ) {
          drawLine(
            color = palette.hairline,
            start = Offset(0f, 0f),
            end = Offset(size.width, 0f),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
          )
        }
      }
    }
  }
}

/**
 * L-tabbed lesson card matching the reference screenshot:
 * left start/end times joined by a delicate dashed line, top-left status tab,
 * rotated rounded-diamond icon badge, and right-aligned progress bar + percentage.
 */
@Composable
private fun TabbedLessonTimelineRow(
  startLabel: String,
  endLabel: String,
  slot: TimetableSlot,
  progress: StudentLessonProgress?,
  palette: PanelThemePalette,
  tag: String
) {
  val isLive = progress?.phase == StudentLessonPhase.LIVE
  val isEnded = progress?.phase == StudentLessonPhase.ENDED
  val percent = ((progress?.fraction ?: 0f) * 100).toInt().coerceIn(0, 100)
  val statusText = when (progress?.phase) {
    StudentLessonPhase.ENDED -> "Ended"
    StudentLessonPhase.LIVE -> "Running"
    StudentLessonPhase.UPCOMING -> "Upcoming"
    null -> "Scheduled"
  }

  val tint = panelSubjectTint(slot.subject, palette.isDark)
  val cardBg = if (palette.isDark) {
    when {
      isLive -> tint.edge.copy(alpha = 0.92f)
      isEnded -> Color(0xFFBFE9A3)
      else -> tint.wash.copy(alpha = 0.95f)
    }
  } else {
    when {
      isLive -> tint.edge
      isEnded -> Color(0xFFD5F1BD)
      else -> tint.wash
    }
  }
  val inkOnCard = if (palette.isDark && !isLive && !isEnded) Color(0xFFF6F2FF) else Color(0xFF17161A)
  val mutedOnCard = if (palette.isDark && !isLive && !isEnded) Color(0xFFC0B8D4) else Color(0xFF3E3A47)
  val diamondBg = if (palette.isDark && !isLive && !isEnded) Color(0xFFF5F0FF) else Color(0xFF17161A)
  val diamondIcon = if (palette.isDark && !isLive && !isEnded) Color(0xFF17161A) else cardBg
  val dashColor = if (isLive) palette.yellow else palette.railDot

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(IntrinsicSize.Min)
      .testTag(tag)
      .semantics(mergeDescendants = true) { stateDescription = progress?.phase?.label ?: "Time unavailable" },
    verticalAlignment = Alignment.CenterVertically
  ) {
    // Left time column with delicate dashed vertical connector
    Column(
      modifier = Modifier
        .width(52.dp)
        .fillMaxHeight()
        .padding(top = 12.dp, bottom = 8.dp),
      horizontalAlignment = Alignment.End,
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      Text(
        startLabel,
        fontFamily = PanelFontFamily,
        fontWeight = if (isLive) FontWeight.Bold else FontWeight.SemiBold,
        fontSize = 11.5.sp,
        color = if (isLive) palette.ink else palette.mutedDeep
      )
      Canvas(modifier = Modifier.weight(1f).width(16.dp).padding(vertical = 4.dp)) {
        drawLine(
          color = dashColor,
          start = Offset(size.width / 2f, 0f),
          end = Offset(size.width / 2f, size.height),
          strokeWidth = 1.5.dp.toPx(),
          cap = StrokeCap.Round,
          pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 7f), 0f)
        )
      }
      Text(
        endLabel,
        fontFamily = PanelFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        color = palette.muted
      )
    }

    Spacer(Modifier.width(10.dp))

    // Right column: subtle top-right progress bar + L-tabbed subject card
    Box(modifier = Modifier.weight(1f)) {
      // Top-right progress indicator floating cleanly in the cutout space above the card body
      Row(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(top = 4.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Box(
          modifier = Modifier
            .width(58.dp)
            .height(4.dp)
            .clip(CircleShape)
            .background(palette.railLine)
        ) {
          if (percent > 0) {
            Box(
              modifier = Modifier
                .fillMaxWidth((percent / 100f).coerceIn(0.06f, 1f))
                .fillMaxHeight()
                .clip(CircleShape)
                .background(if (isEnded) Color(0xFFBFE9A3) else if (isLive) palette.yellow else tint.edge)
            )
          }
        }
        Text(
          "${percent.toString().padStart(2, '0')}%",
          fontFamily = PanelFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 10.5.sp,
          color = if (isLive) palette.ink else palette.mutedDeep
        )
      }

      // L-tabbed card body drawn smoothly via Bezier Path
      val tabHeightPx = with(LocalDensity.current) { 26.dp.toPx() }
      val tabWidthPx = with(LocalDensity.current) { 104.dp.toPx() }
      val radiusPx = with(LocalDensity.current) { 18.dp.toPx() }
      val joinPx = with(LocalDensity.current) { 16.dp.toPx() }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .drawBehind {
            val w = size.width
            val h = size.height
            val tw = tabWidthPx.coerceAtMost(w * 0.48f)
            val path = Path().apply {
              moveTo(0f, radiusPx)
              quadraticTo(0f, 0f, radiusPx, 0f)
              lineTo(tw - joinPx, 0f)
              quadraticTo(tw, 0f, tw + joinPx * 0.4f, tabHeightPx * 0.5f)
              quadraticTo(tw + joinPx * 0.8f, tabHeightPx, tw + joinPx * 1.8f, tabHeightPx)
              lineTo(w - radiusPx, tabHeightPx)
              quadraticTo(w, tabHeightPx, w, tabHeightPx + radiusPx)
              lineTo(w, h - radiusPx)
              quadraticTo(w, h, w - radiusPx, h)
              lineTo(radiusPx, h)
              quadraticTo(0f, h, 0f, h - radiusPx)
              close()
            }
            drawPath(path = path, color = cardBg)
          }
          .padding(start = 16.dp, end = 14.dp, top = 6.dp, bottom = 14.dp)
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          // Status label inside the raised left tab
          Text(
            statusText,
            modifier = Modifier.padding(start = 2.dp),
            fontFamily = PanelFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = inkOnCard
          )
          Spacer(Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
          ) {
            // Rotated rounded-diamond icon badge matching the reference
            Box(
              modifier = Modifier
                .size(44.dp),
              contentAlignment = Alignment.Center
            ) {
              Box(
                modifier = Modifier
                  .size(36.dp)
                  .rotate(45f)
                  .clip(RoundedCornerShape(10.dp))
                  .background(diamondBg)
              )
              Icon(
                imageVector = studentSubjectIcon(slot.subject),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = diamondIcon
              )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                slot.subject,
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.5.sp,
                color = inkOnCard,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              val meta = listOfNotNull(
                slot.roomNumber.takeIf { it.isNotBlank() },
                slot.teacherName.takeIf { it.isNotBlank() }
              ).joinToString(" · ")
              if (meta.isNotBlank()) {
                Text(
                  meta,
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.Medium,
                  fontSize = 12.sp,
                  color = mutedOnCard,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
            Text(
              "P${slot.periodNumber}",
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 11.sp,
              color = mutedOnCard
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ScheduleBreakRow(
  startLabel: String,
  endLabel: String,
  minutes: Long,
  progress: StudentLessonProgress?,
  palette: PanelThemePalette,
  tag: String
) {
  val isLive = progress?.phase == StudentLessonPhase.LIVE
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .testTag(tag)
      .semantics(mergeDescendants = true) { stateDescription = progress?.phase?.label ?: "Time unavailable" },
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      startLabel,
      modifier = Modifier.width(52.dp),
      fontFamily = PanelFontFamily,
      fontWeight = FontWeight.Medium,
      fontSize = 11.sp,
      color = if (isLive) palette.yellow else palette.muted,
      textAlign = androidx.compose.ui.text.style.TextAlign.End
    )
    Spacer(Modifier.width(10.dp))
    Surface(
      modifier = Modifier.weight(1f),
      shape = RoundedCornerShape(14.dp),
      color = if (isLive) palette.yellowWash else palette.card.copy(alpha = if (palette.isDark) 0.55f else 0.7f)
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Icon(
          Icons.Outlined.Coffee,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
          tint = if (isLive) palette.onYellow else palette.muted
        )
        Text(
          "Break · $minutes min",
          modifier = Modifier.weight(1f),
          fontFamily = PanelFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 12.5.sp,
          color = if (isLive) palette.onYellow else palette.mutedDeep
        )
        Text(
          if (isLive) "Now · until $endLabel" else "$startLabel – $endLabel",
          fontFamily = PanelFontFamily,
          fontSize = 11.sp,
          color = if (isLive) palette.onYellowSoft else palette.muted
        )
      }
    }
  }
}
