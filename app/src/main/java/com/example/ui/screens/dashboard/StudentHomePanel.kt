package com.example.ui.screens.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.PanelColors

/**
 * Student home panel.
 *
 * Every number below is measured off the approved student home render
 * (780 x 1688 px at 2x, so 390 x 844 dp). Values are ink positions in dp:
 * a text element is placed by the top of its capital letters, not by its
 * layout box, so the code follows the file rather than an eyeball.
 */

private val InterFamily = FontFamily(
  Font(R.font.inter_regular, FontWeight.Normal),
  Font(R.font.inter_medium, FontWeight.Medium),
  Font(R.font.inter_semibold, FontWeight.SemiBold),
  Font(R.font.inter_bold, FontWeight.Bold),
  Font(R.font.inter_extrabold, FontWeight.ExtraBold)
)

/** Measured geometry, in dp. */
object HomeSpec {
  // Hero
  val heroH = 271.5.dp
  /** Her file is 390 dp wide; every offset in this panel is measured against it. */
  val panelW = 390.dp
  // Her file's figures: 103.5 dp tall in a 271.5 dp band, at her own x positions.
  // The +15% scale is off: it left a ring of invented background around the figures
  // because her silhouettes are not a scaled copy of the art, so it is her size.
  val figureH = 130.5.dp
  val figureBottomGap = 1.dp
  val figureBoyX = 190.dp
  val figureBoyW = 88.dp
  val figureGirlX = 288.dp
  val figureGirlW = 87.5.dp
  val heroCorner = 28.dp
  // Search pill
  val searchX = 20.dp
  val searchY = 56.dp
  val searchW = 349.5.dp
  val searchH = 44.dp
  val searchIconLeft = 34.5.dp
  val searchIconSize = 14.dp
  val searchTextLeft = 60.dp
  // Date
  val dateInkTop = 17.dp
  val dateInkRight = 364.dp
  // Period label
  val periodInkTop = 113.dp
  val periodInkLeft = 20.dp
  // Greeting
  val greetInkTop = 133.5.dp
  val greetInkLeft = 20.5.dp
  // Share pill
  val shareX = 20.dp
  val shareY = 168.dp
  val shareW = 113.dp
  val shareH = 29.dp
  // Stat row
  val statInkTop = 212.dp
  val statLabelInkTop = 243.dp
  val statCol1 = 19.5.dp
  val statCol2 = 62.dp
  val statCol3 = 151.5.dp
  // Coral strip
  val coralY = 288.dp
  val coralH = 70.dp
  val coralX = 20.dp
  val coralW = 330.5.dp
  val coralCorner = 18.dp
  val coralGap = 9.5.dp
  // Today heading row
  val todayInkTop = 380.5.dp
  val todayInkLeft = 24.dp
  val periodsInkTop = 381.5.dp
  val periodsInkRight = 369.5.dp
  // Rail
  val railFirstSubjectInkTop = 407.5.dp
  val railPitch = 56.dp
  val railSubjectLeft = 79.dp
  val railTimeRight = 48.dp
  val railSecondaryInkTop = 427.5.dp
  val railDotCx = 67.75.dp
  val railDotCy = 420.75.dp
  val railChevronCx = 364.dp
  val railPillX = 300.dp
  val railPillW = 69.5.dp
  val railPillH = 19.dp
  // Dock
  val dockX = 16.dp
  val dockY = 767.dp
  val dockW = 357.5.dp
  val dockH = 62.5.dp
  val dockCorner = 28.dp
  val homeDiscCx = 83.75.dp
  val homeDiscCy = 776.75.dp
  val homeDiscR = 24.5.dp
  val homeRingR = 26.25.dp
  val dockLabelInkTop = 815.5.dp
  val dockIconInkTop = 782.25.dp
}

/** Inter cap-height fraction of the em box, used to place text by its ink. */
private const val CAP = 0.727f
private const val ASC = 0.969f
private const val DESC = 0.241f

@Composable
private fun placeTop(inkTop: Dp, fontSize: androidx.compose.ui.unit.TextUnit): Dp {
  val density = LocalDensity.current
  val emPx = with(density) { fontSize.toPx() }
  // Text box height = lineHeight (1em). Compose centres the line inside it,
  // so the cap top sits this far below the box top.
  val offsetPx = emPx * (1f - (ASC + DESC)) / 2f + emPx * (ASC - CAP)
  return inkTop - with(density) { offsetPx.toDp() }
}

private fun style(
  size: Float,
  weight: FontWeight,
  tracking: Double = 0.0
) = TextStyle(
  fontFamily = InterFamily,
  fontWeight = weight,
  fontSize = size.sp,
  lineHeight = size.sp,
  letterSpacing = tracking.sp
)

