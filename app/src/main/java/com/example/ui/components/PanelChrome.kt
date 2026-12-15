package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.PanelColors
import com.example.ui.theme.PanelDims
import com.example.ui.theme.PanelSubjects
import java.util.Calendar
import java.util.Locale
import com.example.data.model.TimetableSlot

/**
 * The chrome the approved role panels are built from: a full bleed hero, the
 * arched date band, and the small pieces that sit inside them.
 *
 * Everything here is presentation only. No screen states a value that the
 * repository does not hold.
 */

/** One date in the strip. [dayNumber] and [weekday] are what the capsule shows. */
data class PanelDate(
  val dayNumber: String,
  val weekday: String,
  val isToday: Boolean = false,
  val hasClass: Boolean = false
)

/**
 * Full bleed hero: square off the top edge, 30dp radius on the bottom corners,
 * content on the left, an optional illustration on the right that is cut by the
 * hero's own bottom edge.
 */
@Composable
fun PanelHero(
  ground: Color,
  blobColor: Color,
  modifier: Modifier = Modifier,
  figure: Painter? = null,
  figureWidth: Dp = 132.dp,
  figureDrop: Dp = 26.dp,
  content: @Composable ColumnScope.() -> Unit
) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(bottomStart = PanelDims.heroBottomRadius, bottomEnd = PanelDims.heroBottomRadius))
      .background(ground)
  ) {
    Box(
      modifier = Modifier
        .align(Alignment.TopEnd)
        .offset(x = 52.dp, y = (-30).dp)
        .size(210.dp)
        .rotate(16f)
        .clip(RoundedCornerShape(58.dp))
        .background(blobColor)
    )
    if (figure != null) {
      Image(
        painter = figure,
        contentDescription = null,
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .offset(y = figureDrop)
          .width(figureWidth)
      )
    }
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 20.dp),
      content = content
    )
  }
}

/**
 * The arched band the timetable opens with. The band's bottom edge is a
 * parabola, deepest at the frame edges, and the date capsules ride it at a
 * constant clearance.
 */
@Composable
fun PanelScheduleBand(
  dates: List<PanelDate>,
  selectedIndex: Int,
  onSelect: (Int) -> Unit,
  ground: Color,
  onGround: Color,
  selectedGround: Color,
  onSelected: Color,
  modifier: Modifier = Modifier,
  header: @Composable ColumnScope.() -> Unit
) {
  val sag = PanelDims.archSagitta
  val clearance = PanelDims.capsuleClearance
  Column(modifier = modifier.fillMaxWidth()) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(ground)
    ) {
      Box(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .offset(x = 66.dp, y = (-96).dp)
          .size(196.dp)
          .rotate(14f)
          .clip(RoundedCornerShape(58.dp))
          .background(ground.copy(alpha = 1f).blendToward(Color.White, 0.14f))
      )
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp),
        content = header
      )
    }
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(PanelDims.capsuleHeightSelected + sag + clearance)
    ) {
      Canvas(modifier = Modifier.matchParentSize()) {
        val w = size.width
        val h = size.height
        val sagPx = sag.toPx()
        val path = Path().apply {
          moveTo(0f, 0f)
          lineTo(w, 0f)
          lineTo(w, h - sagPx)
          quadraticBezierTo(w / 2f, h - 2f * sagPx, 0f, h - sagPx)
          close()
        }
        drawPath(path, ground)
      }
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(PanelDims.capsulePitch - PanelDims.capsuleWidth, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Bottom
      ) {
        dates.forEachIndexed { index, date ->
          val distance = (index - selectedIndex).toFloat()
          val half = ((dates.size - 1) / 2f).coerceAtLeast(1f)
          val u = (distance / half).coerceIn(-1f, 1f)
          val ride = sag * (1f - u * u) + clearance
          val height = when (index - selectedIndex) {
            0 -> PanelDims.capsuleHeightSelected
            -1, 1 -> PanelDims.capsuleHeightBeside
            else -> PanelDims.capsuleHeightOuter
          }
          DateCapsule(
            date = date,
            height = height,
            selected = index == selectedIndex,
            ground = if (index == selectedIndex) selectedGround else onGround.copy(alpha = 0.10f),
            onGround = if (index == selectedIndex) onSelected else onGround.copy(alpha = 0.72f),
            dotColor = if (index == selectedIndex) onSelected else onGround.copy(alpha = 0.55f),
            modifier = Modifier.padding(bottom = ride),
            onClick = { onSelect(index) }
          )
        }
      }
    }
  }
}

