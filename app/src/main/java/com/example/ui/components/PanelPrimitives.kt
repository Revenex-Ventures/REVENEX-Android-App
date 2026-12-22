package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.PanelDims
import com.example.ui.theme.PanelFontFamily
import com.example.ui.theme.PanelThemePalette
import java.time.ZonedDateTime
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** A destination item inside the shared concentric liquid-notch floating navbar. */
data class PanelNavEntry(
  val route: String,
  val label: String,
  val icon: ImageVector,
  val isPrimary: Boolean = true,
  val targetRoute: String = route
)

/** A hero stat displayed along the bottom edge of [PanelHeroCard]. */
data class PanelHeroMetric(
  val value: String,
  val label: String,
  val onClick: (() -> Unit)? = null
)

/** Urgency tone for [PanelUrgencyCard] with solid hero-blob backgrounds. */
enum class PanelUrgencyTone { CORAL_URGENT, ORANGE_SOON, YELLOW_PENDING, MINT_CLEAR, LAVENDER_INFO }

/** Shared greeting helper based on IST clock time. */
fun panelGreeting(now: ZonedDateTime): String = when (now.hour) {
  in 5..11 -> "Morning"
  in 12..16 -> "Afternoon"
  else -> "Evening"
}

/**
 * Shared floating liquid-notch navbar with exact tangent-continuous circular-arc
 * cradle geometry, bouncy popped-out active yellow circle, squash/stretch landing,
 * and horizontally scrollable contextual shortcuts.
 */
