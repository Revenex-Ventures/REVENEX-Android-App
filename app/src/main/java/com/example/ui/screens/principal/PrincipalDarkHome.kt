package com.example.ui.screens.principal

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.datasource.DataMode
import com.example.data.model.LeaveStatus
import com.example.data.repository.ErpDataRepository
import com.example.ui.components.*
import com.example.ui.navigation.Screen
import com.example.ui.screens.attendance.parseSchoolRecordDate
import com.example.ui.screens.dashboard.dashboardEventIsUpcoming
import com.example.ui.theme.*
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class PrincipalActionCardItem(
  val indexLabel: String,
  val overline: String,
  val title: String,
  val meta: String,
  val peekValue: String,
  val buttonLabel: String,
  val testTag: String,
  val onClick: () -> Unit
)

private data class PrincipalPanelShortcut(
  val label: String,
  val icon: ImageVector,
  val route: String,
  val wash: Color,
  val badge: Color,
  val tint: Color
)

/**
 * Approved Principal Home matched closely to the user's reference layout:
 *  - Soft warm cream canvas with subtle top-left amber and mid-right lavender glows
 *  - Rounded-square dark initials badge + concise "Morning/Evening, Dr. Sharma" header
 *  - Clean butter-yellow action hero card with equal-height aligned 01 / 02 cards,
 *    connected progress track pill, SWIPE › hint, and optional top-right [characterRes]
 *  - Clean salmon-coral fees card with crisp donut gauge & roomy COLLECTED label
 *  - Clean lavender register card with subtle corner arc & nested mint notice strip
 *  - Upcoming section peeking above our exact tightened liquid-notch floating navbar
 */