/** One line of text placed by its capital-letter top, at an absolute x. */
@Composable
private fun InkText(
  text: String,
  st: TextStyle,
  color: Color,
  inkTop: Dp,
  x: Dp? = null,
  inkRight: Dp? = null,
  inkLeft: Dp? = null,
  alignEnd: Boolean = false,
  width: Dp? = null,
  modifier: Modifier = Modifier
) {
  val top = placeTop(inkTop, st.fontSize)
  val endAligned = alignEnd || inkRight != null
  val m = when {
    inkRight != null -> Modifier.offset(x = 0.dp, y = top).fillMaxWidth().padding(end = 390.dp - inkRight)
    inkLeft != null -> Modifier.offset(x = inkLeft, y = top)
    x != null -> Modifier.offset(x = x, y = top)
    else -> Modifier.offset(x = 0.dp, y = top)
  }
  Text(
    text = text,
    style = st,
    color = color,
    maxLines = 1,
    textAlign = if (endAligned) TextAlign.End else TextAlign.Start,
    modifier = modifier.then(m)
  )
}

/** A flat lavender blob, drawn as a circle: measured centre and radius in dp. */
private data class Blob(val cx: Float, val cy: Float, val rx: Float, val ry: Float)

// Her purple background, fitted to her own visible background pixels only
// (287,894 px of the hero band that are background and not pill, text, chip,
// stat row, figures or the coral edge). Base plus three soft-edged discs,
// f(r) = 0.5 * (1 - tanh((r - R) / edge)), composited in this order, which is
// exactly how they are drawn below. Composite fit residual over those pixels:
// mean 2.89, p99 18.2 of 255.
private val heroBase = Color(0xFFD1C2FE)
private val heroFits = listOf(
  FittedBlob(153.99f, 346.50f, 212.50f, 9.26f, 192.5f, 175.4f, 252.6f),
  FittedBlob(279.14f, 346.50f, 176.63f, 4.76f, 194.8f, 177.8f, 254.6f),
  FittedBlob(126.08f, 38.85f, 121.34f, 15.70f, 193.4f, 176.2f, 252.6f)
)

private data class FittedBlob(
  val cx: Float, val cy: Float, val r: Float, val edge: Float,
  val cr: Float, val cg: Float, val cb: Float
)

data class HomePeriod(
  val start: String,
  val subject: String,
  val teacher: String,
  val room: String,
  val state: String = "",
  val minutesLeft: Int = 0
)

data class HomeLateWork(
  val subject: String,
  val title: String,
  val badge: String
)

data class StudentHomeModel(
  val dateLabel: String,
  val periodLabel: String,
  val firstName: String,
  val roll: String,
  val attendance: String,
  val inClass: String,
  val lateWork: HomeLateWork?,
  val lateWorkMore: List<HomeLateWork>,
  val periods: List<HomePeriod>,
  val periodCount: Int
)

@Composable
fun StudentHomePanel(
  model: StudentHomeModel,
  modifier: Modifier = Modifier,
  heroHeight: Dp = HomeSpec.heroH,
  figureHeight: Dp = HomeSpec.figureH,
  figureStretch: Boolean = true,
  // Her chosen rail: dotted connector, yellow ringed marker, state stamps per row.
  railStyle: Int = 7
) {
  Box(modifier.fillMaxSize().background(PanelColors.Canvas), contentAlignment = Alignment.TopCenter) {
    // Her file is 390 dp wide and every offset here is measured against that width. Pinned
    // to it and centred, so on a wider phone the right-anchored text (date, period count,
    // the rail's times) does not drift by the extra width and collide with the rail.
    Box(Modifier.width(HomeSpec.panelW).fillMaxHeight()) {
    // Her hero card casts one continuous shadow onto the canvas below it. Drawn behind
    // the hero and starting under its 28 dp corner, so the corner notch is shadowed as
    // well and no canvas colour shows between the curve and the shadow. It ends exactly
    // on the canvas colour, so there is no edge at the bottom either.
    Box(
      Modifier
        .offset(y = heroHeight - 28.dp)
        .fillMaxWidth()
        .height(58.dp)
        .background(
          androidx.compose.ui.graphics.Brush.verticalGradient(
            0.0f to Color(0xFFC3B2FF),
            0.35f to Color(0xFFE2D7DC),
            0.388f to Color(0xFFE5DADE),
            0.457f to Color(0xFFE8DCE0),
            0.526f to Color(0xFFE9DDDD),
            0.629f to Color(0xFFEEE3E1),
            0.733f to Color(0xFFF2E7E3),
            0.836f to Color(0xFFF5EAE4),
            0.940f to Color(0xFFF8EEE5),
            1.0f to Color(0xFFFBF2E7)
          )
        )
    )
    // Her shadow is deeper under the middle of the card than at its corners, so a
    // single vertical ramp leaves the centre ~9 levels light. This is the horizontal
    // component of the same shadow: nothing at the edges, ~3.5% ink in the middle.
    Box(
      Modifier
        .offset(y = heroHeight)
        .fillMaxWidth()
        .height(30.dp)
        .background(
          androidx.compose.ui.graphics.Brush.horizontalGradient(
            0.0f to Color.Transparent,
            0.30f to Color(0x082A1C4F),
            0.50f to Color(0x0C2A1C4F),
            0.70f to Color(0x082A1C4F),
            1.0f to Color.Transparent
          )
        )
    )
    Hero(model, heroHeight, figureHeight, figureStretch)
    val shift = heroHeight - HomeSpec.heroH
    Box(Modifier.fillMaxSize().offset(y = shift)) {
      LateWorkStrip(model)
      TodayHeader(model)
      Rail(model, railStyle)
    }
    // The panel draws its own dock, built to her file. The shell must not add its floating
    // bar on this route as well, or the two stack and the ring shows through.
    Dock()
    }
  }
}

