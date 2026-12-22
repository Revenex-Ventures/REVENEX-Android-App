package com.example.ui.screens.students.portal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.ErpDataRepository
import com.example.ui.components.*
import com.example.ui.navigation.Screen
import com.example.ui.theme.*
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * Schedule-caliber Assignments page (Light & Dark):
 *  - Full-bleed curved parabolic signature Yellow header band with live completion bar
 *  - Interactive filter counter pills (All / Due / Done) right inside the band
 *  - Subject-tinted cards with rotated diamond icon badges & semantic urgency chips
 */
@Composable fun StudentAssignments(repository: ErpDataRepository, navigate: (String) -> Unit) {
  val dark = LocalStudentDark.current
  val palette = panelPalette(dark)
  val student = ownStudent(repository)
  val assignments by repository.assignments.collectAsState()
  var tab by rememberSaveable { mutableIntStateOf(0) }
  val today = studentToday()
  val back = LocalWorkspaceBack.current

  val own = assignments.filter {
    student != null &&
      it.schoolId == student.schoolId &&
      it.sessionId == student.sessionId &&
      it.classGrade == student.classGrade &&
      it.division == student.division
  }
  val dueCount = own.count { !it.isCompletedByStudent }
  val doneCount = own.count { it.isCompletedByStudent }
  val completionFrac = if (own.isEmpty()) 0f else (doneCount.toFloat() / own.size).coerceIn(0f, 1f)
  val visible = own.filter {
    when (tab) {
      1 -> !it.isCompletedByStudent
      2 -> it.isCompletedByStudent
      else -> true
    }
  }.sortedBy { studentDate(it.dueDate) }

  val bandBg = if (dark) Color(0xFF332910) else Color(0xFFFFDC4E)
  val bandBlob = if (dark) Color(0xFF473A18) else Color(0xFFFFE885)
  val bandInk = if (dark) Color(0xFFFFF1C2) else Color(0xFF2B1F00)
  val bandMuted = if (dark) Color(0xFFD9C074) else Color(0xFF664D00)

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .testTag("student_assignments"),
    contentPadding = PaddingValues(bottom = 116.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    // 1. Curved parabolic Yellow header band with live completion & counter filter pills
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
            drawCircle(color = bandBlob.copy(alpha = 0.72f), radius = w * 0.34f, center = Offset(w * 0.90f, h * 0.16f))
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
              Text("ASSIGNMENTS", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.5.sp, letterSpacing = 0.9.sp, color = bandMuted)
              Text("Your coursework.", fontFamily = PanelFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp, color = bandInk)
            }
            if (student != null) {
              Surface(
                shape = CircleShape,
                color = if (dark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.68f)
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

          // Interactive filter counters (All / Due / Done)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            listOf(
              Triple("All", own.size, 0),
              Triple("Due", dueCount, 1),
              Triple("Done", doneCount, 2)
            ).forEach { (label, count, idx) ->
              val active = tab == idx
              Surface(
                onClick = { tab = idx },
                modifier = Modifier
                  .weight(1f)
                  .semantics {
                    selected = active
                    role = Role.Tab
                  },
                shape = RoundedCornerShape(16.dp),
                color = if (active) (if (dark) PanelColors.Yellow else Color(0xFF17161A)) else (if (dark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.56f))
              ) {
                Column(
                  modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                  Text(
                    count.toString(),
                    fontFamily = PanelFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp,
                    color = if (active) (if (dark) Color(0xFF17161A) else Color.White) else bandInk
                  )
                  Text(
                    label.uppercase(),
                    fontFamily = PanelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 0.7.sp,
                    color = if (active) (if (dark) Color(0xFF3E2E00) else Color(0xFFD5CFC5)) else bandMuted
                  )
                }
              }
            }
          }

          // Progress bar strip
          Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                "$doneCount of ${own.size} submitted",
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = bandInk
              )
              Text(
                "${(completionFrac * 100).toInt()}%",
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp,
                color = bandInk
              )
            }
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(if (dark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.55f))
            ) {
              Box(
                modifier = Modifier
                  .fillMaxWidth(completionFrac.coerceAtLeast(if (own.isEmpty()) 0f else 0.04f))
                  .fillMaxHeight()
                  .clip(CircleShape)
                  .background(if (dark) PanelColors.Yellow else Color(0xFF17161A))
              )
            }
          }
        }
      }
    }

    if (visible.isEmpty()) {
      item {
        Box(Modifier.padding(horizontal = 16.dp)) {
          EmptyStateView("No assignments", "Work available to your class will appear here.")
        }
      }
    }

    // 2. Subject-tinted cards with rotated diamond badges & urgency chips
    items(visible, key = { it.id }) { work ->
      val tint = panelSubjectTint(work.subject, dark)
      val due = studentDate(work.dueDate)
      val daysUntil = due?.let { ChronoUnit.DAYS.between(today, it) }
      val isSubmitted = work.isCompletedByStudent
      val statusBg = when {
        isSubmitted -> palette.mintWash
        daysUntil != null && daysUntil <= 1L -> if (dark) Color(0xFF5A251D) else Color(0xFFFFD8D1)
        daysUntil != null && daysUntil in 2L..4L -> if (dark) Color(0xFF4D2E12) else Color(0xFFFFE5C2)
        else -> palette.yellowWash
      }
      val statusInk = when {
        isSubmitted -> palette.onMint
        daysUntil != null && daysUntil <= 1L -> if (dark) Color(0xFFFFC2B8) else Color(0xFF8C2A1A)
        daysUntil != null && daysUntil in 2L..4L -> if (dark) Color(0xFFFFD29E) else Color(0xFF7D3D00)
        else -> palette.onYellow
      }
      val statusLabel = when {
        isSubmitted -> "Submitted"
        daysUntil == null -> "Due"
        daysUntil < -1L -> "${-daysUntil}d late"
        daysUntil == -1L -> "1d late"
        daysUntil == 0L -> "Today"
        daysUntil == 1L -> "Tomorrow"
        else -> "In ${daysUntil}d"
      }

      Surface(
        onClick = { navigate(Screen.StudentAssignment.createRoute(work.id)) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.hairline)
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.Top,
          horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          // Rotated rounded-diamond subject icon badge
          Box(modifier = Modifier.padding(top = 2.dp).size(44.dp), contentAlignment = Alignment.Center) {
            Box(
              modifier = Modifier
                .size(36.dp)
                .rotate(45f)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.wash)
            )
            Icon(
              if (isSubmitted) Icons.Outlined.Check else studentSubjectIcon(work.subject),
              contentDescription = null,
              modifier = Modifier.size(19.dp),
              tint = if (dark) tint.edge else Color(0xFF1E1A2A)
            )
          }

          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Text(
                work.subject.uppercase(Locale.US),
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp,
                letterSpacing = 0.7.sp,
                color = palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
              )
              Surface(shape = CircleShape, color = statusBg) {
                Text(
                  statusLabel,
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp,
                  color = statusInk
                )
              }
            }
            Text(
              work.title,
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 15.sp,
              lineHeight = 19.sp,
              color = palette.ink
            )
            if (work.instructions.isNotBlank()) {
              Text(
                work.instructions,
                fontFamily = PanelFontFamily,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = palette.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
              Icon(Icons.Outlined.Event, null, Modifier.size(13.dp), tint = palette.mutedSoft)
              Text(
                "Due ${work.dueDate}  ·  Class ${work.classGrade}-${work.division}",
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Medium,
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

/** Uses the existing confirmed completion API. It deliberately does not pretend to upload files. */
@Composable fun StudentAssignment(repository: ErpDataRepository, id: String) {
  val dark = LocalStudentDark.current
  val student = ownStudent(repository)
  val assignments by repository.assignments.collectAsState()
  val work = assignments.firstOrNull {
    it.id == id && student != null &&
      it.schoolId == student.schoolId &&
      it.sessionId == student.sessionId &&
      it.classGrade == student.classGrade &&
      it.division == student.division
  }
  if (work == null) {
    EmptyStateView("Assignment unavailable", "This assignment is not available to your signed-in class.")
    return
  }
  var busy by remember(id) { mutableStateOf(false) }
  var error by remember(id) { mutableStateOf("") }
  var saved by remember(id) { mutableStateOf(false) }
  val scope = rememberCoroutineScope()
  val context = androidx.compose.ui.platform.LocalContext.current
  val view = androidx.compose.ui.platform.LocalView.current
  val preference = LocalStudentExperience.current
  LazyColumn(
    Modifier
      .fillMaxSize()
      .background(panelPalette(dark).canvas)
      .testTag("student_assignment_detail"),
    contentPadding = PaddingValues(bottom = 116.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      val palette = panelPalette(dark)
      PanelParabolicBand(
        overline = "${work.subject} · Class ${work.classGrade}-${work.division}",
        title = work.title,
        tone = if (work.isCompletedByStudent) PanelUrgencyTone.MINT_CLEAR else PanelUrgencyTone.YELLOW_PENDING,
        palette = palette
      ) { ink, muted ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          Surface(shape = CircleShape, color = ink) {
            Text(
              if (work.isCompletedByStudent) "Submitted" else "Due ${work.dueDate}",
              modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.5.dp),
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 11.sp,
              color = if (dark) Color(0xFF17161A) else Color.White
            )
          }
          Text(
            if (work.isCompletedByStudent) "Status confirmed" else "Due date ${work.dueDate}",
            fontFamily = PanelFontFamily,
            fontSize = 12.sp,
            color = muted
          )
        }
      }
    }
    item {
      val palette = panelPalette(dark)
      PanelInfoCard(palette, Modifier.padding(horizontal = 16.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text("INSTRUCTIONS", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.5.sp, letterSpacing = 0.8.sp, color = palette.muted)
          Text(
            work.instructions.ifBlank { "No additional instructions." },
            fontFamily = PanelFontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = palette.ink
          )
          if (work.attachmentUrl.isNotBlank()) SchoolDocumentButton(work.attachmentUrl, work.attachmentName.ifBlank { "Open attachment" })
          else Text(
            if (work.attachmentName.isBlank()) "No attachment provided." else "${work.attachmentName} · Download link unavailable",
            fontFamily = PanelFontFamily,
            style = MaterialTheme.typography.bodySmall,
            color = palette.muted
          )
          HorizontalDivider(color = palette.hairline)
          Text("YOUR SUBMISSION", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.5.sp, letterSpacing = 0.8.sp, color = palette.muted)
          val mode by repository.dataMode.collectAsState()
          if (mode == com.example.data.datasource.DataMode.SUPABASE_DEMO) StudentCloudSubmission(repository, id) else {
            Text(
              "This school connection supports completion status. File and note submission is not available yet; no file will be uploaded.",
              fontFamily = PanelFontFamily,
              style = MaterialTheme.typography.bodySmall,
              color = palette.muted
            )
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            androidx.compose.animation.AnimatedVisibility(saved) {
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.CheckCircle, null, tint = palette.onMint)
                Text("Completion status confirmed.", fontFamily = PanelFontFamily, fontWeight = FontWeight.SemiBold, color = palette.onMint)
              }
            }
            Button(
              enabled = !busy,
              modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = if (dark) PanelColors.Yellow else Color(0xFF17161A),
                contentColor = if (dark) Color(0xFF17161A) else Color.White
              ),
              onClick = {
                if (!busy) {
                  busy = true; error = ""; saved = false
                  scope.launch {
                    try {
                      repository.submitAssignmentConfirmed(id)
                      saved = true
                      studentConfirmedFeedback(context, view, preference)
                    } catch (cancelled: CancellationException) {
                      throw cancelled
                    } catch (_: Exception) {
                      error = "Status could not be saved. Refresh to confirm the current status before retrying."
                    } finally {
                      busy = false
                    }
                  }
                }
              }
            ) {
              Text(
                if (busy) "Saving…" else if (work.isCompletedByStudent) "Mark as not submitted" else "Mark submitted",
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
      }
    }
  }
}