@Composable
fun PrincipalPanelHome(
  repository: ErpDataRepository,
  navigate: (String) -> Unit,
  dark: Boolean,
  @DrawableRes characterRes: Int? = R.drawable.principal_hero_character
) {
  val actor by repository.currentUser.collectAsState()
  val students by repository.students.collectAsState()
  val staff by repository.teachers.collectAsState()
  val registers by repository.classAttendance.collectAsState()
  val invoices by repository.invoices.collectAsState()
  val leaves by repository.leaveRequests.collectAsState()
  val cards by repository.reportCards.collectAsState()
  val events by repository.events.collectAsState()
  val notices by repository.notices.collectAsState()
  val mode by repository.dataMode.collectAsState()

  val palette = principalPanelPalette(dark)
  val fontScale = LocalDensity.current.fontScale

  val nowZdt = ZonedDateTime.now(ZoneId.of("Asia/Kolkata"))
  val today = nowZdt.toLocalDate()
  val shortDate = today.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.US)).uppercase(Locale.US)
  val fullDate = today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.US))
  val timeLabel = nowZdt.format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))

  // Format formal greeting name concisely like "Dr. Sharma" (title + last name).
  val rawParts = actor.name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
  val titlePrefix = rawParts.firstOrNull()?.takeIf {
    it.lowercase(Locale.US) in setOf("dr.", "dr", "prof.", "prof", "mr.", "mr", "mrs.", "mrs", "ms.", "ms")
  }
  val nameBody = if (titlePrefix != null) rawParts.drop(1) else rawParts
  val formalShortName = when {
    titlePrefix != null && nameBody.isNotEmpty() -> "$titlePrefix ${nameBody.last()}"
    nameBody.isNotEmpty() -> nameBody.first()
    else -> actor.name
  }
  val initials = nameBody.take(2)
    .joinToString("") { it.first().uppercaseChar().toString() }
    .ifBlank { "PR" }

  val session = students.map { it.sessionId }.distinct().singleOrNull().orEmpty()
  val latest = registers.values.mapNotNull { parseSchoolRecordDate(it.date) }.maxOrNull()
  val records = registers.values.filter { parseSchoolRecordDate(it.date) == latest }
  val totalEntries = records.sumOf { it.totalStudents }
  val presentEntries = records.sumOf { it.presentCount + it.lateCount + it.excusedCount }

  val pendingLeaveList = leaves.filter { it.status == LeaveStatus.PENDING }
  val openInvoices = invoices.filter { it.pendingAmount > 0 }
  val overdueCount = openInvoices.count { inv ->
    val due = parseSchoolRecordDate(inv.dueDate)
    due != null && due.isBefore(today)
  }
  val paidTotal = invoices.sumOf { it.paidAmount }
  val pendingTotal = invoices.sumOf { it.pendingAmount }
  val billedTotal = paidTotal + pendingTotal
  val collectedPct = if (billedTotal > 0L) ((paidTotal * 100.0) / billedTotal).toInt().coerceIn(0, 100) else 0

  val reviewCount = cards.count {
    !it.published && it.scores.any { score -> mode != DataMode.SUPABASE_DEMO || score.reviewState == "SUBMITTED" }
  }

  val actionItems = buildList {
    pendingLeaveList.forEach { req ->
      add(
        PrincipalActionCardItem(
          indexLabel = "",
          overline = "LEAVE REQUEST",
          title = "${req.applicantName}'s leave",
          meta = listOfNotNull(
            req.classOrDept.takeIf { it.isNotBlank() },
            req.leaveType.replace(" Leave", "", ignoreCase = true).lowercase(Locale.US).takeIf { it.isNotBlank() },
            run {
              val s = parseSchoolRecordDate(req.startDate)
              val e = parseSchoolRecordDate(req.endDate)
              when {
                s != null && e != null && s.month == e.month -> "${s.dayOfMonth}–${e.dayOfMonth} ${s.format(DateTimeFormatter.ofPattern("MMM", Locale.US))}"
                s != null && e != null -> "${s.format(DateTimeFormatter.ofPattern("d MMM", Locale.US))}–${e.format(DateTimeFormatter.ofPattern("d MMM", Locale.US))}"
                req.startDate.isNotBlank() -> req.startDate
                else -> null
              }
            }
          ).joinToString(" · "),
          peekValue = req.leaveType.substringBefore(' ').ifBlank { "Pending" },
          buttonLabel = "Approve leave",
          testTag = if (isEmpty()) "principal_attention_0" else "",
          onClick = { navigate(Screen.PrincipalApprovalDetail.createRoute(req.id)) }
        )
      )
    }
    if (openInvoices.isNotEmpty()) {
      add(
        PrincipalActionCardItem(
          indexLabel = "",
          overline = "UNPAID FEES",
          title = if (openInvoices.size == 1) "1 invoice open" else "${openInvoices.size} invoices open",
          meta = "${principalMoney(pendingTotal)} outstanding" + if (overdueCount > 0) " · $overdueCount overdue" else "",
          peekValue = principalMoney(pendingTotal),
          buttonLabel = "Review fees",
          testTag = "principal_attention_1",
          onClick = { navigate(Screen.Fees.route) }
        )
      )
    }
    if (reviewCount > 0) {
      add(
        PrincipalActionCardItem(
          indexLabel = "",
          overline = "RESULT REVIEW",
          title = if (reviewCount == 1) "1 result draft" else "$reviewCount result drafts",
          meta = "${staff.size} staff members active",
          peekValue = "$reviewCount drafts",
          buttonLabel = "Review marks",
          testTag = "",
          onClick = { navigate(Screen.ReportCard.route) }
        )
      )
    }
  }.mapIndexed { i, item ->
    item.copy(indexLabel = (i + 1).toString().padStart(2, '0'))
  }

  var activeActionIdx by remember(actionItems.size) { mutableIntStateOf(0) }
  var dragAccum by remember { mutableFloatStateOf(0f) }

  var contextOpen by remember { mutableStateOf(false) }
  if (contextOpen) {
    AlertDialog(
      onDismissRequest = { contextOpen = false },
      title = { Text("School context", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm8)) {
          SchoolDetailRow("School", actor.schoolId)
          SchoolDetailRow("Session", session.ifBlank { "Not available" })
          Text(
            "Students: ${students.count { it.status == "ACTIVE" }} active. Attendance: ${latest ?: "no saved date"} · $totalEntries saved entries. Collected: loaded session ledger.",
            style = MaterialTheme.typography.bodySmall,
            fontFamily = PanelFontFamily
          )
        }
      },
      confirmButton = { TextButton(onClick = { contextOpen = false }) { Text("Done") } }
    )
  }

  val shortcuts = listOf(
    PrincipalPanelShortcut("Students", PrincipalIcons.Students, Screen.Students.route, palette.lavenderWash, palette.lavender, palette.onLavender),
    PrincipalPanelShortcut("Staff", PrincipalIcons.Staff, Screen.Teachers.route, palette.lavenderWash, palette.lavender, palette.onLavender),
    PrincipalPanelShortcut("Attendance", PrincipalIcons.Attendance, Screen.PrincipalAttendance.route, palette.mintWash, palette.mint, Color(0xFF0F3B26)),
    PrincipalPanelShortcut("Academics", PrincipalIcons.Academics, Screen.Academics.route, palette.yellowWash, palette.yellow, Color(0xFF3A2A00)),
    PrincipalPanelShortcut("Fees", PrincipalIcons.Fees, Screen.Fees.route, palette.coralWash, palette.coral, Color(0xFF7D2A10)),
    PrincipalPanelShortcut("Reports", PrincipalIcons.Reports, Screen.Reports.route, palette.mintWash, palette.mint, Color(0xFF0F3B26))
  )

  val upcomingEvents = events
    .filter { dashboardEventIsUpcoming(it.date) }
    .sortedBy { parseSchoolRecordDate(it.date) ?: LocalDate.MAX }
  val latestNotice = notices.firstOrNull()

  // Reference-matched clean shades in Light and balanced dark surfaces in Dark.
  val yellowCardBg = if (dark) Color(0xFFD6A922) else Color(0xFFFFDC4E)
  val yellowPeekBg = if (dark) Color(0xFFFFE58A) else Color(0xFFFCEBA0)
  val yellowInk = Color(0xFF17161A)
  val yellowMuted = Color(0xFF5A4500)

  val coralCardBg = if (dark) Color(0xFF47231B) else Color(0xFFFFA58D)
  val coralInk = if (dark) Color(0xFFFFEAE3) else Color(0xFF5C1907)
  val coralMeta = if (dark) Color(0xFFFFC5B5) else Color(0xFF6B2410)
  val coralRingTrack = if (dark) Color(0xFFFFC4B4).copy(alpha = 0.24f) else Color.White.copy(alpha = 0.56f)
  val coralRingFill = if (dark) Color(0xFFFF9A7E) else Color(0xFF7B210B)
  val coralCtaBg = if (dark) Color(0xFFF6EFE6) else Color.White
  val coralCtaInk = Color(0xFF17161A)

  val lavCardBg = if (dark) Color(0xFF2B2447) else Color(0xFFC9B7FF)
  val lavBlob = if (dark) Color(0xFF3A3060) else Color(0xFFD7CAFF)
  val lavInk = if (dark) Color(0xFFF2EDFF) else Color(0xFF231354)
  val lavMeta = if (dark) Color(0xFFC5B8EE) else Color(0xFF47377C)

  val mintBannerBg = if (dark) Color(0xFF193D2D) else Color(0xFFA4E8BE)
  val mintBannerInk = if (dark) Color(0xFFEAFAF0) else Color(0xFF0E3924)
  val mintBannerMeta = if (dark) Color(0xFFB3E8CB) else Color(0xFF1F5D3E)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.canvas)
  ) {
    // Subtle ambient glows matching the reference cream background (zero harsh shapes).
    Canvas(modifier = Modifier.fillMaxSize()) {
      if (!dark) {
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFE5B4).copy(alpha = 0.52f), Color.Transparent),
            center = Offset(size.width * 0.08f, size.height * 0.04f),
            radius = size.width * 0.62f
          ),
          radius = size.width * 0.62f,
          center = Offset(size.width * 0.08f, size.height * 0.04f)
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(Color(0xFFE0D4FF).copy(alpha = 0.42f), Color.Transparent),
            center = Offset(size.width * 0.94f, size.height * 0.62f),
            radius = size.width * 0.52f
          ),
          radius = size.width * 0.52f,
          center = Offset(size.width * 0.94f, size.height * 0.62f)
        )
      }
    }

    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .testTag("principal_dashboard_list"),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 116.dp)
    ) {
      item {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          // 1. Refined top header — rounded-square initials badge + concise "Morning, Dr. Sharma"
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                timeLabel,
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                color = palette.ink
              )
              Text(
                shortDate,
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.8.sp,
                color = palette.muted
              )
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Surface(
                onClick = { contextOpen = true },
                shape = RoundedCornerShape(11.dp),
                color = if (dark) palette.lavenderWash else Color(0xFF17161A),
                modifier = Modifier.size(34.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    initials,
                    fontFamily = PanelFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.5.sp,
                    color = if (dark) palette.onLavender else Color.White
                  )
                }
              }
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Text(
                  "${panelGreeting(nowZdt)}, $formalShortName",
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 16.5.sp,
                  lineHeight = 20.sp,
                  letterSpacing = (-0.2).sp,
                  color = palette.ink,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  fullDate,
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.Medium,
                  fontSize = 11.5.sp,
                  color = palette.muted
                )
              }
            }
          }

          // 2. Clean Yellow Action Hero Card with Principal popping above top edge
          //    and tucking cleanly behind the equal-height 01 / 02 cards.
          val popHeadroom = if (characterRes != null) 28.dp else 0.dp
          Box(modifier = Modifier.fillMaxWidth()) {
            // Layer 1: Flat butter-yellow card background starting below pop headroom.
            Surface(
              modifier = Modifier
                .matchParentSize()
                .padding(top = popHeadroom),
              shape = RoundedCornerShape(26.dp),
              color = yellowCardBg
            ) {}

            // Layer 2: Principal character illustration peeking ABOVE the card's top edge
            //          while laptop base tucks cleanly behind cards 01 & 02.
            if (characterRes != null) {
              Image(
                painter = painterResource(id = characterRes),
                contentDescription = null,
                modifier = Modifier
                  .align(Alignment.TopEnd)
                  .offset(x = (-4).dp, y = (-10).dp)
                  .width(156.dp)
                  .height(138.dp),
                contentScale = ContentScale.Fit
              )
            }

            // Layer 3: Foreground header text, equal-height 01/02 cards & progress track.
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = popHeadroom + 18.dp, bottom = 12.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              // Big count + "things need you today"
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                Text(
                  actionItems.size.toString(),
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 46.sp,
                  lineHeight = 44.sp,
                  letterSpacing = (-2).sp,
                  color = yellowInk
                )
                Column(
                  modifier = Modifier
                    .weight(1f)
                    .padding(end = if (characterRes != null) 128.dp else 0.dp),
                  verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                  Text(
                    when (actionItems.size) {
                      0 -> "All clear\ntoday"
                      1 -> "thing needs you\ntoday"
                      else -> "things need you\ntoday"
                    },
                    fontFamily = PanelFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.5.sp,
                    lineHeight = 18.sp,
                    color = yellowInk
                  )
                  Text(
                    when (actionItems.size) {
                      0 -> "NO PENDING ACTIONS"
                      1 -> "1 RECORD TO REVIEW"
                      2 -> "2 RECORDS, BOTH HERE"
                      else -> "${actionItems.size} RECORDS, ALL HERE"
                    },
                    fontFamily = PanelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp,
                    letterSpacing = 0.5.sp,
                    color = yellowMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }

              // Equal-height aligned interactive swipe deck: swiping left/right OR tapping a peek card
              // smoothly enlarges the selected card into the primary white slot while shrinking the other.
              if (actionItems.isEmpty()) {
                Surface(
                  onClick = { navigate(Screen.Leaves.route) },
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .testTag("principal_attention_0"),
                  shape = RoundedCornerShape(20.dp),
                  color = Color(0xFFFFFDF9)
                ) {
                  Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                  ) {
                    Surface(shape = CircleShape, color = PanelColors.Mint) {
                      Icon(Icons.Outlined.Check, null, Modifier.padding(7.dp).size(18.dp), tint = Color(0xFF0F3B26))
                    }
                    Column(Modifier.weight(1f)) {
                      Text("Everything is caught up", fontFamily = PanelFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp, color = yellowInk)
                      Text("No leave requests, overdue invoices, or result drafts waiting.", fontFamily = PanelFontFamily, fontSize = 11.5.sp, color = Color(0xFF6B6154))
                    }
                  }
                }
              } else if (actionItems.size == 1) {
                PrincipalExpandableActionCard(
                  item = actionItems[0],
                  expanded = true,
                  peekBg = yellowPeekBg,
                  yellowInk = yellowInk,
                  yellowMuted = yellowMuted,
                  onActivate = actionItems[0].onClick,
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .heightIn(min = 128.dp)
                )
              } else {
                val safeActive = activeActionIdx.coerceIn(0, actionItems.lastIndex)
                val pairStart = if (safeActive < actionItems.lastIndex) safeActive else (safeActive - 1).coerceAtLeast(0)
                val pairIndices = listOf(pairStart, pairStart + 1)
                val dragThresholdPx = with(LocalDensity.current) { 36.dp.toPx() }

                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(horizontal = 14.dp)
                    .pointerInput(actionItems.size) {
                      detectHorizontalDragGestures(
                        onDragStart = { dragAccum = 0f },
                        onHorizontalDrag = { change, dragAmount ->
                          change.consume()
                          dragAccum += dragAmount
                        },
                        onDragEnd = {
                          when {
                            dragAccum < -dragThresholdPx && activeActionIdx < actionItems.lastIndex -> {
                              activeActionIdx += 1
                            }
                            dragAccum > dragThresholdPx && activeActionIdx > 0 -> {
                              activeActionIdx -= 1
                            }
                          }
                          dragAccum = 0f
                        },
                        onDragCancel = { dragAccum = 0f }
                      )
                    },
                  horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                  pairIndices.forEach { idx ->
                    val isExpanded = idx == safeActive
                    val animatedWeight by animateFloatAsState(
                      targetValue = if (isExpanded) 2.25f else 1f,
                      animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
                      label = "principalCardWeight_$idx"
                    )
                    PrincipalExpandableActionCard(
                      item = actionItems[idx],
                      expanded = isExpanded,
                      peekBg = yellowPeekBg,
                      yellowInk = yellowInk,
                      yellowMuted = yellowMuted,
                      onActivate = {
                        if (isExpanded) actionItems[idx].onClick()
                        else activeActionIdx = idx
                      },
                      modifier = Modifier
                        .weight(animatedWeight)
                        .fillMaxHeight()
                    )
                  }
                }
              }

              // Connected animated pill progress track + interactive SWIPE › / ‹ BACK hint
              if (actionItems.size > 1) {
                val safeActive = activeActionIdx.coerceIn(0, actionItems.lastIndex)
                val trackWidth = 64.dp
                val thumbFraction = (1f / actionItems.size.coerceAtLeast(2)).coerceIn(0.28f, 0.5f)
                val targetThumbOffset = trackWidth * ((safeActive.toFloat() / actionItems.lastIndex.coerceAtLeast(1)) * (1f - thumbFraction))
                val animThumbOffset by animateDpAsState(
                  targetValue = targetThumbOffset,
                  animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
                  label = "principalTrackThumb"
                )
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                  ) {
                    Box(
                      modifier = Modifier
                        .width(trackWidth)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(yellowInk.copy(alpha = 0.16f))
                    ) {
                      Box(
                        modifier = Modifier
                          .fillMaxWidth(thumbFraction)
                          .fillMaxHeight()
                          .offset(x = animThumbOffset)
                          .clip(CircleShape)
                          .background(yellowInk)
                      )
                    }
                    Text(
                      "${safeActive + 1}/${actionItems.size}",
                      fontFamily = PanelFontFamily,
                      fontWeight = FontWeight.Bold,
                      fontSize = 9.5.sp,
                      color = yellowMuted
                    )
                  }
                  Text(
                    when {
                      safeActive == actionItems.lastIndex -> "‹ BACK"
                      safeActive == 0 -> "SWIPE ›"
                      else -> "‹ SWIPE ›"
                    },
                    modifier = Modifier
                      .clip(CircleShape)
                      .clickable {
                        activeActionIdx = if (safeActive < actionItems.lastIndex) safeActive + 1 else 0
                      }
                      .padding(horizontal = 6.dp, vertical = 2.dp),
                    fontFamily = PanelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                    letterSpacing = 0.7.sp,
                    color = yellowInk
                  )
                }
              }
            }
          }

          // 3. Clean Coral Fees / Money Card with roomy Donut Gauge
          Surface(
            onClick = { navigate(Screen.Fees.route) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = coralCardBg
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  "FEES STILL OWED",
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 9.5.sp,
                  letterSpacing = 0.8.sp,
                  color = coralMeta
                )
                Text(
                  principalMoney(pendingTotal),
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 26.sp,
                  lineHeight = 29.sp,
                  letterSpacing = (-0.6).sp,
                  color = coralInk
                )
                Text(
                  buildString {
                    append(if (openInvoices.size == 1) "1 invoice open" else "${openInvoices.size} invoices open")
                    if (overdueCount > 0) append(" · $overdueCount overdue")
                  },
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.Medium,
                  fontSize = 11.5.sp,
                  color = coralMeta
                )
                Spacer(Modifier.height(7.dp))
                Surface(
                  onClick = { navigate(Screen.Fees.route) },
                  shape = CircleShape,
                  color = coralCtaBg
                ) {
                  Text(
                    if (openInvoices.isNotEmpty()) "Review fees" else "View ledger",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                    fontFamily = PanelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    color = coralCtaInk
                  )
                }
              }

              // Crisp circular Donut Gauge with comfortable margin around "COLLECTED"
              Box(modifier = Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                  val strokeW = 9.dp.toPx()
                  val arcSize = Size(size.width - strokeW, size.height - strokeW)
                  val topLeft = Offset(strokeW / 2f, strokeW / 2f)
                  drawArc(
                    color = coralRingTrack,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW)
                  )
                  drawArc(
                    color = coralRingFill,
                    startAngle = -90f,
                    sweepAngle = 360f * (collectedPct / 100f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                  )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text(
                    "$collectedPct%",
                    fontFamily = PanelFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.5.sp,
                    lineHeight = 16.sp,
                    color = coralInk
                  )
                  Text(
                    "COLLECTED",
                    fontFamily = PanelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.sp,
                    letterSpacing = 0.2.sp,
                    color = coralMeta
                  )
                }
              }
            }
          }

          // 4. Lavender Register Card with subtle top-right corner arc + nested Mint notice banner
          Surface(
            onClick = { navigate(Screen.PrincipalAttendance.route) },
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            color = lavCardBg
          ) {
            Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))) {
              Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                  color = lavBlob.copy(alpha = 0.72f),
                  radius = size.width * 0.28f,
                  center = Offset(size.width * 0.96f, size.height * 0.14f)
                )
              }
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
              ) {
                Column(
                  modifier = Modifier.padding(horizontal = 2.dp),
                  verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                  Text(
                    if (latest == today) "TODAY'S REGISTER" else "LATEST REGISTER",
                    fontFamily = PanelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                    letterSpacing = 0.8.sp,
                    color = lavMeta
                  )
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                  ) {
                    Text(
                      if (totalEntries > 0) presentEntries.toString() else "—",
                      fontFamily = PanelFontFamily,
                      fontWeight = FontWeight.ExtraBold,
                      fontSize = 34.sp,
                      lineHeight = 34.sp,
                      color = lavInk
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                      val classScope = records.singleOrNull()?.let { "Class ${it.classGrade}-${it.division}" }
                        ?: if (records.isNotEmpty()) "${records.size} classes" else "No register yet"
                      Text(
                        if (totalEntries > 0) "of $totalEntries present, $classScope" else "No saved register available",
                        fontFamily = PanelFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = lavInk
                      )
                      Text(
                        when {
                          latest == null -> "Tap to open class attendance"
                          records.size == 1 && latest == today -> "No other class marked yet"
                          records.size == 1 -> "Marked on $latest"
                          else -> "Saved on $latest"
                        },
                        fontFamily = PanelFontFamily,
                        fontSize = 11.sp,
                        color = lavMeta
                      )
                    }
                  }
                }

                // Nested Mint notice banner
                Surface(
                  onClick = { navigate(Screen.Notices.route) },
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(14.dp),
                  color = mintBannerBg
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                  ) {
                    Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFF0E3924)) {
                      Box(Modifier.size(26.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Check, null, Modifier.size(15.dp), tint = Color(0xFF9FE6BA))
                      }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                      Text(
                        latestNotice?.title ?: "No notices published",
                        fontFamily = PanelFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = mintBannerInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                      Text(
                        latestNotice?.publishedDate ?: "Tap to open school notices",
                        fontFamily = PanelFontFamily,
                        fontSize = 10.5.sp,
                        color = mintBannerMeta,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }
                  }
                }
              }
            }
          }

          // 5. Upcoming section peeking above the floating navbar on 820dp
          Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                "Upcoming",
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.5.sp,
                color = palette.ink
              )
              Text(
                if (upcomingEvents.isNotEmpty()) "${upcomingEvents.size} dates" else "Calendar",
                modifier = Modifier.clickable { navigate(Screen.PrincipalCalendar.route) },
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 11.5.sp,
                color = palette.muted
              )
            }
            PanelInfoCard(palette = palette, onClick = { navigate(Screen.PrincipalCalendar.route) }) {
              Column(modifier = Modifier.padding(13.dp)) {
                if (upcomingEvents.isEmpty()) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                  ) {
                    Surface(shape = CircleShape, color = palette.mintWash) {
                      Icon(Icons.Outlined.CalendarMonth, null, Modifier.padding(8.dp).size(18.dp), tint = palette.onMint)
                    }
                    Column(Modifier.weight(1f)) {
                      Text("No upcoming events", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = palette.ink)
                      Text("Your school calendar is up to date", fontFamily = PanelFontFamily, fontSize = 11.5.sp, color = palette.muted)
                    }
                    Icon(Icons.Outlined.ChevronRight, null, tint = palette.mutedSoft)
                  }
                } else {
                  upcomingEvents.take(2).forEachIndexed { idx, ev ->
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .clickable { navigate(Screen.PrincipalCalendar.route) }
                        .padding(vertical = 8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                      Surface(shape = CircleShape, color = palette.yellowWash) {
                        Icon(Icons.Outlined.CalendarMonth, null, Modifier.padding(8.dp).size(18.dp), tint = palette.onYellow)
                      }
                      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(ev.title, fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${ev.date}  ·  ${ev.time}", fontFamily = PanelFontFamily, fontSize = 11.5.sp, color = palette.muted)
                      }
                      Icon(Icons.Outlined.ChevronRight, null, tint = palette.mutedSoft)
                    }
                    if (idx < upcomingEvents.take(2).lastIndex) HorizontalDivider(color = palette.hairline)
                  }
                }
              }
            }
          }

          // 6. School 2-column tinted shortcut tiles (preserves all 6 principal_module_* tags)
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PanelSectionHeader(
              title = "School",
              palette = palette,
              actionLabel = "VIEW ALL",
              onAction = { navigate(Screen.OperationsHub.route) }
            )
            val columns = if (fontScale > 1.35f) 1 else 2
            shortcuts.chunked(columns).forEach { row ->
              Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { item ->
                  PanelShortcutTile(
                    title = item.label,
                    icon = item.icon,
                    wash = item.wash,
                    badge = item.badge,
                    iconTint = item.tint,
                    palette = palette,
                    tag = "principal_module_${item.label.lowercase()}",
                    modifier = Modifier.weight(1f),
                    onClick = { navigate(item.route) }
                  )
                }
                if (columns == 2 && row.size == 1) Spacer(Modifier.weight(1f))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PrincipalExpandableActionCard(
  item: PrincipalActionCardItem,
  expanded: Boolean,
  peekBg: Color,
  yellowInk: Color,
  yellowMuted: Color,
  onActivate: () -> Unit,
  modifier: Modifier = Modifier
) {
  val bg by animateColorAsState(
    targetValue = if (expanded) Color.White else peekBg,
    animationSpec = tween(220),
    label = "principalCardBg"
  )
  val elevation by animateDpAsState(
    targetValue = if (expanded) 3.dp else 0.dp,
    animationSpec = tween(220),
    label = "principalCardElev"
  )

  Surface(
    onClick = onActivate,
    modifier = modifier.then(if (item.testTag.isNotBlank()) Modifier.testTag(item.testTag) else Modifier),
    shape = RoundedCornerShape(20.dp),
    color = bg,
    shadowElevation = elevation
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = if (expanded) 14.dp else 12.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      if (expanded) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Text(
              item.indexLabel,
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 18.sp,
              color = yellowInk
            )
            Text(
              item.overline,
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 9.sp,
              letterSpacing = 0.6.sp,
              color = Color(0xFF8A7E6E),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
          Text(
            item.title,
            fontFamily = PanelFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.5.sp,
            lineHeight = 17.sp,
            color = yellowInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            item.meta,
            fontFamily = PanelFontFamily,
            fontSize = 10.5.sp,
            color = Color(0xFF7B7062),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        Spacer(Modifier.height(6.dp))
        Surface(
          onClick = item.onClick,
          shape = CircleShape,
          color = Color(0xFF17161A)
        ) {
          Text(
            item.buttonLabel,
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 7.dp),
            fontFamily = PanelFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.5.sp,
            color = Color.White
          )
        }
      } else {
        Text(
          item.indexLabel,
          fontFamily = PanelFontFamily,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 18.sp,
          color = yellowInk
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            item.overline,
            fontFamily = PanelFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            lineHeight = 11.sp,
            letterSpacing = 0.5.sp,
            color = yellowMuted,
            maxLines = 2
          )
          Text(
            item.peekValue,
            fontFamily = PanelFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.5.sp,
            color = yellowInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
    }
  }
}

@Composable
internal fun PrincipalDarkHome(repository: ErpDataRepository, navigate: (String) -> Unit) {
  PrincipalPanelHome(repository = repository, navigate = navigate, dark = true)
}