@Composable
private fun Hero(model: StudentHomeModel, heroHeight: Dp, figureHeight: Dp, figureStretch: Boolean) {
  Box(
    Modifier
      .fillMaxWidth()
      .height(heroHeight)
      .clip(RoundedCornerShape(bottomStart = HomeSpec.heroCorner, bottomEnd = HomeSpec.heroCorner))
      .background(PanelColors.Lavender)
  ) {
    // Her own hero background, taken from her approved file: her band with the
    // pill, date, period line, greeting, share chip, stat row, figures and the
    // coral edge masked out and the masked area filled smoothly, because every
    // one of those is drawn on top here. 780x543 px, drawn at the band's exact
    // size, so her background pixels land 1:1.
    Image(
      painter = painterResource(R.drawable.student_hero_bg),
      contentDescription = null,
      contentScale = androidx.compose.ui.layout.ContentScale.FillBounds,
      modifier = Modifier.fillMaxSize()
    )

    // Characters: generated on a transparent background, keyed in here.
    // Her art is 172x206 (boy) and 170x209 (girl), so the width that keeps the
    // aspect ratio for a given drawn height is height * w/h.
    // Stretched: her file's widths kept exactly, height raised on its own.
    // Her group, measured off her file as fractions of the hero: the pair's ink runs
    // x 190..375.5 and y 140..270.5 in a 390 x 271.5 hero, so it starts at 48.7% of the
    // width, is 49.6% wide and 48.1% tall, and its shoes land on the hero's bottom edge
    // with 1 dp of them on it. Placed by that box, not by eye.
    val boyW = if (figureStretch) HomeSpec.figureBoyW else figureHeight * (172f / 206f)
    val girlW = if (figureStretch) HomeSpec.figureGirlW else figureHeight * (170f / 209f)
    val figY = heroHeight - figureHeight - HomeSpec.figureBottomGap
    val boyMod = Modifier.offset(x = HomeSpec.figureBoyX, y = figY).width(boyW)
      .then(if (figureStretch) Modifier.height(figureHeight) else Modifier)
    val girlMod = Modifier.offset(x = HomeSpec.figureGirlX, y = figY).width(girlW)
      .then(if (figureStretch) Modifier.height(figureHeight) else Modifier)
    Image(
      painter = painterResource(R.drawable.student_hero_boy),
      contentDescription = null,
      contentScale = if (figureStretch) androidx.compose.ui.layout.ContentScale.FillBounds else androidx.compose.ui.layout.ContentScale.Fit,
      modifier = boyMod
    )
    Image(
      painter = painterResource(R.drawable.student_hero_girl),
      contentDescription = null,
      contentScale = if (figureStretch) androidx.compose.ui.layout.ContentScale.FillBounds else androidx.compose.ui.layout.ContentScale.Fit,
      modifier = girlMod
    )

    InkText(
      text = model.dateLabel,
      st = style(10f, FontWeight.SemiBold, 0.5),
      color = PanelColors.OnLavender,
      inkTop = HomeSpec.dateInkTop,
      inkRight = HomeSpec.dateInkRight
    )

    // Search pill
    Box(
      Modifier
        .offset(x = HomeSpec.searchX, y = HomeSpec.searchY)
        .width(HomeSpec.searchW)
        .height(HomeSpec.searchH)
        .clip(RoundedCornerShape(16.dp))
        .background(PanelColors.CardWhite)
    )
    Icon(
      Icons.Default.Search,
      contentDescription = null,
      tint = PanelColors.MutedSoft,
      modifier = Modifier
        .offset(x = HomeSpec.searchIconLeft, y = HomeSpec.searchY + (HomeSpec.searchH - HomeSpec.searchIconSize) / 2)
        .size(HomeSpec.searchIconSize)
    )
    InkText(
      text = "Search homework, timetable, notices",
      st = style(11.5f, FontWeight.Normal),
      color = PanelColors.MutedSoft,
      inkTop = HomeSpec.searchY + 16.5.dp,
      inkLeft = HomeSpec.searchTextLeft
    )

    InkText(
      text = model.periodLabel,
      st = style(10f, FontWeight.SemiBold, 0.75),
      color = PanelColors.OnLavender.copy(alpha = 0.62f),
      inkTop = HomeSpec.periodInkTop,
      inkLeft = HomeSpec.periodInkLeft
    )

    InkText(
      text = "Morning, ${model.firstName}",
      st = style(22f, FontWeight.Bold),
      color = PanelColors.OnLavender,
      inkTop = HomeSpec.greetInkTop,
      inkLeft = HomeSpec.greetInkLeft
    )

    // Share pill
    Box(
      Modifier
        .offset(x = HomeSpec.shareX, y = HomeSpec.shareY)
        .width(HomeSpec.shareW)
        .height(HomeSpec.shareH)
        .clip(RoundedCornerShape(HomeSpec.shareH / 2))
        .background(PanelColors.Ink)
    ) {
      Row(
        Modifier.fillMaxSize().padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Icon(
          Icons.Default.Share,
          contentDescription = null,
          tint = PanelColors.CardWhite,
          modifier = Modifier.size(12.dp)
        )
        Box(Modifier.width(6.dp))
        Text(
          "Share my card",
          style = style(10f, FontWeight.Bold),
          color = PanelColors.CardWhite,
          maxLines = 1
        )
      }
    }

    // Stat row
    val statTop = heroHeight - 59.5.dp
    val labelTop = heroHeight - 28.5.dp
    StatCell(model.roll, "ROLL", HomeSpec.statCol1, statTop, labelTop)
    StatCell(model.attendance, "ATTENDANCE", HomeSpec.statCol2, statTop, labelTop)
    StatCell(model.inClass, "IN CLASS", HomeSpec.statCol3, statTop, labelTop)
  }
}