@Composable
fun PanelLiquidNavBar(
  primaryEntries: List<PanelNavEntry>,
  contextualEntries: List<PanelNavEntry> = emptyList(),
  selectedPrimaryRoute: String?,
  currentScreenRoute: String? = selectedPrimaryRoute,
  palette: PanelThemePalette,
  primaryTagPrefix: String,
  contextualTagPrefix: String = "panel_ctx_nav_",
  barTestTag: String = "panel_floating_navbar",
  navigate: (String) -> Unit
) {
  val reduced = rememberReducedMotion()
  val density = LocalDensity.current
  val fontScale = density.fontScale

  val allEntries = remember(primaryEntries, contextualEntries) { primaryEntries + contextualEntries }
  val activeRoute = remember(currentScreenRoute, selectedPrimaryRoute, contextualEntries, primaryEntries) {
    val exactContextual = contextualEntries.firstOrNull { it.route == currentScreenRoute }?.route
    exactContextual ?: primaryEntries.firstOrNull { it.route == selectedPrimaryRoute }?.route
      ?: primaryEntries.firstOrNull()?.route
      ?: ""
  }
  val activeIndex = remember(allEntries, activeRoute) {
    allEntries.indexOfFirst { it.route == activeRoute }.coerceAtLeast(0)
  }

  val scrollState = rememberScrollState()
  var viewportWidthPx by remember { mutableIntStateOf(0) }
  val itemOffsetsPx = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }

  LaunchedEffect(activeIndex, viewportWidthPx, itemOffsetsPx[activeIndex]) {
    val itemBounds = itemOffsetsPx[activeIndex] ?: return@LaunchedEffect
    if (viewportWidthPx <= 0) return@LaunchedEffect
    val (itemLeft, itemWidth) = itemBounds
    val targetScroll = (itemLeft + itemWidth / 2f - viewportWidthPx / 2f)
      .roundToInt()
      .coerceIn(0, scrollState.maxValue)
    if (reduced) scrollState.scrollTo(targetScroll)
    else scrollState.animateScrollTo(
      targetScroll,
      spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)
    )
  }

  // Tight, sleek concentric liquid-cradle geometry hugging the popped-out circle
  // so minimal background content shows between the bubble and the bar.
  val pillHeight = 72.dp
  val topRise = 22.dp
  val totalHeight = pillHeight + topRise // 94.dp
  val bubbleSize = 44.dp
  val bubbleRadius = bubbleSize / 2f // 22.dp
  val cradleGap = 2.6.dp
  val cradleRadius = bubbleRadius + cradleGap // 24.6.dp — snug concentric gap
  val shoulderRadius = 7.dp
  val cornerRadius = 22.dp
  val bubbleRestY = 4.dp // rests deeper in the cradle so it pops straight out of the bar

  val fallbackCenterPx = with(density) { (12.dp + 36.dp).toPx() }
  val targetCenterContentPx = itemOffsetsPx[activeIndex]?.let { (left, w) -> left + w / 2f } ?: fallbackCenterPx
  val animatedCenterContentState = animateFloatAsState(
    targetValue = targetCenterContentPx,
    animationSpec = if (reduced) tween(0) else spring(
      dampingRatio = 0.78f,
      stiffness = 720f
    ),
    label = "panelNotchCenterX"
  )

  val dropAnim = remember { Animatable(0f) }
  val squashAnim = remember { Animatable(1f) }
  var hasMounted by remember { mutableStateOf(false) }
  LaunchedEffect(activeIndex) {
    if (!hasMounted || reduced) {
      hasMounted = true
      dropAnim.snapTo(0f)
      squashAnim.snapTo(1f)
      return@LaunchedEffect
    }
    kotlinx.coroutines.coroutineScope {
      launch {
        dropAnim.snapTo(-4.5f)
        dropAnim.animateTo(
          targetValue = 0f,
          animationSpec = spring(dampingRatio = 0.52f, stiffness = 640f)
        )
      }
      launch {
        squashAnim.snapTo(0.90f)
        squashAnim.animateTo(
          targetValue = 1f,
          animationSpec = spring(dampingRatio = 0.56f, stiffness = 640f)
        )
      }
    }
  }

  val canScrollLeft by remember { derivedStateOf { scrollState.value > 2 } }
  val canScrollRight by remember { derivedStateOf { scrollState.value < scrollState.maxValue - 2 } }
  val leftFadeAlphaState = animateFloatAsState(if (canScrollLeft) 1f else 0f, tween(160), label = "panelNavLeftFade")
  val rightFadeAlphaState = animateFloatAsState(if (canScrollRight) 1f else 0f, tween(160), label = "panelNavRightFade")

  BoxWithConstraints(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 8.dp)
      .height(totalHeight)
      .testTag(barTestTag)
  ) {
    val availableWidth = maxWidth
    val startPad = 8.dp
    val endPad = 8.dp
    val count = primaryEntries.size.coerceAtLeast(1)
    val baseItemWidth: Dp = ((availableWidth - startPad - endPad) / count.toFloat()).coerceAtLeast(
      if (fontScale > 1.25f) 104.dp else 66.dp
    )
    val contextItemWidth: Dp = if (fontScale > 1.25f) 104.dp else 72.dp

    val barWidthPx = with(density) { availableWidth.toPx() }
    val barTopPx = with(density) { topRise.toPx() }
    val cornerPx = with(density) { cornerRadius.toPx() }
    val bubbleSizePx = with(density) { bubbleSize.toPx() }
    val bubbleRadiusPx = bubbleSizePx / 2f
    val bubbleRestYPx = with(density) { bubbleRestY.toPx() }
    val cradleRadiusPx = with(density) { cradleRadius.toPx() }
    val shoulderRadiusPx = with(density) { shoulderRadius.toPx() }
    val notchPath = remember { Path() }
    val shadowColor = remember(palette.isDark) { Color.Black.copy(alpha = if (palette.isDark) 0.36f else 0.14f) }
    val borderStroke = remember(density) { Stroke(width = with(density) { 1.dp.toPx() }) }

    // Draw the tangent-continuous notched bar strictly in the draw phase (zero recomposition per frame).
    Canvas(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .height(totalHeight)
        .onGloballyPositioned {
          if (viewportWidthPx != it.size.width) viewportWidthPx = it.size.width
        }
    ) {
      val notchCenterViewportPx = animatedCenterContentState.value - scrollState.value
      val bubbleCenterYPx = bubbleRestYPx + dropAnim.value * density.density + bubbleRadiusPx
      fillConcentricNotchedBarPath(
        path = notchPath,
        width = size.width,
        height = size.height,
        topY = barTopPx,
        cornerRadius = cornerPx,
        notchCenterX = notchCenterViewportPx,
        bubbleCenterY = bubbleCenterYPx,
        cradleRadius = cradleRadiusPx,
        shoulderRadius = shoulderRadiusPx
      )
      drawPath(path = notchPath, color = shadowColor)
      drawPath(path = notchPath, color = palette.navBg)
      if (palette.isDark) {
        drawPath(path = notchPath, color = palette.navBorder, style = borderStroke)
      }
    }

    Box(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .height(totalHeight)
        .clip(RoundedCornerShape(cornerRadius))
    ) {
      Box(
        modifier = Modifier
          .fillMaxHeight()
          .horizontalScroll(scrollState)
      ) {
        // Move & squash the popped-out yellow bubble strictly on the GPU render layer (zero relayout/recomposition).
        Surface(
          modifier = Modifier
            .size(bubbleSize)
            .graphicsLayer {
              val s = squashAnim.value
              translationX = animatedCenterContentState.value - bubbleRadiusPx
              translationY = bubbleRestYPx + dropAnim.value * density.density
              scaleX = 1f + (1f - s) * 0.36f
              scaleY = s
              shadowElevation = with(density) { 8.dp.toPx() }
              shape = CircleShape
              clip = false
            },
          shape = CircleShape,
          color = palette.navActiveCircle
        ) {}

        Row(
          modifier = Modifier
            .align(Alignment.BottomStart)
            .height(totalHeight),
          verticalAlignment = Alignment.Bottom
        ) {
          Spacer(Modifier.width(startPad))
          primaryEntries.forEachIndexed { index, entry ->
            PanelNavItemSlot(
              entry = entry,
              selected = index == activeIndex,
              width = baseItemWidth,
              pillHeight = pillHeight,
              bubbleSize = bubbleSize,
              totalHeight = totalHeight,
              dropAnim = dropAnim,
              palette = palette,
              reduced = reduced,
              tagPrefix = primaryTagPrefix,
              onPositioned = { left, w ->
                val prev = itemOffsetsPx[index]
                if (prev == null || kotlin.math.abs(prev.first - left) > 0.5f || kotlin.math.abs(prev.second - w) > 0.5f) {
                  itemOffsetsPx[index] = left to w
                }
              },
              onClick = { navigate(entry.targetRoute) }
            )
          }
          if (contextualEntries.isNotEmpty()) {
            Box(
              modifier = Modifier
                .height(pillHeight)
                .padding(horizontal = 6.dp),
              contentAlignment = Alignment.Center
            ) {
              Box(
                modifier = Modifier
                  .width(1.dp)
                  .height(26.dp)
                  .background(palette.navInactive.copy(alpha = 0.28f))
              )
            }
            contextualEntries.forEachIndexed { offset, entry ->
              val index = primaryEntries.size + offset
              PanelNavItemSlot(
                entry = entry,
                selected = index == activeIndex,
                width = contextItemWidth,
                pillHeight = pillHeight,
                bubbleSize = bubbleSize,
                totalHeight = totalHeight,
                dropAnim = dropAnim,
                palette = palette,
                reduced = reduced,
                tagPrefix = contextualTagPrefix,
                onPositioned = { left, w ->
                  val prev = itemOffsetsPx[index]
                  if (prev == null || kotlin.math.abs(prev.first - left) > 0.5f || kotlin.math.abs(prev.second - w) > 0.5f) {
                    itemOffsetsPx[index] = left to w
                  }
                },
                onClick = { navigate(entry.targetRoute) }
              )
            }
          }
          Spacer(Modifier.width(endPad))
        }
      }

      if (barWidthPx > 0f) {
        Box(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .height(pillHeight)
            .clip(RoundedCornerShape(cornerRadius))
        ) {
          Box(
            modifier = Modifier
              .align(Alignment.CenterStart)
              .width(24.dp)
              .fillMaxHeight()
              .graphicsLayer { alpha = leftFadeAlphaState.value }
              .background(Brush.horizontalGradient(listOf(palette.navBg, palette.navBg.copy(alpha = 0f))))
          )
          Box(
            modifier = Modifier
              .align(Alignment.CenterEnd)
              .width(24.dp)
              .fillMaxHeight()
              .graphicsLayer { alpha = rightFadeAlphaState.value }
              .background(Brush.horizontalGradient(listOf(palette.navBg.copy(alpha = 0f), palette.navBg)))
          )
        }
      }
    }
  }
}