@Composable
private fun DateCapsule(
  date: PanelDate,
  height: Dp,
  selected: Boolean,
  ground: Color,
  onGround: Color,
  dotColor: Color,
  modifier: Modifier = Modifier,
  onClick: () -> Unit
) {
  Column(
    modifier = modifier
      .width(PanelDims.capsuleWidth)
      .height(height)
      .clip(RoundedCornerShape(PanelDims.capsuleRadius))
      .background(ground)
      .clickable(onClick = onClick)
      .padding(vertical = 9.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Spacer(modifier = Modifier.height(if (selected) 2.dp else 6.dp))
    Text(
      text = date.dayNumber,
      color = onGround,
      fontSize = if (selected) 21.sp else 18.sp,
      fontWeight = FontWeight.Bold,
      letterSpacing = (-0.5).sp,
      textAlign = TextAlign.Center
    )
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = date.weekday,
      color = onGround.copy(alpha = if (selected) 0.72f else 0.55f),
      fontSize = 8.sp,
      fontWeight = FontWeight.Bold,
      letterSpacing = 1.sp,
      textAlign = TextAlign.Center
    )
    if (date.hasClass) {
      Spacer(modifier = Modifier.height(5.dp))
      Box(
        modifier = Modifier
          .size(4.dp)
          .clip(CircleShape)
          .background(dotColor)
      )
    }
  }
}

/** The small tab on the edge of the card you are in right now. */
@Composable
fun PanelNowTag(modifier: Modifier = Modifier) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(4.dp))
      .background(PanelColors.Ink)
      .padding(horizontal = 8.dp, vertical = 3.dp)
  ) {
    Text(
      text = "NOW",
      color = PanelColors.Cream,
      fontSize = 6.4.sp,
      fontWeight = FontWeight.Bold,
      letterSpacing = 1.sp
    )
  }
}

/** The tracked mono label that opens a section. */
@Composable
fun PanelSectionLabel(
  label: String,
  modifier: Modifier = Modifier,
  trailing: String? = null,
  color: Color = PanelColors.MutedDeep,
  trailingColor: Color = PanelColors.MutedSoft
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = label.uppercase(),
      color = color,
      fontSize = 8.sp,
      fontWeight = FontWeight.Bold,
      letterSpacing = 1.1.sp
    )
    if (trailing != null) {
      Text(
        text = trailing.uppercase(),
        color = trailingColor,
        fontSize = 7.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp
      )
    }
  }
}

/** A panel card: white on cream, or a wash, with a generous radius. */
@Composable
fun PanelCard(
  modifier: Modifier = Modifier,
  ground: Color = PanelColors.CardWhite,
  radius: Dp = 28.dp,
  content: @Composable ColumnScope.() -> Unit
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(radius))
      .background(ground)
      .padding(16.dp),
    content = content
  )
}

/** An ink pill: the one action a block offers. */
@Composable
fun PanelInkPill(
  text: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit
) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(999.dp))
      .background(PanelColors.Ink)
      .clickable(onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 9.dp)
  ) {
    Text(
      text = text,
      color = PanelColors.Cream,
      fontSize = 11.sp,
      fontWeight = FontWeight.Bold
    )
  }
}

/** A quiet pill on a coloured ground, for the second thing a hero offers. */
@Composable
fun PanelGhostPill(
  text: String,
  ground: Color,
  onGround: Color,
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null
) {
  val base = modifier
    .clip(RoundedCornerShape(999.dp))
    .background(ground)
  Box(
    modifier = (if (onClick != null) base.clickable(onClick = onClick) else base)
      .padding(horizontal = 14.dp, vertical = 8.dp)
  ) {
    Text(
      text = text,
      color = onGround,
      fontSize = 10.sp,
      fontWeight = FontWeight.Bold
    )
  }
}

/** A small mono chip: a state, not a sentence. */
@Composable
fun PanelChip(
  text: String,
  ground: Color,
  onGround: Color,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(5.dp))
      .background(ground)
      .padding(horizontal = 6.dp, vertical = 3.dp)
  ) {
    Text(
      text = text.uppercase(),
      color = onGround,
      fontSize = 7.sp,
      fontWeight = FontWeight.Bold,
      letterSpacing = 0.9.sp
    )
  }
}

/** Mixes [other] into this colour by [fraction], used for the band's blob. */
internal fun Color.blendToward(other: Color, fraction: Float): Color {
  val f = fraction.coerceIn(0f, 1f)
  return Color(
    red = red + (other.red - red) * f,
    green = green + (other.green - green) * f,
    blue = blue + (other.blue - blue) * f,
    alpha = alpha
  )
}