@Composable
private fun StatCell(value: String, label: String, x: Dp, inkTop: Dp, labelInkTop: Dp) {
  InkText(
    text = value,
    st = style(22f, FontWeight.Bold),
    color = PanelColors.OnLavender,
    inkTop = inkTop,
    inkLeft = x
  )
  InkText(
    text = label,
    st = style(7f, FontWeight.Medium, 0.6),
    color = PanelColors.OnLavender.copy(alpha = 0.58f),
    inkTop = labelInkTop,
    inkLeft = x
  )
}

@Composable
private fun LateWorkStrip(model: StudentHomeModel) {
  val cards = buildList {
    model.lateWork?.let { add(it) }
    addAll(model.lateWorkMore)
  }
  Row(
    Modifier
      .offset(x = HomeSpec.coralX, y = HomeSpec.coralY)
      .height(HomeSpec.coralH),
    horizontalArrangement = Arrangement.spacedBy(HomeSpec.coralGap)
  ) {
    cards.forEachIndexed { index, card ->
      LateWorkCard(card, primary = index == 0)
    }
  }
}

@Composable
private fun LateWorkCard(card: HomeLateWork, primary: Boolean) {
  Box(
    Modifier
      .width(HomeSpec.coralW)
      .height(HomeSpec.coralH)
      .clip(RoundedCornerShape(HomeSpec.coralCorner))
      .background(if (primary) Color(0xFFF7C7BD) else Color(0xFFF9DBA5))
  ) {
    Canvas(Modifier.fillMaxSize()) {
      val path = Path().apply {
        if (primary) {
          // Her wash edge runs straight down at x=249 dp to two thirds of the
          // card, then curves out to x=284 dp at the bottom edge.
          moveTo(229f * density, 0f)
          lineTo(330.5f * density, 0f)
          lineTo(330.5f * density, 70f * density)
          lineTo(264f * density, 70f * density)
          cubicTo(242f * density, 62f * density, 229f * density, 52f * density, 229f * density, 37f * density)
          lineTo(229f * density, 0f)
          close()
        } else {
          moveTo(15f * density, 0f)
          lineTo(330.5f * density, 0f)
          lineTo(330.5f * density, 70f * density)
          lineTo(15f * density, 70f * density)
          close()
        }
      }
      drawPath(path, color = if (primary) Color(0xFFFCDED6) else Color(0xFFFFD79C))
    }
    val accent = if (primary) PanelColors.OnCoral else PanelColors.OnYellow
    Icon(
      if (primary) Icons.Default.WarningAmber else Icons.Default.Schedule,
      contentDescription = null,
      tint = if (primary) accent else Color(0xFFDC8F59),
      modifier = Modifier
        .offset(x = if (primary) 14.dp else 15.dp, y = if (primary) 13.dp else 17.dp)
        .size(if (primary) 13.dp else 11.dp)
    )
    InkText(
      text = card.subject.uppercase(),
      st = style(7f, FontWeight.SemiBold, 1.2),
      color = accent,
      inkTop = 20.dp,
      inkLeft = 35.dp
    )
    InkText(
      text = card.title,
      st = style(13.5f, FontWeight.Bold, 0.5),
      color = PanelColors.Ink,
      inkTop = 42.dp,
      inkLeft = 15.5.dp
    )
    if (primary) {
      Box(
        Modifier
          .offset(x = 233.dp, y = 15.dp)
          .height(HomeSpec.railPillH + 1.dp)
          .clip(RoundedCornerShape(9.dp))
          .background(Color(0xFFBE1E1E))
          .padding(horizontal = 6.5.dp),
        contentAlignment = Alignment.Center
      ) {
        Text(
          card.badge,
          style = style(8f, FontWeight.SemiBold, 0.5),
          color = Color.White,
          maxLines = 1
        )
      }
      Icon(
        Icons.Default.ChevronRight,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.offset(x = 306.dp, y = 17.dp).size(14.dp)
      )
    }
  }
}

/** Her file's dot: a soft halo, a dark ring and a yellow centre when running. */
@Composable
private fun DotAsHerFile(active: Boolean, dotCy: androidx.compose.ui.unit.Dp) {
  if (active) {
    Box(Modifier.offset(x = HomeSpec.railDotCx - 11.dp, y = dotCy - 11.dp).size(22.dp).clip(CircleShape).background(Color(0xFFFEF3D7)))
    Box(Modifier.offset(x = HomeSpec.railDotCx - 5.5.dp, y = dotCy - 5.5.dp).size(11.dp).clip(CircleShape).background(PanelColors.Ink))
    Box(Modifier.offset(x = HomeSpec.railDotCx - 3.dp, y = dotCy - 3.dp).size(6.dp).clip(CircleShape).background(PanelColors.Yellow))
  } else {
    Box(Modifier.offset(x = HomeSpec.railDotCx - 4.5.dp, y = dotCy - 4.5.dp).size(9.dp).border(1.5.dp, Color(0xFFC6BEAE), CircleShape))
  }
}