private fun fillConcentricNotchedBarPath(
  path: Path,
  width: Float,
  height: Float,
  topY: Float,
  cornerRadius: Float,
  notchCenterX: Float,
  bubbleCenterY: Float,
  cradleRadius: Float,
  shoulderRadius: Float
) = path.apply {
  reset()
  val r = cornerRadius.coerceAtMost(minOf(width, height - topY) / 2f)
  val maxCenter = (width - r * 0.5f).coerceAtLeast(r * 0.5f)
  val cx = notchCenterX.coerceIn(r * 0.5f, maxCenter)

  val rs = shoulderRadius.coerceAtLeast(4f)
  val rc = cradleRadius.coerceAtLeast(rs + 4f)
  val dist = rc + rs
  val dy = (bubbleCenterY - (topY + rs)).coerceIn(-dist + 1f, dist - 1f)
  val dx = sqrt((dist * dist - dy * dy).coerceAtLeast(0f))
  val alphaDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()

  val leftShoulderX = cx - dx
  val rightShoulderX = cx + dx
  val notchVisible = notchCenterX > -(dx + rs) && notchCenterX < width + (dx + rs)

  moveTo(0f, topY + r)
  if (notchVisible && leftShoulderX < r) {
    quadraticTo(0f, topY, leftShoulderX.coerceAtLeast(r * 0.35f), topY)
  } else {
    quadraticTo(0f, topY, r, topY)
  }

  if (notchVisible) {
    if (leftShoulderX > r) lineTo(leftShoulderX, topY)
    val leftSweep = 90f + alphaDeg
    arcTo(
      rect = Rect(leftShoulderX - rs, topY, leftShoulderX + rs, topY + rs * 2f),
      startAngleDegrees = -90f,
      sweepAngleDegrees = leftSweep,
      forceMoveTo = false
    )
    val cradleStart = 180f + alphaDeg
    val cradleSweep = -(180f + 2f * alphaDeg)
    arcTo(
      rect = Rect(cx - rc, bubbleCenterY - rc, cx + rc, bubbleCenterY + rc),
      startAngleDegrees = cradleStart,
      sweepAngleDegrees = cradleSweep,
      forceMoveTo = false
    )
    arcTo(
      rect = Rect(rightShoulderX - rs, topY, rightShoulderX + rs, topY + rs * 2f),
      startAngleDegrees = 180f - alphaDeg,
      sweepAngleDegrees = 90f + alphaDeg,
      forceMoveTo = false
    )
  }

  val rightStart = (width - r).coerceAtLeast(rightShoulderX)
  if (!notchVisible || rightStart > rightShoulderX) lineTo(rightStart, topY)
  quadraticTo(width, topY, width, topY + r)
  lineTo(width, height - r)
  quadraticTo(width, height, width - r, height)
  lineTo(r, height)
  quadraticTo(0f, height, 0f, height - r)
  close()
}

@Composable
private fun PanelNavItemSlot(
  entry: PanelNavEntry,
  selected: Boolean,
  width: Dp,
  pillHeight: Dp,
  bubbleSize: Dp,
  totalHeight: Dp,
  dropAnim: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>,
  palette: PanelThemePalette,
  reduced: Boolean,
  tagPrefix: String,
  onPositioned: (Float, Float) -> Unit,
  onClick: () -> Unit
) {
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val pressScaleState = animateFloatAsState(
    targetValue = if (pressed && !reduced) 0.90f else 1f,
    animationSpec = tween(if (reduced) 0 else 90),
    label = "panelNavPress"
  )
  val iconTint by animateColorAsState(
    targetValue = if (selected) palette.navActiveIcon else palette.navInactive,
    animationSpec = tween(if (reduced) 0 else 160),
    label = "panelNavIconTint"
  )
  val labelColor by animateColorAsState(
    targetValue = if (selected) palette.navActiveLabel else palette.navInactive,
    animationSpec = tween(if (reduced) 0 else 160),
    label = "panelNavLabelColor"
  )
  // Bubble center = bubbleRestY (4.dp) + bubbleRadius (22.dp) = 26.dp.
  // Unselected icon box center = topRise (22.dp) + topPad (12.dp) + 12.dp = 46.dp.
  // Lift by -20.dp to place the active icon dead-center inside the yellow circle.
  val iconLiftDpState = animateFloatAsState(
    targetValue = if (selected) -20f else 0f,
    animationSpec = if (reduced) tween(0) else spring(
      dampingRatio = 0.74f,
      stiffness = 760f
    ),
    label = "panelNavIconLift"
  )

  Box(
    modifier = Modifier
      .width(width)
      .height(totalHeight)
      .onGloballyPositioned { coords ->
        onPositioned(coords.positionInParent().x, coords.size.width.toFloat())
      }
      .graphicsLayer {
        val ps = pressScaleState.value
        scaleX = ps
        scaleY = ps
      }
      .clickable(
        interactionSource = interaction,
        indication = null,
        onClick = onClick
      )
      .testTag(tagPrefix + entry.label)
      .semantics {
        this.selected = selected
        role = Role.Tab
        contentDescription = entry.label
      },
    contentAlignment = Alignment.BottomCenter
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .height(pillHeight)
        .padding(start = 2.dp, end = 2.dp, top = 12.dp, bottom = 9.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      Box(
        modifier = Modifier
          .size(width = bubbleSize, height = 24.dp)
          .graphicsLayer {
            val lift = iconLiftDpState.value
            val drop = if (selected) dropAnim.value else 0f
            translationY = (lift + drop) * density
          },
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = entry.icon,
          contentDescription = null,
          modifier = Modifier.size(21.dp),
          tint = iconTint
        )
      }
      Text(
        text = entry.label.uppercase(),
        modifier = Modifier
          .fillMaxWidth()
          .testTag(tagPrefix + entry.label + "_label"),
        fontFamily = PanelFontFamily,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        fontSize = 9.sp,
        lineHeight = 12.sp,
        letterSpacing = 0.sp,
        color = labelColor,
        maxLines = 1,
        textAlign = TextAlign.Center
      )
    }
  }
}