/** One period, on the day it belongs to. */
@Composable
fun PanelScheduleCard(
  slot: TimetableSlot,
  isToday: Boolean,
  nowMinutes: Int,
  teacherView: Boolean,
  classStrength: Int,
  registerMarked: Boolean
) {
  val tint = PanelSubjects.of(slot.subject)
  val startMinute = panelMinutesOf(slot.startTime)
  val endMinute = panelMinutesOf(slot.endTime)
  val running = isToday && startMinute >= 0 && endMinute > startMinute &&
    nowMinutes >= startMinute && nowMinutes < endMinute
  val minutesLeft = endMinute - nowMinutes

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 8.dp)
  ) {
    Column(modifier = Modifier.width(46.dp).padding(top = 18.dp)) {
      Text(
        text = slot.startTime,
        color = PanelColors.Muted,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold
      )
      Text(
        text = slot.endTime,
        color = PanelColors.MutedSoft,
        fontSize = 9.sp,
        fontWeight = FontWeight.Medium
      )
    }
    Box(modifier = Modifier.weight(1f)) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(24.dp))
          .background(tint.wash)
          .padding(start = 16.dp, end = 16.dp, top = 15.dp, bottom = 15.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top
        ) {
          Text(
            text = if (teacherView) "Class ${slot.classGrade}-${slot.division}" else slot.subject,
            color = PanelColors.Ink,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp,
            modifier = Modifier.weight(1f)
          )
          Text(
            text = if (teacherView) slot.subject.uppercase() else "ROOM ${slot.roomNumber}".uppercase(),
            color = PanelColors.MutedDeep.copy(alpha = 0.85f),
            fontSize = 7.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.9.sp
          )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
          text = if (teacherView) {
            "${slot.roomNumber} · $classStrength students"
          } else {
            "${slot.teacherName} · ${slot.roomNumber}"
          },
          color = PanelColors.MutedDeep,
          fontSize = 10.5.sp,
          fontWeight = FontWeight.SemiBold
        )
        if (teacherView && registerMarked) {
          Spacer(modifier = Modifier.height(9.dp))
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(PanelColors.OnMint)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = "Register marked",
              color = PanelColors.OnMint,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
        if (running) {
          Spacer(modifier = Modifier.height(9.dp))
          PanelChip(
            text = "$minutesLeft min left",
            ground = PanelColors.Ink,
            onGround = PanelColors.Cream
          )
        }
      }
      if (running) {
        PanelNowTag(
          modifier = Modifier
            .align(Alignment.TopStart)
            .offset(x = 11.dp, y = (-9).dp)
        )
      }
    }
  }
}

/** "08:30 AM" to minutes past midnight, or -1 when the string is not a clock. */
fun panelMinutesOf(text: String): Int {
  val trimmed = text.trim()
  val meridiem = trimmed.takeLast(2).uppercase()
  val clock = trimmed.dropLast(2).trim()
  val parts = clock.split(":")
  if (parts.size != 2) return -1
  val hour = parts[0].toIntOrNull() ?: return -1
  val minute = parts[1].toIntOrNull() ?: return -1
  val adjusted = when {
    meridiem == "PM" && hour != 12 -> hour + 12
    meridiem == "AM" && hour == 12 -> 0
    else -> hour
  }
  return adjusted * 60 + minute
}

/** Today's weekday name, as the repository spells it. */
fun currentDayOfWeekName(): String =
  Calendar.getInstance().getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, Locale.getDefault()) ?: ""

/** Minutes past midnight right now, for the period that is running. */
fun currentMinutesOfDay(): Int {
  val cal = Calendar.getInstance()
  return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
}

/** A percentage ring: the share of something already collected or done. */
@Composable
fun PanelRing(
  fraction: Float,
  trackColor: Color,
  progressColor: Color,
  modifier: Modifier = Modifier,
  label: String? = null,
  labelColor: Color = PanelColors.Ink
) {
  Box(modifier = modifier.size(84.dp), contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.matchParentSize()) {
      val stroke = 9.dp.toPx()
      drawArc(
        color = trackColor,
        startAngle = -90f,
        sweepAngle = 360f,
        useCenter = false,
        style = Stroke(width = stroke, cap = StrokeCap.Round)
      )
      drawArc(
        color = progressColor,
        startAngle = -90f,
        sweepAngle = 360f * fraction.coerceIn(0f, 1f),
        useCenter = false,
        style = Stroke(width = stroke, cap = StrokeCap.Round)
      )
    }
    if (label != null) {
      Text(
        text = label,
        color = labelColor,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
      )
    }
  }
}
