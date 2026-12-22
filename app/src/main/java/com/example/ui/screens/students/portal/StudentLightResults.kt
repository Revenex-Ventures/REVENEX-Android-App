package com.example.ui.screens.students.portal

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ReportCard
import com.example.data.model.Student
import com.example.ui.components.*
import com.example.ui.theme.*

/**
 * Shared Schedule-caliber Results experience for BOTH Light and Dark mode:
 *  - Full-bleed curved parabolic Lavender header band with live score ring & real stats
 *  - Term selector pills inside the band
 *  - Subject-tinted cards with rotated diamond badges & proportional progress bars
 *  - Nested detailed academic report view + original PDF export action
 */
@Composable internal fun StudentPanelResults(
  student: Student?,
  published: List<ReportCard>,
  initialId: String?,
  dark: Boolean
) {
  val palette = panelPalette(dark)
  var selected by rememberSaveable(student?.id) { mutableStateOf(initialId.orEmpty()) }
  var detail by rememberSaveable(student?.id) { mutableStateOf(false) }
  var feedback by remember { mutableStateOf("") }
  val report = published.firstOrNull { it.id == selected } ?: published.firstOrNull()
  val context = LocalContext.current
  val back = LocalWorkspaceBack.current

  BackHandler(detail) { detail = false }

  val bandBg = if (dark) Color(0xFF282047) else Color(0xFFC9B7FF)
  val bandBlob = if (dark) Color(0xFF382E61) else Color(0xFFD8CBFF)
  val bandInk = if (dark) Color(0xFFF3EEFF) else Color(0xFF221352)
  val bandMuted = if (dark) Color(0xFFC3B6EB) else Color(0xFF4B3A82)
  val ringTrack = if (dark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.48f)
  val ringFill = when {
    report == null -> bandInk
    report.percentage >= 80.0 -> if (dark) PanelColors.Mint else Color(0xFF0E6E46)
    report.percentage >= 60.0 -> if (dark) PanelColors.Yellow else Color(0xFFB57C00)
    else -> if (dark) PanelColors.Coral else Color(0xFFB54128)
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .testTag("student_results"),
    contentPadding = PaddingValues(bottom = 116.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // 1. Curved parabolic Lavender Header Band with live score ring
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
            drawCircle(
              color = bandBlob.copy(alpha = 0.7f),
              radius = w * 0.34f,
              center = Offset(w * 0.90f, h * 0.18f)
            )
            drawCircle(
              color = bandBlob.copy(alpha = 0.35f),
              radius = w * 0.22f,
              center = Offset(w * 0.08f, h * 0.65f)
            )
          }
        }

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 36.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          // Header row
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            val activeBack = if (detail) ({ detail = false }) else back
            if (activeBack != null) {
              Surface(
                onClick = activeBack,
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
              Text(
                if (detail) "ACADEMIC REPORT" else "RESULTS",
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp,
                letterSpacing = 0.9.sp,
                color = bandMuted
              )
              Text(
                if (detail) (report?.term ?: "Academic report") else "Your progress.",
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 21.sp,
                lineHeight = 24.sp,
                color = bandInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            if (student != null) {
              Surface(
                shape = CircleShape,
                color = if (dark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.72f)
              ) {
                Text(
                  student.fullClass,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 11.sp,
                  color = bandInk
                )
              }
            }
          }

          // Term selector pills
          if (!detail && published.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(published, key = { it.id }) { item ->
                val active = report?.id == item.id
                Surface(
                  onClick = { selected = item.id },
                  shape = CircleShape,
                  color = if (active) (if (dark) PanelColors.Yellow else Color(0xFF17161A)) else (if (dark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.52f))
                ) {
                  Text(
                    "${item.term} · ${item.academicYear}",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    fontFamily = PanelFontFamily,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 12.sp,
                    color = if (active) (if (dark) Color(0xFF17161A) else Color.White) else bandInk
                  )
                }
              }
            }
          }

          // Live score ring + real stats
          if (report != null) {
            val highest = report.scores.maxOfOrNull { if (it.maxMarks > 0) (it.obtainedMarks * 100 / it.maxMarks) else 0 } ?: 0
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
              Box(modifier = Modifier.size(106.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                  val strokeW = 10.dp.toPx()
                  val arcSize = Size(size.width - strokeW, size.height - strokeW)
                  val topLeft = Offset(strokeW / 2f, strokeW / 2f)
                  drawArc(ringTrack, 0f, 360f, false, topLeft, arcSize, style = Stroke(strokeW, cap = StrokeCap.Round))
                  drawArc(ringFill, -90f, (360f * (report.percentage / 100.0).toFloat()).coerceIn(6f, 360f), false, topLeft, arcSize, style = Stroke(strokeW, cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  Text(
                    "${"%.0f".format(report.percentage)}%",
                    fontFamily = PanelFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 23.sp,
                    lineHeight = 25.sp,
                    color = bandInk
                  )
                  Text(
                    "OVERALL",
                    fontFamily = PanelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    letterSpacing = 0.7.sp,
                    color = bandMuted
                  )
                }
              }
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  ResultMiniPill("TOTAL", "${report.totalObtained}/${report.totalMax}", bandInk, bandMuted, dark, Modifier.weight(1f))
                  ResultMiniPill("HIGHEST", "$highest%", bandInk, bandMuted, dark, Modifier.weight(1f))
                }
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Surface(shape = CircleShape, color = if (dark) PanelColors.Mint.copy(alpha = 0.22f) else Color(0xFF9FE6BA)) {
                    Row(
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                      Icon(Icons.Outlined.CheckCircle, null, Modifier.size(13.dp), tint = if (dark) PanelColors.Mint else Color(0xFF0E3924))
                      Text(
                        "Published · ${report.scores.size} subjects",
                        fontFamily = PanelFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        color = if (dark) PanelColors.Mint else Color(0xFF0E3924)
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

    if (report == null) {
      item {
        Box(Modifier.padding(horizontal = 16.dp)) {
          EmptyStateView("No published results", "Draft marks remain private until your school publishes them.")
        }
      }
    } else {
      // 2. Subject-by-subject breakdown with Schedule's rotated diamond icon badges
      item {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          PanelSectionHeader(
            title = if (detail) "Marks breakdown" else "Subject breakdown",
            palette = palette,
            actionLabel = if (detail) "OVERVIEW" else "${report.scores.size} SUBJECTS",
            onAction = { if (detail) detail = false }
          )

          report.scores.forEach { score ->
            val tint = panelSubjectTint(score.subjectName, dark)
            val pct = if (score.maxMarks > 0) ((score.obtainedMarks.toFloat() / score.maxMarks) * 100f).toInt().coerceIn(0, 100) else 0
            val barFill = if (dark) tint.edge else Color(0xFF17161A)
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(18.dp),
              color = palette.card,
              border = BorderStroke(1.dp, palette.hairline)
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
              ) {
                // Rotated rounded-diamond subject badge (echoing Schedule's signature craft!)
                Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                  Box(
                    modifier = Modifier
                      .size(36.dp)
                      .rotate(45f)
                      .clip(RoundedCornerShape(10.dp))
                      .background(tint.wash)
                  )
                  Icon(
                    studentSubjectIcon(score.subjectName),
                    contentDescription = null,
                    modifier = Modifier.size(19.dp),
                    tint = if (dark) tint.edge else Color(0xFF1E1A2A)
                  )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Text(
                      score.subjectName,
                      fontFamily = PanelFontFamily,
                      fontWeight = FontWeight.ExtraBold,
                      fontSize = 14.5.sp,
                      color = palette.ink,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                      modifier = Modifier.weight(1f)
                    )
                    Text(
                      "${score.obtainedMarks} / ${score.maxMarks}",
                      fontFamily = PanelFontFamily,
                      fontWeight = FontWeight.ExtraBold,
                      fontSize = 13.5.sp,
                      color = palette.ink
                    )
                  }
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                  ) {
                    Box(
                      modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(if (dark) Color.White.copy(alpha = 0.08f) else tint.wash)
                    ) {
                      Box(
                        modifier = Modifier
                          .fillMaxWidth((pct / 100f).coerceIn(0.03f, 1f))
                          .fillMaxHeight()
                          .clip(CircleShape)
                          .background(barFill)
                      )
                    }
                    Text(
                      "$pct%",
                      fontFamily = PanelFontFamily,
                      fontWeight = FontWeight.Bold,
                      fontSize = 11.sp,
                      color = palette.muted
                    )
                  }
                }
              }
            }
          }
        }
      }

      // 3. Principal remark card (when available)
      if (report.principalRemark.isNotBlank()) {
        item {
          Box(Modifier.padding(horizontal = 16.dp)) {
            PanelInfoCard(palette = palette) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
              ) {
                Surface(shape = RoundedCornerShape(10.dp), color = palette.yellowWash) {
                  Icon(Icons.Outlined.FormatQuote, null, Modifier.padding(8.dp).size(18.dp), tint = palette.onYellow)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text("REMARK", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.5.sp, letterSpacing = 0.8.sp, color = palette.muted)
                  Text(report.principalRemark, fontFamily = PanelFontFamily, fontSize = 13.sp, color = palette.ink, lineHeight = 18.sp)
                }
              }
            }
          }
        }
      }

      // 4. Primary PDF / report CTA
      item {
        Column(
          modifier = Modifier.padding(horizontal = 16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          StudentAction(if (detail) "Open report PDF" else "View report") {
            if (!detail) detail = true else {
              val uri = student?.let { com.example.ui.screens.academics.exportPublishedStudentReport(context, it, report) }
              if (uri == null) feedback = "Report could not be saved. Please try again."
              else runCatching {
                context.startActivity(
                  android.content.Intent(android.content.Intent.ACTION_VIEW)
                    .setDataAndType(uri, "application/pdf")
                    .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                )
              }.onFailure { feedback = "Report saved. Install a PDF viewer to open it." }
            }
          }
          if (feedback.isNotBlank()) {
            Text(feedback, fontFamily = PanelFontFamily, color = palette.onCoral, style = MaterialTheme.typography.bodySmall)
          }
        }
      }
    }
  }
}

@Composable
private fun ResultMiniPill(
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
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
      verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
      Text(label, fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold, fontSize = 8.5.sp, letterSpacing = 0.7.sp, color = muted)
      Text(value, fontFamily = PanelFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = ink, maxLines = 1)
    }
  }
}

/** Kept wrapper name for existing callers. */
@Composable internal fun StudentLightResults(student: Student?, published: List<ReportCard>, initialId: String?) {
  StudentPanelResults(student = student, published = published, initialId = initialId, dark = false)
}