/** Soft bottom scrim so content gently fades behind the floating navbar without a hard rectangle. */
@Composable
fun PanelNavScrim(canvasColor: Color, modifier: Modifier = Modifier) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(106.dp)
      .background(
        Brush.verticalGradient(
          listOf(Color.Transparent, canvasColor.copy(alpha = 0.42f), canvasColor.copy(alpha = 0.88f))
        )
      )
  )
}

/**
 * Shared full-bleed role hero header with organic blobs, optional character artwork
 * slot ([characterRes] — leave null until role illustrations are provided), optional
 * top slot (e.g. context chip or child switcher), bold Inter greeting, optional action
 * pill, and horizontal stats row.
 */
@Composable
fun PanelHeroCard(
  dateLabel: String,
  overline: String,
  greeting: String,
  metrics: List<PanelHeroMetric>,
  palette: PanelThemePalette,
  @DrawableRes characterRes: Int? = null,
  characterWidth: Dp = 166.dp,
  characterHeight: Dp = 108.dp,
  characterEndPadding: Dp = 8.dp,
  characterBottomPadding: Dp = 2.dp,
  actionLabel: String? = null,
  actionIcon: ImageVector? = null,
  onAction: (() -> Unit)? = null,
  topLeadingSlot: (@Composable () -> Unit)? = null,
  headerSlot: (@Composable () -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(bottomStart = PanelDims.heroBottomRadius, bottomEnd = PanelDims.heroBottomRadius))
      .background(palette.hero)
  ) {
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

    // Optional character slot anchored bottom-right (populated per role as PNGs arrive).
    if (characterRes != null) {
      Image(
        painter = painterResource(id = characterRes),
        contentDescription = null,
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(end = characterEndPadding, bottom = characterBottomPadding)
          .width(characterWidth)
          .height(characterHeight),
        contentScale = ContentScale.Fit
      )
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        if (topLeadingSlot != null) {
          topLeadingSlot()
        } else {
          Spacer(Modifier.width(1.dp))
        }
        Text(
          dateLabel,
          fontFamily = PanelFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 10.sp,
          letterSpacing = 0.9.sp,
          color = palette.onHeroMuted
        )
      }

      if (headerSlot != null) {
        headerSlot()
      }

      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          overline,
          fontFamily = PanelFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 9.5.sp,
          letterSpacing = 0.9.sp,
          color = palette.onHeroMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          greeting,
          fontFamily = PanelFontFamily,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 26.sp,
          lineHeight = 30.sp,
          letterSpacing = (-0.6).sp,
          color = palette.onHero
        )
      }

      if (actionLabel != null && onAction != null) {
        Surface(
          onClick = onAction,
          shape = CircleShape,
          color = palette.heroButtonBg
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            if (actionIcon != null) {
              Icon(
                actionIcon,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = palette.heroButtonText
              )
            }
            Text(
              actionLabel,
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 12.sp,
              color = palette.heroButtonText
            )
          }
        }
      }

      if (metrics.isNotEmpty()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(20.dp),
          verticalAlignment = Alignment.Bottom
        ) {
          metrics.forEach { metric ->
            val mod = if (metric.onClick != null) Modifier.clickable(onClick = metric.onClick) else Modifier
            Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(1.dp)) {
              Text(
                metric.value,
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 23.sp,
                lineHeight = 25.sp,
                color = palette.onHero
              )
              Text(
                metric.label,
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                letterSpacing = 0.8.sp,
                color = palette.onHeroMuted
              )
            }
          }
        }
      }
    }
  }
}

/**
 * Solid semantic urgency card with matching soft hero-style background blobs.
 * Coral-red is reserved for very urgent / overdue / money dues, orange for soon,
 * yellow for needs-your-name/pending decisions, mint for clear/done.
 */