@Composable
private fun TodayHeader(model: StudentHomeModel) {
  InkText(
    text = "Today",
    st = style(11.5f, FontWeight.Bold),
    color = PanelColors.Ink,
    inkTop = HomeSpec.todayInkTop,
    inkLeft = HomeSpec.todayInkLeft
  )
  InkText(
    text = "${model.periodCount} PERIODS",
    st = style(9f, FontWeight.SemiBold, 1.2),
    color = PanelColors.MutedSoft,
    inkTop = HomeSpec.periodsInkTop,
    inkRight = HomeSpec.periodsInkRight
  )
}

@Composable
private fun Rail(model: StudentHomeModel, railStyle: Int = 0) {
  val rows = model.periods.take(6)
  val measurer = rememberTextMeasurer()
  val density = LocalDensity.current
  val subjectStyle = style(15f, FontWeight.Bold)
  // Her running period sits in its own quiet card so the row reads as emphasis rather
  // than another line in the list. Only the running row gets it, in the wash already on
  // this screen, and the row heights are untouched so nothing shifts.
  if (railStyle == 7 && rows.firstOrNull()?.state == "NOW") {
    Box(
      Modifier
        .offset(x = 14.dp, y = HomeSpec.railDotCy - 26.dp)
        .width(362.dp)
        .height(52.dp)
        .clip(RoundedCornerShape(18.dp))
        .background(PanelColors.YellowWash)
    )
  }

  // Connector. Variant A fades the whole run from the running period downward;
  // variant B keeps weight through the current block then drops to a hairline;
  // variant C uses one uniform hairline inset from the first and last node.
  when (railStyle) {
    1 -> Box(
      Modifier
        .offset(x = HomeSpec.railDotCx - 1.dp, y = HomeSpec.railDotCy)
        .width(2.dp)
        .height(HomeSpec.railPitch * 5)
        .background(
          androidx.compose.ui.graphics.Brush.verticalGradient(
            0.0f to PanelColors.Ink,
            0.35f to PanelColors.Ink.copy(alpha = 0.5f),
            1.0f to PanelColors.Ink.copy(alpha = 0.12f)
          )
        )
    )
    2 -> {
      Box(
        Modifier
          .offset(x = HomeSpec.railDotCx - 1.dp, y = HomeSpec.railDotCy)
          .width(2.dp)
          .height(HomeSpec.railPitch * 2)
          .background(PanelColors.Ink)
      )
      Box(
        Modifier
          .offset(x = HomeSpec.railDotCx - 0.5.dp, y = HomeSpec.railDotCy + HomeSpec.railPitch * 2)
          .width(1.dp)
          .height(HomeSpec.railPitch * 3)
          .background(Color(0xFFDCD4C9))
      )
    }
    3 -> Box(
      Modifier
        .offset(x = HomeSpec.railDotCx - 0.75.dp, y = HomeSpec.railDotCy + 6.dp)
        .width(1.5.dp)
        .height(HomeSpec.railPitch * 5 - 12.dp)
        .background(Color(0xFFCFC6B8))
    )
    7 -> {
      // Her connector is one continuous hairline that breaks at each marker: ink from
      // the running marker down to the next, warm grey from there on. Not a dot column.
      val lineW = 1.5.dp
      Box(
        Modifier
          .offset(x = HomeSpec.railDotCx - lineW / 2, y = HomeSpec.railDotCy + 6.dp)
          .width(lineW)
          .height(HomeSpec.railPitch - 10.5.dp)
          .background(PanelColors.Ink)
      )
      for (i in 1 until rows.size) {
        val segTop = HomeSpec.railDotCy + HomeSpec.railPitch * i + 4.5.dp
        val segBottom = HomeSpec.railDotCy + HomeSpec.railPitch * (i + 1) - 4.5.dp
        Box(
          Modifier
            .offset(x = HomeSpec.railDotCx - lineW / 2, y = segTop)
            .width(lineW)
            .height(segBottom - segTop)
            .background(Color(0xFFDED4CA))
        )
      }
      // and the tail under the last marker, as in her file
      val tailTop = HomeSpec.railDotCy + HomeSpec.railPitch * (rows.size - 1) + 4.5.dp
      Box(
        Modifier
          .offset(x = HomeSpec.railDotCx - lineW / 2, y = tailTop)
          .width(lineW)
          .height(HomeSpec.railPitch - 4.5.dp)
          .background(Color(0xFFDED4CA))
      )
    }
    in 4..6 -> {
      // Her reference: the connector is a column of small evenly spaced dots.
      // Accent through the running period, quiet grey after it.
      val dotPitch = 5.dp
      val dotSize = 2.2.dp
      val from = HomeSpec.railDotCy - 6.dp
      val to = HomeSpec.railDotCy + HomeSpec.railPitch * 5
      var y = from
      while (y <= to) {
        val accentEnd = if (railStyle == 6) HomeSpec.railDotCy + 22.dp else HomeSpec.railDotCy + HomeSpec.railPitch - 14.dp
        val accent = y >= HomeSpec.railDotCy - 6.dp && y < accentEnd
        Box(
          Modifier
            .offset(x = HomeSpec.railDotCx - dotSize / 2, y = y)
            .size(dotSize)
            .clip(CircleShape)
            .background(if (accent) PanelColors.Yellow else Color(0xFFC6BEAE))
        )
        y += dotPitch
      }
    }
    else -> {
      Box(
        Modifier
          .offset(x = HomeSpec.railDotCx - 1.dp, y = HomeSpec.railDotCy)
          .width(2.dp)
          .height(HomeSpec.railPitch)
          .background(PanelColors.Ink)
      )
      Box(
        Modifier
          .offset(x = HomeSpec.railDotCx - 0.75.dp, y = HomeSpec.railDotCy + HomeSpec.railPitch)
          .width(1.5.dp)
          .height(HomeSpec.railPitch * 4)
          .background(Color(0xFFDCD4C9))
      )
    }
  }

  rows.forEachIndexed { i, p ->
    val top = HomeSpec.railFirstSubjectInkTop + HomeSpec.railPitch * i
    // Only the row that is actually running carries the ring marker; before school, or
    // after the last period, every row is a plain one.
    val active = i == 0 && rows.firstOrNull()?.state == "NOW"
    if (railStyle == 3 && active) {
      // A wash, not a card: no border, no shadow, fading out before the chevron.
      Box(
        Modifier
          .offset(x = HomeSpec.railSubjectLeft - 10.dp, y = top - 9.dp)
          .width(276.dp)
          .height(HomeSpec.railPitch - 14.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(
            androidx.compose.ui.graphics.Brush.horizontalGradient(
              0.0f to Color(0xFFFDF3DC).copy(alpha = 0.95f),
              0.72f to Color(0xFFFDF3DC).copy(alpha = 0.55f),
              1.0f to Color(0xFFFDF3DC).copy(alpha = 0f)
            )
          )
      )
    }
    // timestamp
    if (railStyle == 5 && active) {
      // Take 1: the gutter carries the marker. NOW takes the stamp's place and the
      // real time drops under it, inside the same lane, same anchor.
      InkText(
        text = "NOW",
        st = style(8f, FontWeight.Bold, 0.8),
        color = PanelColors.Yellow,
        inkTop = top + 2.dp,
        inkRight = HomeSpec.railTimeRight
      )
      InkText(
        text = p.start,
        st = style(7f, FontWeight.Medium, 0.3),
        color = PanelColors.Muted,
        inkTop = top + 12.dp,
        inkRight = HomeSpec.railTimeRight
      )
    } else {
      InkText(
        text = p.start,
        st = style(10f, FontWeight.Medium, 0.4),
        color = if (railStyle == 7 && active) PanelColors.Ink else PanelColors.Muted,
        inkTop = top + 3.dp,
        inkRight = HomeSpec.railTimeRight
      )
      if (railStyle == 6 && active) {
        // Take 2: a tiny label in the gutter, the stamp stays where it is.
        InkText(
          text = "NOW",
          st = style(6.5f, FontWeight.Bold, 1.0),
          color = PanelColors.Yellow,
          inkTop = top + 12.5.dp,
          inkRight = HomeSpec.railTimeRight
        )
      }
    }
    // dot: hers is a soft halo behind a dark ring with a yellow centre when
    // the period is running, and a hollow warm-grey ring otherwise.
    val dotCy = HomeSpec.railDotCy + HomeSpec.railPitch * i
    when (railStyle) {
      1 -> {
        // state hierarchy: current loudest, next second, the rest quiet
        when {
          active -> {
            Box(Modifier.offset(x = HomeSpec.railDotCx - 11.dp, y = dotCy - 11.dp).size(22.dp).clip(CircleShape).background(Color(0xFFFEF3D7)))
            Box(Modifier.offset(x = HomeSpec.railDotCx - 5.5.dp, y = dotCy - 5.5.dp).size(11.dp).clip(CircleShape).background(PanelColors.Ink))
            Box(Modifier.offset(x = HomeSpec.railDotCx - 3.dp, y = dotCy - 3.dp).size(6.dp).clip(CircleShape).background(PanelColors.Yellow))
          }
          i == 1 -> Box(Modifier.offset(x = HomeSpec.railDotCx - 5.dp, y = dotCy - 5.dp).size(10.dp).border(1.75.dp, PanelColors.Ink, CircleShape))
          else -> Box(Modifier.offset(x = HomeSpec.railDotCx - 3.5.dp, y = dotCy - 3.5.dp).size(7.dp).border(1.dp, Color(0xFFC6BEAE), CircleShape))
        }
      }
      3 -> {
        // flat nodes, one weight; the current one is marked by its core only
        Box(Modifier.offset(x = HomeSpec.railDotCx - 4.dp, y = dotCy - 4.dp).size(8.dp).border(1.25.dp, Color(0xFFC6BEAE), CircleShape))
        if (active) Box(Modifier.offset(x = HomeSpec.railDotCx - 2.25.dp, y = dotCy - 2.25.dp).size(4.5.dp).clip(CircleShape).background(PanelColors.Yellow))
      }
      2 -> {
        if (active) {
          Box(Modifier.offset(x = HomeSpec.railDotCx - 5.5.dp, y = dotCy - 5.5.dp).size(11.dp).clip(CircleShape).background(PanelColors.Ink))
          Box(Modifier.offset(x = HomeSpec.railDotCx - 3.dp, y = dotCy - 3.dp).size(6.dp).clip(CircleShape).background(PanelColors.Yellow))
        } else {
          Box(Modifier.offset(x = HomeSpec.railDotCx - 4.dp, y = dotCy - 4.dp).size(8.dp).border(1.25.dp, Color(0xFFC6BEAE), CircleShape))
        }
      }
      5, 6 -> Unit
      7 -> {
        // Her marker: a ringed circle on the row that is running, a small hollow ring
        // on every other row. Running: soft yellow halo, ink ring, yellow centre.
        if (active) {
          Box(
            Modifier
              .offset(x = HomeSpec.railDotCx - 11.dp, y = dotCy - 11.dp)
              .size(22.dp)
              .clip(CircleShape)
              .background(
                androidx.compose.ui.graphics.Brush.radialGradient(
                  0.35f to Color(0xFFFCE9B0),
                  1.0f to Color(0x00FCE9B0)
                )
              )
          )
          Box(
            Modifier
              .offset(x = HomeSpec.railDotCx - 6.dp, y = dotCy - 6.dp)
              .size(12.dp)
              .clip(CircleShape)
              .background(PanelColors.Yellow)
              .border(1.5.dp, PanelColors.Ink, CircleShape)
          )
        } else {
          Box(
            Modifier
              .offset(x = HomeSpec.railDotCx - 4.5.dp, y = dotCy - 4.5.dp)
              .size(9.dp)
              .border(2.dp, Color(0xFFC7BBA9), CircleShape)
          )
        }
      }
      4 -> {
        // Running period is marked by a small pill chip sitting on the rail.
        if (active) {
          // v44 layout, the state she approved: the chip sits on the rail. A variant with
          // it moved into the time gutter was rendered (rail_d_gutter_variant.png) and is
          // held, not used, while she sends a steer on the rail.
          Box(
            Modifier
              .offset(x = HomeSpec.railDotCx - 10.dp, y = dotCy - 5.5.dp)
              .width(20.dp)
              .height(11.dp)
              .clip(RoundedCornerShape(5.5.dp))
              .background(PanelColors.Ink),
            contentAlignment = Alignment.Center
          ) {
            Text("NOW", style = style(6.5f, FontWeight.Bold, 0.6), color = PanelColors.CardWhite, maxLines = 1)
          }
        }
      }
      else -> DotAsHerFile(active, dotCy)
    }
    // subject + state chip
    InkText(
      text = p.subject,
      st = style(15f, FontWeight.Bold),
      color = PanelColors.Ink,
      inkTop = top,
      inkLeft = HomeSpec.railSubjectLeft
    )
    // Every row carries a state stamp in the same slot: NOW, NEXT, then UNVISITED for
    // the rest. UNVISITED sits in the same muted family, quieter, so four of them in a
    // column do not shout.
    val stateText = when {
      p.state.isNotBlank() -> p.state
      railStyle == 7 && i >= 2 -> "UNVISITED"
      else -> ""
    }
    if (stateText.isNotBlank()) {
      val subjectPx = measurer.measure(p.subject, subjectStyle).size.width
      val chipLeft = HomeSpec.railSubjectLeft + with(density) { subjectPx.toDp() } + 6.dp
      InkText(
        text = stateText,
        st = style(7.5f, FontWeight.SemiBold, 1.2),
        color = if (p.state.isBlank()) PanelColors.MutedSoft.copy(alpha = 0.6f) else PanelColors.MutedSoft,
        inkTop = top + 4.dp,
        inkLeft = chipLeft
      )
    }
    InkText(
      // Her file: row 1 reads teacher then room, rows 2 to 6 read room then teacher.
      text = if (i == 0) "${p.teacher} · ${p.room}" else "${p.room} · ${p.teacher}",
      st = style(9.5f, FontWeight.Normal),
      color = PanelColors.Muted,
      inkTop = top + HomeSpec.railSecondaryInkTop - HomeSpec.railFirstSubjectInkTop,
      inkLeft = HomeSpec.railSubjectLeft
    )
    if (active && p.minutesLeft > 0) {
      Box(
        Modifier
          .offset(x = HomeSpec.railPillX, y = top + 4.dp)
          .width(HomeSpec.railPillW)
          .height(HomeSpec.railPillH)
          .clip(RoundedCornerShape(HomeSpec.railPillH / 2))
          .background(PanelColors.Ink),
        contentAlignment = Alignment.Center
      ) {
        Text(
          "${p.minutesLeft} MIN LEFT",
          style = style(8f, FontWeight.SemiBold, 1.4),
          color = PanelColors.CardWhite,
          maxLines = 1
        )
      }
    } else {
      Icon(
        Icons.Default.ChevronRight,
        contentDescription = null,
        tint = PanelColors.MutedSoft.copy(alpha = 0.8f),
        modifier = Modifier
          .offset(x = HomeSpec.railChevronCx, y = top + 6.dp)
          .size(14.dp)
      )
    }
  }
}


@Composable
private fun Dock() {
  Box(
    Modifier
      .offset(x = HomeSpec.dockX, y = HomeSpec.dockY)
      .width(HomeSpec.dockW)
      .height(HomeSpec.dockH)
  ) {
    // One continuous outline: the bar's own corners, then the cradle around
    // the home disc as a single concave arc, so there is no seam where the
    // cradle meets the bar.
    Canvas(Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val corner = 18f * density
      val dcx = (HomeSpec.homeDiscCx - HomeSpec.dockX).value * density
      val dcy = (HomeSpec.homeDiscCy - HomeSpec.dockY).value * density
      // Measured off her cradle reference at its own bar height (107 px):
      // scoop radius 56.1 = 0.524 of the bar height, scoop centre 24 px below
      // the top edge = 0.224. On a 62.5 dp bar that is R=32.75 and a 14 dp
      // drop, which puts the wall at 64 degrees to the flat, not a ramp.
      // Measured off her approved screen (px/2 = dp): the cradle's bottom curve
      // is a circle of radius 33.95 dp whose centre sits 12.05 dp below the bar's
      // top edge, and its walls flare out to a mouth 84 dp wide at the top edge
      // through a fillet, so the shoulder is steep with a fillet, not a ramp.
      val cradle = 33.95f * density
      val scoopDrop = 12.05f * density
      val mouthHalf = 42f * density
      val flareY = 8f * density
      val flareX = kotlin.math.sqrt(cradle * cradle - (flareY - scoopDrop) * (flareY - scoopDrop))
      val path = Path().apply {
        moveTo(corner, 0f)
        lineTo(dcx - mouthHalf, 0f)
        cubicTo(dcx - mouthHalf + 4.75f * density, 0.5f * density, dcx - flareX, 4.5f * density, dcx - flareX, flareY)
        arcTo(
          androidx.compose.ui.geometry.Rect(dcx - cradle, scoopDrop - cradle, dcx + cradle, scoopDrop + cradle),
          186.9f, -193.8f, false
        )
        cubicTo(dcx + flareX, 4.5f * density, dcx + mouthHalf - 4.75f * density, 0.5f * density, dcx + mouthHalf, 0f)
        lineTo(w - corner, 0f)
        arcTo(androidx.compose.ui.geometry.Rect(w - 2 * corner, 0f, w, 2 * corner), 270f, 90f, false)
        lineTo(w, h - corner)
        arcTo(androidx.compose.ui.geometry.Rect(w - 2 * corner, h - 2 * corner, w, h), 0f, 90f, false)
        lineTo(corner, h)
        arcTo(androidx.compose.ui.geometry.Rect(0f, h - 2 * corner, 2 * corner, h), 90f, 90f, false)
        lineTo(0f, corner)
        arcTo(androidx.compose.ui.geometry.Rect(0f, 0f, 2 * corner, 2 * corner), 180f, 90f, false)
        close()
      }
      drawPath(path, PanelColors.Ink)
    }
    Box(
      Modifier
        .offset(
          x = HomeSpec.homeDiscCx - HomeSpec.dockX - HomeSpec.homeDiscR,
          y = HomeSpec.homeDiscCy - HomeSpec.dockY - HomeSpec.homeDiscR
        )
        .size(HomeSpec.homeDiscR * 2)
        .clip(CircleShape)
        .background(PanelColors.Yellow)
    ) {
      Icon(
        Icons.Default.Home,
        contentDescription = null,
        tint = PanelColors.Ink,
        modifier = Modifier.align(Alignment.Center).size(17.dp)
      )
    }

    dockItems.forEachIndexed { i, item ->
      val cx = dockItemCentre(i)
      if (i > 0) {
        Icon(
          item.icon,
          contentDescription = null,
          // Cream, as in her file: an unselected item is part of the bar, not switched off.
          tint = PanelColors.Cream,
          modifier = Modifier
            .offset(x = cx - HomeSpec.dockX - 9.5.dp, y = HomeSpec.dockIconInkTop - HomeSpec.dockY)
            .size(19.dp)
        )
      }
      Box(
        Modifier
          .offset(x = cx - HomeSpec.dockX - 32.dp, y = HomeSpec.dockLabelInkTop - HomeSpec.dockY - 2.dp)
          .width(64.dp),
        contentAlignment = Alignment.TopCenter
      ) {
        Text(
          item.label,
          style = style(7f, FontWeight.SemiBold, 1.0),
          color = if (i == 0) PanelColors.Yellow else PanelColors.Cream,
          maxLines = 1
        )
      }
    }
  }
}

private data class DockItem(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val dockItems = listOf(
  DockItem("HOME", Icons.Default.Home),
  DockItem("SCHEDULE", Icons.Default.CalendarToday),
  DockItem("HOMEWORK", Icons.Default.Description),
  DockItem("RESOURCES", Icons.Default.MenuBook),
  DockItem("PROFILE", Icons.Default.Person)
)

/** Item centres run at an even 55.75 dp pitch from the home disc. */
private fun dockItemCentre(index: Int): Dp = HomeSpec.homeDiscCx + 55.75.dp * index