@Composable
fun PanelUrgencyCard(
  overline: String,
  title: String,
  tone: PanelUrgencyTone,
  palette: PanelThemePalette,
  modifier: Modifier = Modifier,
  buttonLabel: String? = "Open",
  subtitle: String? = null,
  onClick: () -> Unit
) {
  val dark = palette.isDark
  val bg = when (tone) {
    PanelUrgencyTone.CORAL_URGENT -> if (dark) Color(0xFFA63D31) else Color(0xFFE05A47)
    PanelUrgencyTone.ORANGE_SOON -> if (dark) Color(0xFFB8661B) else Color(0xFFF69E3D)
    PanelUrgencyTone.YELLOW_PENDING -> if (dark) Color(0xFFD0A320) else Color(0xFFFFD84D)
    PanelUrgencyTone.MINT_CLEAR -> if (dark) Color(0xFF1F5C41) else Color(0xFFA8E6C1)
    PanelUrgencyTone.LAVENDER_INFO -> if (dark) Color(0xFF3A2F63) else Color(0xFFC3B2FF)
  }
  val blob = when (tone) {
    PanelUrgencyTone.CORAL_URGENT -> if (dark) Color(0xFFBE4D3F) else Color(0xFFEC7462)
    PanelUrgencyTone.ORANGE_SOON -> if (dark) Color(0xFFCF7B2C) else Color(0xFFFFB45C)
    PanelUrgencyTone.YELLOW_PENDING -> if (dark) Color(0xFFE1B73B) else Color(0xFFFFE57D)
    PanelUrgencyTone.MINT_CLEAR -> if (dark) Color(0xFF2B7554) else Color(0xFFC6F0D8)
    PanelUrgencyTone.LAVENDER_INFO -> if (dark) Color(0xFF4B3D7E) else Color(0xFFD5C8FF)
  }
  val titleInk = when (tone) {
    PanelUrgencyTone.CORAL_URGENT -> Color.White
    PanelUrgencyTone.ORANGE_SOON -> if (dark) Color(0xFFFFF6ED) else Color(0xFF331800)
    PanelUrgencyTone.YELLOW_PENDING -> Color(0xFF2E2100)
    PanelUrgencyTone.MINT_CLEAR -> if (dark) Color(0xFFEAFAF0) else Color(0xFF0F3B26)
    PanelUrgencyTone.LAVENDER_INFO -> if (dark) Color(0xFFF2EDFF) else Color(0xFF241457)
  }
  val metaInk = when (tone) {
    PanelUrgencyTone.CORAL_URGENT -> Color(0xFFFFE5E0)
    PanelUrgencyTone.ORANGE_SOON -> if (dark) Color(0xFFFFE3C2) else Color(0xFF5C2D00)
    PanelUrgencyTone.YELLOW_PENDING -> Color(0xFF5C4300)
    PanelUrgencyTone.MINT_CLEAR -> if (dark) Color(0xFFB3E8CB) else Color(0xFF14543A)
    PanelUrgencyTone.LAVENDER_INFO -> if (dark) Color(0xFFCEC2F7) else Color(0xFF46357D)
  }

  Surface(
    onClick = onClick,
    modifier = modifier.clip(RoundedCornerShape(20.dp)),
    shape = RoundedCornerShape(20.dp),
    color = bg,
    shadowElevation = if (dark) 0.dp else 2.dp
  ) {
    Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))) {
      Canvas(modifier = Modifier.matchParentSize()) {
        drawCircle(
          color = blob.copy(alpha = 0.72f),
          radius = size.height * 0.95f,
          center = Offset(size.width * 0.88f, size.height * 0.18f)
        )
        drawCircle(
          color = blob.copy(alpha = 0.45f),
          radius = size.height * 0.65f,
          center = Offset(size.width * 0.16f, size.height * 1.1f)
        )
      }
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            overline,
            fontFamily = PanelFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 0.7.sp,
            color = metaInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            title,
            fontFamily = PanelFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp,
            color = titleInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          if (!subtitle.isNullOrBlank()) {
            Text(
              subtitle,
              fontFamily = PanelFontFamily,
              fontSize = 12.sp,
              color = metaInk,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
        if (buttonLabel != null) {
          Surface(shape = CircleShape, color = Color(0xFF17161A)) {
            Text(
              buttonLabel,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 12.sp,
              color = Color.White
            )
          }
        }
      }
    }
  }
}

/** Bold section heading with optional muted right-aligned action label. */
@Composable
fun PanelSectionHeader(
  title: String,
  palette: PanelThemePalette,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween
  ) {
    Text(
      title,
      fontFamily = PanelFontFamily,
      fontWeight = FontWeight.ExtraBold,
      fontSize = 18.sp,
      color = palette.ink
    )
    if (actionLabel != null && onAction != null) {
      Text(
        actionLabel,
        modifier = Modifier
          .clip(RoundedCornerShape(8.dp))
          .clickable(onClick = onAction)
          .padding(horizontal = 4.dp, vertical = 2.dp),
        fontFamily = PanelFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        letterSpacing = 0.8.sp,
        color = palette.muted
      )
    }
  }
}

/** Tinted 2-column shortcut tile used across all role dashboards. */
@Composable
fun PanelShortcutTile(
  title: String,
  icon: ImageVector,
  wash: Color,
  badge: Color,
  iconTint: Color,
  palette: PanelThemePalette,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  tag: String = ""
) {
  Surface(
    onClick = onClick,
    modifier = modifier
      .heightIn(min = 58.dp)
      .then(if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier)
      .semantics { role = Role.Button },
    shape = RoundedCornerShape(16.dp),
    color = wash,
    border = BorderStroke(1.dp, badge.copy(alpha = if (palette.isDark) 0.25f else 0.35f))
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
      Surface(shape = RoundedCornerShape(9.dp), color = badge) {
        Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = iconTint
          )
        }
      }
      Text(
        title,
        modifier = Modifier.weight(1f),
        fontFamily = PanelFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        color = palette.ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Icon(
        Icons.Outlined.ChevronRight,
        contentDescription = null,
        modifier = Modifier.size(16.dp),
        tint = palette.muted
      )
    }
  }
}

/** Calm airy timeline row shared by Student Home and Teacher Home. */
@Composable
fun PanelTimelineRow(
  timeLabel: String,
  title: String,
  meta: String,
  isFirst: Boolean,
  isLast: Boolean,
  isLive: Boolean,
  isNext: Boolean,
  isEnded: Boolean,
  palette: PanelThemePalette,
  progressFraction: Float = 0f,
  minutesLeft: Long? = null,
  onClick: () -> Unit
) {
  val timeWidth = 48.dp
  val railWidth = 26.dp
  val upcomingLine = palette.railLine
  val activeLine = if (palette.isDark) palette.lavender.copy(alpha = 0.7f) else palette.lavender
  val endedLine = palette.mint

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

        if (!isFirst && cy - gapR > 0f) {
          drawLine(
            color = if (isEnded || isLive) endedLine.copy(alpha = 0.85f) else upcomingLine,
            start = Offset(x, 0f),
            end = Offset(x, cy - gapR),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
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
            cap = StrokeCap.Round
          )
        }

        when {
          isLive -> {
            drawCircle(palette.yellow.copy(alpha = 0.24f), radius = 9.dp.toPx(), center = Offset(x, cy))
            drawCircle(palette.yellow, radius = 4.8.dp.toPx(), center = Offset(x, cy))
          }
          isEnded -> {
            drawCircle(palette.mint, radius = 5.5.dp.toPx(), center = Offset(x, cy))
            val checkInk = Color(0xFF0F3B26)
            val checkW = 1.4.dp.toPx()
            drawLine(checkInk, Offset(x - 2.3.dp.toPx(), cy + 0.1.dp.toPx()), Offset(x - 0.5.dp.toPx(), cy + 1.9.dp.toPx()), strokeWidth = checkW, cap = StrokeCap.Round)
            drawLine(checkInk, Offset(x - 0.5.dp.toPx(), cy + 1.9.dp.toPx()), Offset(x + 2.4.dp.toPx(), cy - 1.7.dp.toPx()), strokeWidth = checkW, cap = StrokeCap.Round)
          }
          isNext -> {
            val nextColor = if (palette.isDark) palette.lavender else Color(0xFF7B63D6)
            drawCircle(nextColor, radius = 5.dp.toPx(), center = Offset(x, cy), style = Stroke(width = 1.8.dp.toPx()))
            drawCircle(nextColor, radius = 2.dp.toPx(), center = Offset(x, cy))
          }
          else -> {
            drawCircle(palette.railDot, radius = 4.2.dp.toPx(), center = Offset(x, cy), style = Stroke(width = 1.6.dp.toPx()))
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
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                  title,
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
          Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(liveTrackBg)) {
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
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              title,
              fontFamily = PanelFontFamily,
              fontWeight = if (isNext) FontWeight.ExtraBold else FontWeight.Bold,
              fontSize = 15.sp,
              lineHeight = 19.sp,
              color = if (isEnded) palette.muted else palette.ink,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            if (isNext) {
              Surface(shape = CircleShape, color = palette.lavenderWash) {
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

/** Clean white/obsidian rounded card matching PanelPalette across all roles. */
@Composable
fun PanelInfoCard(
  palette: PanelThemePalette,
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit
) {
  val border = BorderStroke(1.dp, palette.hairline)
  val shape = RoundedCornerShape(18.dp)
  if (onClick == null) {
    Surface(modifier = modifier.fillMaxWidth(), shape = shape, color = palette.card, border = border) {
      Column(content = content)
    }
  } else {
    Surface(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = shape, color = palette.card, border = border) {
      Column(content = content)
    }
  }
}

/**
 * Editorial sub-page header with rounded back icon well, optional uppercase overline,
 * bold Inter title, and trailing actions — shared across Principal, Teacher, and Student.
 */
@Composable
fun PanelSubPageHeader(
  title: String,
  palette: PanelThemePalette,
  modifier: Modifier = Modifier,
  overline: String? = null,
  onBack: (() -> Unit)? = LocalWorkspaceBack.current,
  actions: @Composable RowScope.() -> Unit = {}
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    if (onBack != null) {
      Surface(
        onClick = onBack,
        shape = RoundedCornerShape(12.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.hairline),
        modifier = Modifier.size(40.dp)
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = "Back",
            modifier = Modifier.size(20.dp),
            tint = palette.ink
          )
        }
      }
    }
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
      if (!overline.isNullOrBlank()) {
        Text(
          overline.uppercase(),
          fontFamily = PanelFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 9.5.sp,
          letterSpacing = 0.8.sp,
          color = palette.muted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
      Text(
        title,
        fontFamily = PanelFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.5).sp,
        color = palette.ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), content = actions)
  }
}

/**
 * Hero-style pastel summary card with soft corner organic blob for secondary screens
 * (Fees due, Attendance %, Student/Staff count, Results summary, Library).
 */
@Composable
fun PanelHeroSummaryBanner(
  overline: String,
  value: String,
  subtitle: String,
  icon: ImageVector,
  tone: PanelUrgencyTone,
  palette: PanelThemePalette,
  modifier: Modifier = Modifier,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null
) {
  val dark = palette.isDark
  val bg = when (tone) {
    PanelUrgencyTone.CORAL_URGENT -> if (dark) Color(0xFF47231B) else Color(0xFFFFB49F)
    PanelUrgencyTone.ORANGE_SOON -> if (dark) Color(0xFF4D2E12) else Color(0xFFFFCF91)
    PanelUrgencyTone.YELLOW_PENDING -> if (dark) Color(0xFF3A2F10) else Color(0xFFFFE57F)
    PanelUrgencyTone.MINT_CLEAR -> if (dark) Color(0xFF17382A) else Color(0xFFB3EBC9)
    PanelUrgencyTone.LAVENDER_INFO -> if (dark) Color(0xFF2B2447) else Color(0xFFD5C8FF)
  }
  val blob = when (tone) {
    PanelUrgencyTone.CORAL_URGENT -> if (dark) Color(0xFF5B2D23) else Color(0xFFFFC9B9)
    PanelUrgencyTone.ORANGE_SOON -> if (dark) Color(0xFF633A17) else Color(0xFFFFDFB5)
    PanelUrgencyTone.YELLOW_PENDING -> if (dark) Color(0xFF4D3E16) else Color(0xFFFFEEAA)
    PanelUrgencyTone.MINT_CLEAR -> if (dark) Color(0xFF214D3A) else Color(0xFFCCF4DC)
    PanelUrgencyTone.LAVENDER_INFO -> if (dark) Color(0xFF39305C) else Color(0xFFE3DCFF)
  }
  val titleInk = when (tone) {
    PanelUrgencyTone.CORAL_URGENT -> if (dark) Color(0xFFFFEAE3) else Color(0xFF5C1907)
    PanelUrgencyTone.ORANGE_SOON -> if (dark) Color(0xFFFFF0DD) else Color(0xFF542800)
    PanelUrgencyTone.YELLOW_PENDING -> if (dark) Color(0xFFFFF0B8) else Color(0xFF3A2A00)
    PanelUrgencyTone.MINT_CLEAR -> if (dark) Color(0xFFEAFAF0) else Color(0xFF0E3924)
    PanelUrgencyTone.LAVENDER_INFO -> if (dark) Color(0xFFF2EDFF) else Color(0xFF241457)
  }
  val metaInk = titleInk.copy(alpha = 0.78f)
  val iconWell = if (dark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.65f)

  Surface(
    modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)),
    shape = RoundedCornerShape(22.dp),
    color = bg
  ) {
    Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))) {
      Canvas(modifier = Modifier.matchParentSize()) {
        drawCircle(
          color = blob.copy(alpha = 0.75f),
          radius = size.width * 0.28f,
          center = Offset(size.width * 0.94f, size.height * 0.14f)
        )
      }
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              overline.uppercase(),
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 9.5.sp,
              letterSpacing = 0.8.sp,
              color = metaInk,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              value,
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 26.sp,
              lineHeight = 30.sp,
              letterSpacing = (-0.6).sp,
              color = titleInk,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
              Text(
                subtitle,
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = metaInk,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
          Surface(shape = RoundedCornerShape(14.dp), color = iconWell) {
            Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
              Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp), tint = titleInk)
            }
          }
        }
        if (actionLabel != null && onAction != null) {
          Surface(onClick = onAction, shape = CircleShape, color = if (dark) Color(0xFFF6EFE6) else Color(0xFF17161A)) {
            Text(
              actionLabel,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 12.sp,
              color = if (dark) Color(0xFF17161A) else Color.White
            )
          }
        }
      }
    }
  }
}

/** Consistent rounded hairline row card with tinted rounded-square icon well. */
@Composable
fun PanelSettingRowCard(
  title: String,
  icon: ImageVector,
  iconBg: Color,
  iconTint: Color,
  palette: PanelThemePalette,
  modifier: Modifier = Modifier,
  value: String = "",
  onClick: () -> Unit
) {
  Surface(
    onClick = onClick,
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = palette.card,
    border = BorderStroke(1.dp, palette.hairline)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 56.dp)
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Surface(shape = RoundedCornerShape(11.dp), color = iconBg) {
        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
          Icon(icon, null, Modifier.size(19.dp), tint = iconTint)
        }
      }
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(title, fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (value.isNotBlank()) {
          Text(value, fontFamily = PanelFontFamily, fontSize = 12.sp, color = palette.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
      Icon(Icons.Outlined.ChevronRight, null, Modifier.size(18.dp), tint = palette.mutedSoft)
    }
  }
}

/**
 * Full-bleed curved parabolic hero band with clipPath-masked organic blobs,
 * rounded-square back icon well, uppercase overline, bold title, optional
 * trailing pill, and arbitrary rich content (rings, counter pills, search, etc.).
 */
@Composable
fun PanelParabolicBand(
  overline: String,
  title: String,
  tone: PanelUrgencyTone,
  palette: PanelThemePalette,
  modifier: Modifier = Modifier,
  onBack: (() -> Unit)? = LocalWorkspaceBack.current,
  trailing: (@Composable () -> Unit)? = null,
  overrideBg: Color? = null,
  overrideBlob: Color? = null,
  overrideInk: Color? = null,
  overrideMuted: Color? = null,
  sagitta: Dp = 12.dp,
  bottomPadding: Dp = 24.dp,
  content: @Composable ColumnScope.(ink: Color, muted: Color) -> Unit = { _, _ -> }
) {
  val dark = palette.isDark
  val bg = overrideBg ?: when (tone) {
    PanelUrgencyTone.CORAL_URGENT -> if (dark) Color(0xFF47231B) else Color(0xFFFFB19B)
    PanelUrgencyTone.ORANGE_SOON -> if (dark) Color(0xFF4D2E12) else Color(0xFFFFCF91)
    PanelUrgencyTone.YELLOW_PENDING -> if (dark) Color(0xFF332910) else Color(0xFFFFDC4E)
    PanelUrgencyTone.MINT_CLEAR -> if (dark) Color(0xFF163829) else Color(0xFFA8E6C1)
    PanelUrgencyTone.LAVENDER_INFO -> if (dark) Color(0xFF282047) else Color(0xFFC9B7FF)
  }
  val blob = overrideBlob ?: when (tone) {
    PanelUrgencyTone.CORAL_URGENT -> if (dark) Color(0xFF5C2D22) else Color(0xFFFFC7B7)
    PanelUrgencyTone.ORANGE_SOON -> if (dark) Color(0xFF633A17) else Color(0xFFFFDFB5)
    PanelUrgencyTone.YELLOW_PENDING -> if (dark) Color(0xFF473A18) else Color(0xFFFFE885)
    PanelUrgencyTone.MINT_CLEAR -> if (dark) Color(0xFF214E3A) else Color(0xFFC5F2D7)
    PanelUrgencyTone.LAVENDER_INFO -> if (dark) Color(0xFF382E61) else Color(0xFFD8CBFF)
  }
  val ink = overrideInk ?: when (tone) {
    PanelUrgencyTone.CORAL_URGENT -> if (dark) Color(0xFFFFEAE3) else Color(0xFF5C1907)
    PanelUrgencyTone.ORANGE_SOON -> if (dark) Color(0xFFFFF0DD) else Color(0xFF542800)
    PanelUrgencyTone.YELLOW_PENDING -> if (dark) Color(0xFFFFF1C2) else Color(0xFF2B1F00)
    PanelUrgencyTone.MINT_CLEAR -> if (dark) Color(0xFFECFAF1) else Color(0xFF0E3924)
    PanelUrgencyTone.LAVENDER_INFO -> if (dark) Color(0xFFF3EEFF) else Color(0xFF221352)
  }
  val muted = overrideMuted ?: ink.copy(alpha = 0.72f)

  val bandPath = remember { Path() }
  Box(modifier = modifier.fillMaxWidth()) {
    Canvas(modifier = Modifier.matchParentSize()) {
      val s = sagitta.toPx()
      val w = size.width
      val h = size.height
      bandPath.reset()
      bandPath.moveTo(0f, 0f)
      bandPath.lineTo(w, 0f)
      bandPath.lineTo(w, h)
      bandPath.quadraticTo(w / 2f, h - s * 2f, 0f, h)
      bandPath.close()
      drawPath(bandPath, color = bg)
      clipPath(bandPath) {
        drawCircle(color = blob.copy(alpha = 0.72f), radius = w * 0.34f, center = Offset(w * 0.90f, h * 0.16f))
        drawCircle(color = blob.copy(alpha = 0.36f), radius = w * 0.22f, center = Offset(w * 0.08f, h * 0.70f))
      }
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = bottomPadding),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        if (onBack != null) {
          Surface(
            onClick = onBack,
            shape = RoundedCornerShape(12.dp),
            color = if (dark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.65f),
            modifier = Modifier.size(38.dp)
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", Modifier.size(19.dp), tint = ink)
            }
          }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
          Text(
            overline.uppercase(),
            fontFamily = PanelFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.5.sp,
            letterSpacing = 0.9.sp,
            color = muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            title,
            fontFamily = PanelFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 21.sp,
            lineHeight = 24.sp,
            letterSpacing = (-0.4).sp,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        if (trailing != null) trailing()
      }
      content(ink, muted)
    }
  }
}

/** Signature rotated rounded-diamond badge shared across Schedule, Results, Assignments, and lists. */
@Composable
fun PanelDiamondBadge(
  icon: ImageVector,
  wash: Color,
  tint: Color,
  modifier: Modifier = Modifier,
  size: Dp = 44.dp
) {
  val inner = size * 0.80f
  Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
    Box(
      modifier = Modifier
        .size(inner)
        .rotate(45f)
        .clip(RoundedCornerShape(size * 0.23f))
        .background(wash)
    )
    Icon(icon, contentDescription = null, modifier = Modifier.size(size * 0.43f), tint = tint)
  }
}

/** Clean radial progress ring for parabolic header bands. */
@Composable
fun PanelMiniRing(
  percent: Int,
  label: String,
  ink: Color,
  muted: Color,
  trackColor: Color,
  fillColor: Color,
  modifier: Modifier = Modifier,
  diameter: Dp = 90.dp,
  strokeWidth: Dp = 9.dp,
  showDashWhenEmpty: Boolean = false,
  isEmpty: Boolean = false
) {
  Box(modifier = modifier.size(diameter), contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
      val sw = strokeWidth.toPx()
      val arcSize = Size(size.width - sw, size.height - sw)
      val topLeft = Offset(sw / 2f, sw / 2f)
      drawArc(trackColor, 0f, 360f, false, topLeft, arcSize, style = Stroke(sw, cap = StrokeCap.Round))
      if (!isEmpty) {
        drawArc(
          fillColor,
          -90f,
          (360f * percent.coerceIn(0, 100) / 100f).coerceAtLeast(8f),
          false,
          topLeft,
          arcSize,
          style = Stroke(sw, cap = StrokeCap.Round)
        )
      }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        if (isEmpty && showDashWhenEmpty) "—" else "$percent%",
        fontFamily = PanelFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 19.sp,
        lineHeight = 21.sp,
        color = ink
      )
      Text(
        label.uppercase(),
        fontFamily = PanelFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 7.5.sp,
        letterSpacing = 0.5.sp,
        color = muted
      )
    }
  }
}

/** Interactive counter pill (e.g. All / Due / Done or Pending / Reviewed) inside parabolic bands. */
@Composable
fun PanelBandCounterPill(
  label: String,
  count: String,
  active: Boolean,
  ink: Color,
  muted: Color,
  dark: Boolean,
  modifier: Modifier = Modifier,
  onClick: () -> Unit
) {
  Surface(
    onClick = onClick,
    modifier = modifier.semantics {
      selected = active
      role = Role.Tab
    },
    shape = RoundedCornerShape(15.dp),
    color = if (active) {
      if (dark) Color(0xFFFFD84D) else Color(0xFF17161A)
    } else {
      if (dark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.56f)
    }
  ) {
    Column(
      modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
      Text(
        count,
        fontFamily = PanelFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 17.sp,
        color = if (active) (if (dark) Color(0xFF17161A) else Color.White) else ink,
        maxLines = 1
      )
      Text(
        label.uppercase(),
        fontFamily = PanelFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 8.5.sp,
        letterSpacing = 0.6.sp,
        color = if (active) (if (dark) Color(0xFF3E2E00) else Color(0xFFD5CFC5)) else muted,
        maxLines = 1
      )
    }
  }
}

