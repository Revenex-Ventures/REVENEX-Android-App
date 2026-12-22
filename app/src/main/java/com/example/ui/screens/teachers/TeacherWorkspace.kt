package com.example.ui.screens.teachers

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.data.repository.ErpDataRepository
import com.example.ui.components.*
import com.example.ui.navigation.*
import com.example.ui.screens.academics.StudyMaterialScreen
import com.example.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Presentation filter only. Supabase RLS remains the authority for loaded records/writes. */
@Composable fun teacherAllocation(repository: ErpDataRepository): Teacher? {
  val actor by repository.currentUser.collectAsState()
  val teachers by repository.teachers.collectAsState()
  return teachers.firstOrNull {
    it.id == actor.id || (it.email.equals(actor.email, true) && actor.email.isNotBlank()) || it.name.equals(actor.name, true)
  }
}

@Composable fun TeacherCard(
  modifier: Modifier = Modifier,
  color: Color = Color.Unspecified,
  content: @Composable ColumnScope.() -> Unit
) {
  val palette = teacherPanelPalette(MaterialTheme.colorScheme.background.luminance() < 0.5f)
  val resolved = if (color == Color.Unspecified) palette.card else color
  Surface(
    modifier.fillMaxWidth(),
    color = resolved,
    contentColor = palette.ink,
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(1.dp, palette.hairline)
  ) { Column(content = content) }
}

@Composable fun TeacherIcon(
  icon: ImageVector,
  tone: Int = 0,
  size: androidx.compose.ui.unit.Dp = TeacherLayout.iconWell
) {
  val palette = teacherPanelPalette(MaterialTheme.colorScheme.background.luminance() < 0.5f)
  val colors = when (tone) {
    1 -> palette.mintWash to palette.onMint
    2 -> palette.lavenderWash to palette.onLavender
    3 -> palette.yellowWash to palette.onYellow
    else -> palette.coralWash to palette.onCoral
  }
  Surface(shape = RoundedCornerShape(12.dp), color = colors.first) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
      Icon(icon, null, Modifier.size(if (size < TeacherLayout.iconWell) 18.dp else 21.dp), tint = colors.second)
    }
  }
}

@Composable fun TeacherTitle(title: String, action: String? = null, onClick: () -> Unit = {}) {
  val palette = teacherPanelPalette(MaterialTheme.colorScheme.background.luminance() < 0.5f)
  Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Text(
      title,
      Modifier.weight(1f),
      fontFamily = PanelFontFamily,
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.ExtraBold,
      color = palette.ink
    )
    if (action != null) TextButton(onClick = onClick) {
      Text(action, fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold, color = palette.muted)
    }
  }
}

@Composable fun TeacherRow(
  title: String,
  subtitle: String,
  icon: ImageVector,
  tone: Int = 0,
  onClick: () -> Unit
) {
  val palette = teacherPanelPalette(MaterialTheme.colorScheme.background.luminance() < 0.5f)
  Row(
    Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .heightIn(min = 64.dp)
      .padding(14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    TeacherIcon(icon, tone)
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(title, fontFamily = PanelFontFamily, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = palette.ink)
      if (subtitle.isNotBlank()) Text(subtitle, fontFamily = PanelFontFamily, style = MaterialTheme.typography.bodySmall, color = palette.muted)
    }
    Icon(Icons.Outlined.ChevronRight, null, tint = palette.mutedSoft)
  }
}

@Composable fun TeacherSelect(
  label: String,
  value: String,
  options: List<String>,
  onSelect: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val palette = teacherPanelPalette(MaterialTheme.colorScheme.background.luminance() < 0.5f)
  var open by remember { mutableStateOf(false) }
  Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
    if (label.isNotBlank()) {
      Text(
        label.uppercase(),
        fontFamily = PanelFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 9.5.sp,
        letterSpacing = 0.7.sp,
        color = palette.muted
      )
    }
    Box {
      OutlinedButton(
        onClick = { open = true },
        modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, palette.hairline),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = palette.card, contentColor = palette.ink)
      ) {
        Text(
          value,
          Modifier.weight(1f),
          fontFamily = PanelFontFamily,
          fontWeight = FontWeight.SemiBold,
          style = MaterialTheme.typography.bodyMedium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Icon(Icons.Outlined.ExpandMore, null, tint = palette.muted)
      }
      DropdownMenu(open, { open = false }) {
        options.forEach { option ->
          DropdownMenuItem(
            text = { Text(option, fontFamily = PanelFontFamily) },
            onClick = { onSelect(option); open = false }
          )
        }
      }
    }
  }
}

@Composable fun TeacherTabs(labels: List<String>, index: Int, select: (Int) -> Unit) {
  val palette = teacherPanelPalette(MaterialTheme.colorScheme.background.luminance() < 0.5f)
  Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    labels.forEachIndexed { i, label ->
      val active = index == i
      Surface(
        onClick = { select(i) },
        modifier = Modifier.weight(1f).heightIn(min = 42.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (active) palette.activeCardBg else palette.card,
        border = if (active) null else BorderStroke(1.dp, palette.hairline)
      ) {
        Box(Modifier.padding(horizontal = 8.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
          Text(
            label,
            fontFamily = PanelFontFamily,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) palette.activeCardText else palette.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
    }
  }
}

@Composable fun TeacherNavigation(route: String?, navigate: (String) -> Unit, currentScreenRoute: String? = route) {
  val items = NavConfig.getBottomNavItems(UserRole.TEACHER)
  val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
  val palette = teacherPanelPalette(dark)
  val prefix = if (dark) "teacher_dark_nav_" else "teacher_light_nav_"
  val primary = remember(items) { items.map { PanelNavEntry(it.route, it.label, it.unselectedIcon, true, it.route) } }
  val contextual = remember {
    listOf(
      PanelNavEntry(Screen.ReportCard.route, "Marks", Icons.Outlined.BarChart, false),
      PanelNavEntry(Screen.Attendance.route, "Attend", Icons.Outlined.EventAvailable, false),
      PanelNavEntry(Screen.Leaves.route, "Leave", Icons.Outlined.Eco, false),
      PanelNavEntry(Screen.Notices.route, "Notices", Icons.Outlined.Campaign, false)
    )
  }
  PanelLiquidNavBar(
    primaryEntries = primary,
    contextualEntries = contextual,
    selectedPrimaryRoute = route,
    currentScreenRoute = currentScreenRoute,
    palette = palette,
    primaryTagPrefix = prefix,
    contextualTagPrefix = "teacher_ctx_nav_",
    barTestTag = "teacher_floating_navbar",
    navigate = navigate
  )
}

@Composable private fun TeacherBandChip(
  label: String,
  active: Boolean,
  ink: Color,
  dark: Boolean,
  onClick: () -> Unit
) {
  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = if (active) {
      if (dark) PanelColors.Yellow else Color.White
    } else {
      Color.White.copy(alpha = if (dark) 0.12f else 0.18f)
    }
  ) {
    Text(
      label,
      modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
      fontFamily = PanelFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 11.5.sp,
      color = if (active) {
        if (dark) Color(0xFF17161A) else Color(0xFF4A2340)
      } else ink
    )
  }
}

@Composable fun TeacherClasses(repository: ErpDataRepository, navigate: (String) -> Unit) {
  val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
  val palette = teacherPanelPalette(dark)
  val teacher = teacherAllocation(repository)
  val students by repository.students.collectAsState()
  val timetable by repository.timetable.collectAsState()
  var subject by rememberSaveable { mutableStateOf("") }
  val columns = if (LocalConfiguration.current.screenWidthDp >= 700) 2 else 1
  val subjects = teacher?.subjects.orEmpty()
  val classes = teacher?.assignedClasses.orEmpty().filter { cohort ->
    subject.isBlank() || timetable.any {
      it.subject == subject && "${it.classGrade}-${it.division}" == cohort && it.teacherName.equals(teacher?.name, true)
    }
  }
  val plumBg = if (dark) Color(0xFF2B1726) else Color(0xFF4A2340)
  val plumBlob = if (dark) Color(0xFF402338) else Color(0xFF633256)
  val plumInk = Color(0xFFFDF6FA)
  val plumMuted = Color(0xFFE3C6DA)

  LazyColumn(
    Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .testTag("teacher_classes"),
    contentPadding = PaddingValues(bottom = 116.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      PanelParabolicBand(
        overline = "Teaching",
        title = "My classes.",
        tone = PanelUrgencyTone.LAVENDER_INFO,
        palette = palette,
        overrideBg = plumBg,
        overrideBlob = plumBlob,
        overrideInk = plumInk,
        overrideMuted = plumMuted,
        trailing = {
          Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.16f)) {
            Text(
              if (classes.size == 1) "1 class" else "${classes.size} classes",
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 11.sp,
              color = plumInk
            )
          }
        }
      ) { ink, muted ->
        if (subjects.isNotEmpty()) {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            TeacherBandChip("All subjects", subject.isBlank(), ink, dark) { subject = "" }
            subjects.forEach { subj ->
              TeacherBandChip(subj, subject == subj, ink, dark) { subject = subj }
            }
          }
        } else {
          Text(
            "Your verified school class allocation.",
            fontFamily = PanelFontFamily,
            fontSize = 12.5.sp,
            color = muted
          )
        }
      }
    }

    if (classes.isEmpty()) {
      item {
        Box(Modifier.padding(horizontal = 16.dp)) {
          EmptyStateView("No assigned classes", "Your verified school allocation will appear here.")
        }
      }
    }

    items(classes.chunked(columns), key = { it.joinToString() }) { row ->
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        row.forEach { cohort ->
          val cnt = students.count { it.fullClass == cohort }
          val classSubjects = timetable.filter {
            "${it.classGrade}-${it.division}" == cohort && it.teacherName.equals(teacher?.name, true)
          }.map { it.subject }.distinct()
          val badgeLabel = classSubjects.firstOrNull() ?: subjects.firstOrNull() ?: cohort
          val tint = panelSubjectTint(badgeLabel, dark)
          Surface(
            onClick = { navigate(Screen.TeacherClass.createRoute(cohort)) },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(20.dp),
            color = palette.card,
            border = BorderStroke(1.dp, palette.hairline)
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
              PanelDiamondBadge(
                icon = Icons.Outlined.Groups,
                wash = tint.wash,
                tint = if (dark) tint.edge else Color(0xFF1E1A2A)
              )
              Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                  "CLASS $cohort",
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 9.5.sp,
                  letterSpacing = 0.7.sp,
                  color = palette.muted
                )
                Text(
                  "Class $cohort",
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 16.sp,
                  color = palette.ink
                )
                Text(
                  buildString {
                    append(if (cnt == 1) "1 student" else "$cnt students")
                    if (classSubjects.isNotEmpty()) append(" · ${classSubjects.joinToString(", ")}")
                  },
                  fontFamily = PanelFontFamily,
                  fontSize = 12.sp,
                  color = palette.muted,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
              Surface(shape = CircleShape, color = palette.lavenderWash) {
                Icon(Icons.Outlined.ChevronRight, null, Modifier.padding(5.dp).size(16.dp), tint = palette.onLavender)
              }
            }
          }
        }
        if (row.size < columns) Spacer(Modifier.weight(1f))
      }
    }
  }
}

@Composable fun TeacherClassDetail(repository: ErpDataRepository, cohort: String, navigate: (String) -> Unit) {
  val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
  val palette = teacherPanelPalette(dark)
  val teacher = teacherAllocation(repository)
  val students by repository.students.collectAsState()
  var query by rememberSaveable(cohort) { mutableStateOf("") }
  var tab by rememberSaveable(cohort) { mutableIntStateOf(0) }
  if (cohort !in teacher?.assignedClasses.orEmpty()) {
    EmptyStateView("Class unavailable", "This class is not in your loaded teaching allocation.")
    return
  }
  val pupils = students.filter { it.fullClass == cohort }.sortedBy { it.rollNumber }
  val filtered = pupils.filter { it.name.contains(query, true) || it.rollNumber.toString() == query }
  val plumBg = if (dark) Color(0xFF2B1726) else Color(0xFF4A2340)
  val plumBlob = if (dark) Color(0xFF402338) else Color(0xFF633256)
  val plumInk = Color(0xFFFDF6FA)
  val plumMuted = Color(0xFFE3C6DA)

  LazyColumn(
    Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .testTag("teacher_class_detail"),
    contentPadding = PaddingValues(bottom = 116.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      PanelParabolicBand(
        overline = "Class cohort",
        title = "Class $cohort",
        tone = PanelUrgencyTone.LAVENDER_INFO,
        palette = palette,
        overrideBg = plumBg,
        overrideBlob = plumBlob,
        overrideInk = plumInk,
        overrideMuted = plumMuted
      ) { ink, muted ->
        if (teacher?.subjects.orEmpty().isNotEmpty()) {
          Text(
            teacher?.subjects.orEmpty().joinToString(" · "),
            fontFamily = PanelFontFamily,
            fontSize = 12.5.sp,
            color = muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          PanelBandCounterPill("Students", pupils.size.toString(), tab == 0, ink, muted, dark, Modifier.weight(1f)) { tab = 0 }
          PanelBandCounterPill("Work", "2", tab == 1, ink, muted, dark, Modifier.weight(1f)) { tab = 1 }
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        PanelShortcutTile(
          title = "Attendance",
          icon = Icons.Outlined.EventAvailable,
          wash = palette.mintWash,
          badge = palette.mint,
          iconTint = Color(0xFF0F3B26),
          palette = palette,
          onClick = { navigate(Screen.Attendance.createRoute(cohort.substringBeforeLast('-'), cohort.substringAfterLast('-'))) },
          modifier = Modifier.weight(1f)
        )
        PanelShortcutTile(
          title = "Assignments",
          icon = Icons.Outlined.Assignment,
          wash = palette.yellowWash,
          badge = palette.yellow,
          iconTint = Color(0xFF3A2A00),
          palette = palette,
          onClick = { navigate(Screen.Homework.route) },
          modifier = Modifier.weight(1f)
        )
      }
    }

    if (tab == 0) {
      item {
        OutlinedTextField(
          query,
          { query = it },
          Modifier.fillMaxWidth().padding(horizontal = 16.dp),
          placeholder = { Text("Search students", fontFamily = PanelFontFamily) },
          singleLine = true,
          shape = CircleShape,
          leadingIcon = { Icon(Icons.Outlined.Search, null, tint = palette.muted) },
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = palette.card,
            unfocusedContainerColor = palette.card,
            focusedBorderColor = palette.lavender,
            unfocusedBorderColor = palette.hairline
          )
        )
      }
      if (filtered.isEmpty()) {
        item {
          Box(Modifier.padding(horizontal = 16.dp)) {
            Text("No accessible students.", fontFamily = PanelFontFamily, color = palette.muted)
          }
        }
      }
      items(filtered, key = { it.id }) { pupil ->
        Surface(
          onClick = { navigate(Screen.StudentDetail.createRoute(pupil.id)) },
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
          shape = RoundedCornerShape(18.dp),
          color = palette.card,
          border = BorderStroke(1.dp, palette.hairline)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Surface(shape = RoundedCornerShape(9.dp), color = palette.lavenderWash) {
              Text(
                pupil.rollNumber.toString().padStart(2, '0'),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp,
                color = palette.onLavender
              )
            }
            Avatar(pupil.name, size = 34.dp, background = palette.yellowWash, textColor = palette.onYellow)
            Text(
              pupil.name,
              Modifier.weight(1f),
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 14.5.sp,
              color = palette.ink,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Icon(Icons.Outlined.ChevronRight, null, Modifier.size(18.dp), tint = palette.mutedSoft)
          }
        }
      }
    } else {
      item {
        Column(
          Modifier.padding(horizontal = 16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          PanelSettingRowCard(
            "Marks",
            Icons.Outlined.BarChart,
            palette.lavenderWash,
            palette.onLavender,
            palette,
            value = "Drafts and saved academic records"
          ) { navigate(Screen.ReportCard.route) }
          PanelSettingRowCard(
            "Resources",
            Icons.Outlined.Folder,
            palette.coralWash,
            palette.onCoral,
            palette,
            value = "Class documents and notes"
          ) { navigate(Screen.StudyMaterial.route) }
        }
      }
    }
  }
}

@Composable fun TeacherAssignments(repository: ErpDataRepository, create: () -> Unit) {
  val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
  val palette = teacherPanelPalette(dark)
  val actor by repository.currentUser.collectAsState()
  val all by repository.assignments.collectAsState()
  val materials by repository.studyMaterials.collectAsState()
  val teacher = teacherAllocation(repository)
  var cohort by rememberSaveable(actor.id) { mutableStateOf("All my classes") }
  var subject by rememberSaveable(actor.id) { mutableStateOf("All subjects") }
  var tab by rememberSaveable(actor.id) { mutableIntStateOf(0) }
  var selected by rememberSaveable(actor.id) { mutableStateOf<String?>(null) }

  val own = all.filter {
    "${it.classGrade}-${it.division}" in teacher?.assignedClasses.orEmpty() && it.subject in teacher?.subjects.orEmpty()
  }
  val ownMaterialsCount = materials.count {
    it.teacherName.equals(actor.name, true) || it.subject in teacher?.subjects.orEmpty()
  }
  val filtered = own.filter {
    (cohort == "All my classes" || "${it.classGrade}-${it.division}" == cohort) &&
      (subject == "All subjects" || it.subject == subject)
  }
  val publishedList = filtered.filter { it.publicationState != "DRAFT" }
  val draftList = filtered.filter { it.publicationState == "DRAFT" }
  val work = if (tab == 1) draftList else publishedList
  val focused = own.firstOrNull { it.id == selected }
  if (focused != null) {
    TeacherAssignmentDetail(repository, focused) { selected = null }
    return
  }

  Column(
    Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .testTag("teacher_assignments")
  ) {
    PanelParabolicBand(
      overline = "Coursework",
      title = "Assignments.",
      tone = PanelUrgencyTone.YELLOW_PENDING,
      palette = palette,
      trailing = {
        Surface(
          onClick = create,
          shape = CircleShape,
          color = if (dark) PanelColors.Yellow else Color(0xFF17161A)
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Icon(Icons.Outlined.Add, null, Modifier.size(16.dp), tint = if (dark) Color(0xFF17161A) else Color.White)
            Text(
              "Add",
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
              color = if (dark) Color(0xFF17161A) else Color.White
            )
          }
        }
      }
    ) { ink, muted ->
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PanelBandCounterPill("Published", publishedList.size.toString(), tab == 0, ink, muted, dark, Modifier.weight(1f)) { tab = 0 }
        PanelBandCounterPill("Drafts", draftList.size.toString(), tab == 1, ink, muted, dark, Modifier.weight(1f)) { tab = 1 }
        PanelBandCounterPill("Resources", ownMaterialsCount.toString(), tab == 2, ink, muted, dark, Modifier.weight(1f)) { tab = 2 }
      }
    }

    if (tab == 2) {
      Box(Modifier.weight(1f)) { StudyMaterialScreen(repository) }
    } else {
      LazyColumn(
        Modifier.weight(1f),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        item {
          ResponsiveFormFields(
            first = { field -> TeacherSelect("Class", cohort, listOf("All my classes") + teacher?.assignedClasses.orEmpty(), { cohort = it }, field) },
            second = { field -> TeacherSelect("Subject", subject, listOf("All subjects") + teacher?.subjects.orEmpty(), { subject = it }, field) }
          )
        }
        if (work.isEmpty()) {
          item {
            EmptyStateView(
              "No assignments",
              if (tab == 1) "Private drafts for your selected class and subject appear here." else "Published work for your selected class and subject appears here."
            )
          }
        }
        items(work, key = { it.id }) { assignment ->
          val tint = panelSubjectTint(assignment.subject, dark)
          Surface(
            onClick = { selected = assignment.id },
            modifier = Modifier.fillMaxWidth().testTag("assignment_details_${assignment.id}"),
            shape = RoundedCornerShape(20.dp),
            color = palette.card,
            border = BorderStroke(1.dp, palette.hairline)
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
              PanelDiamondBadge(
                icon = Icons.Outlined.Description,
                wash = tint.wash,
                tint = if (dark) tint.edge else Color(0xFF1E1A2A)
              )
              Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                  "${assignment.subject.uppercase()} · CLASS ${assignment.classGrade}-${assignment.division}",
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 9.5.sp,
                  letterSpacing = 0.7.sp,
                  color = palette.muted,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  assignment.title,
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 15.sp,
                  color = palette.ink,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Icon(Icons.Outlined.Event, null, Modifier.size(13.dp), tint = palette.mutedSoft)
                  Text(
                    "Due ${assignment.dueDate}",
                    fontFamily = PanelFontFamily,
                    fontSize = 11.5.sp,
                    color = palette.muted
                  )
                }
              }
              Surface(
                shape = CircleShape,
                color = if (assignment.publicationState == "DRAFT") palette.yellowWash else palette.mintWash
              ) {
                Text(
                  if (assignment.publicationState == "DRAFT") "Draft" else "Live",
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.sp,
                  color = if (assignment.publicationState == "DRAFT") palette.onYellow else palette.onMint
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable private fun TeacherAssignmentDetail(
  repository: ErpDataRepository,
  assignment: HomeworkAssignment,
  back: () -> Unit
) {
  BackHandler(onBack = back)
  val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
  val palette = teacherPanelPalette(dark)
  var tab by remember { mutableIntStateOf(0) }
  var editing by remember { mutableStateOf(false) }
  var busy by remember { mutableStateOf(false) }
  var feedback by remember { mutableStateOf("") }
  val actor by repository.currentUser.collectAsState()
  val scope = rememberCoroutineScope()

  if (editing) {
    CreateAssignmentDialog(
      actor.name,
      repository,
      { editing = false },
      {},
      onSubmitAssignment = { repository.createAssignmentConfirmed(it) },
      initialAssignment = assignment
    )
  }

  Column(
    Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .testTag("teacher_assignment_detail")
  ) {
    PanelParabolicBand(
      overline = "Class ${assignment.classGrade}-${assignment.division} · ${assignment.subject}",
      title = assignment.title,
      tone = if (assignment.publicationState == "DRAFT") PanelUrgencyTone.YELLOW_PENDING else PanelUrgencyTone.MINT_CLEAR,
      palette = palette,
      onBack = back
    ) { ink, muted ->
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PanelBandCounterPill("Details", "${assignment.maxPoints} pt", tab == 0, ink, muted, dark, Modifier.weight(1f)) { tab = 0 }
        PanelBandCounterPill("Submissions", if (assignment.publicationState == "DRAFT") "Draft" else "Inbox", tab == 1, ink, muted, dark, Modifier.weight(1f)) { tab = 1 }
      }
    }

    Row(
      Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      OutlinedButton(
        enabled = !busy,
        onClick = { editing = true },
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, palette.hairline),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = palette.card, contentColor = palette.ink)
      ) { Text("Edit", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold) }
      if (assignment.publicationState == "DRAFT") {
        Button(
          enabled = !busy,
          shape = RoundedCornerShape(14.dp),
          onClick = {
            busy = true
            scope.launch {
              try {
                repository.createAssignmentConfirmed(assignment.copy(publicationState = "PUBLISHED"))
                feedback = "Publication confirmed."
              } catch (e: CancellationException) {
                throw e
              } catch (_: Exception) {
                feedback = "Publication not confirmed. Refresh before retrying; the draft is retained."
              } finally {
                busy = false
              }
            }
          }
        ) { Text(if (busy) "Publishing…" else "Publish draft", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold) }
      }
    }

    if (feedback.isNotBlank()) {
      Text(
        feedback,
        Modifier.padding(horizontal = 16.dp),
        fontFamily = PanelFontFamily,
        style = MaterialTheme.typography.bodySmall,
        color = palette.muted
      )
    }

    if (tab == 1) {
      Box(Modifier.weight(1f)) { TeacherSubmissionInbox(repository, assignment) }
    } else {
      LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        item {
          PanelInfoCard(palette) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = palette.yellowWash) {
                  Text(
                    "Due ${assignment.dueDate}",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    fontFamily = PanelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = palette.onYellow
                  )
                }
                Text(
                  "${assignment.maxPoints} points · Assigned ${assignment.assignedDate}",
                  fontFamily = PanelFontFamily,
                  fontSize = 12.sp,
                  color = palette.muted
                )
              }
              HorizontalDivider(color = palette.hairline)
              Text(
                assignment.instructions.ifBlank { "No additional instructions." },
                fontFamily = PanelFontFamily,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = palette.ink
              )
              if (assignment.attachmentUrl.isNotBlank()) {
                SchoolDocumentButton(assignment.attachmentUrl, assignment.attachmentName.ifBlank { "Open attachment" })
              }
            }
          }
        }
      }
    }
  }
}

@Composable fun TeacherTimetable(repository: ErpDataRepository, navigate: (String) -> Unit) {
  val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
  val palette = teacherPanelPalette(dark)
  val actor by repository.currentUser.collectAsState()
  val timetable by repository.timetable.collectAsState()
  val teacher = teacherAllocation(repository)
  var day by rememberSaveable(actor.id) { mutableStateOf(java.time.LocalDate.now().dayOfWeek.name) }
  var cohort by rememberSaveable(actor.id) { mutableStateOf("All my classes") }
  val slots = timetable.filter {
    it.teacherName.equals(actor.name, true) &&
      "${it.classGrade}-${it.division}" in teacher?.assignedClasses.orEmpty() &&
      it.dayOfWeek.equals(day, true) &&
      (cohort == "All my classes" || "${it.classGrade}-${it.division}" == cohort)
  }.sortedBy { it.periodNumber }

  LazyColumn(
    Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .testTag("teacher_timetable"),
    contentPadding = PaddingValues(bottom = 116.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      PanelParabolicBand(
        overline = "Schedule",
        title = "Timetable.",
        tone = PanelUrgencyTone.LAVENDER_INFO,
        palette = palette,
        trailing = {
          Surface(shape = CircleShape, color = if (dark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.65f)) {
            Text(
              if (slots.size == 1) "1 period" else "${slots.size} periods",
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 11.sp,
              color = if (dark) Color(0xFFF3EEFF) else Color(0xFF221352)
            )
          }
        }
      ) { ink, _ ->
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(java.time.DayOfWeek.values()) { value ->
            val active = day == value.name
            Surface(
              onClick = { day = value.name },
              shape = CircleShape,
              color = if (active) {
                if (dark) PanelColors.Yellow else Color(0xFF17161A)
              } else {
                if (dark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.60f)
              }
            ) {
              Text(
                value.name.take(3).lowercase().replaceFirstChar { it.uppercase() },
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = if (active) (if (dark) Color(0xFF17161A) else Color.White) else ink
              )
            }
          }
        }
      }
    }

    item {
      Box(Modifier.padding(horizontal = 16.dp)) {
        TeacherSelect("Class filter", cohort, listOf("All my classes") + teacher?.assignedClasses.orEmpty(), { cohort = it })
      }
    }

    if (slots.isEmpty()) {
      item {
        Box(Modifier.padding(horizontal = 16.dp)) {
          EmptyStateView("No lessons scheduled", "No accessible periods for this day and class.")
        }
      }
    }

    items(slots, key = { it.id }) { slot ->
      val tint = panelSubjectTint(slot.subject, dark)
      Surface(
        onClick = { navigate(Screen.TeacherClass.createRoute("${slot.classGrade}-${slot.division}")) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.hairline)
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(Modifier.width(74.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              slot.startTime,
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 12.sp,
              color = palette.ink,
              maxLines = 1
            )
            Text(
              slot.endTime,
              fontFamily = PanelFontFamily,
              fontSize = 11.sp,
              color = palette.muted,
              maxLines = 1
            )
          }
          PanelDiamondBadge(
            icon = Icons.Outlined.Groups,
            wash = tint.wash,
            tint = if (dark) tint.edge else Color(0xFF1E1A2A),
            size = 42.dp
          )
          Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              slot.subject.uppercase(),
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 9.5.sp,
              letterSpacing = 0.7.sp,
              color = palette.muted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              "Class ${slot.classGrade}-${slot.division}",
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 15.sp,
              color = palette.ink
            )
            Text(
              if (slot.roomNumber.startsWith("Room", ignoreCase = true) || slot.roomNumber.contains("Lab", ignoreCase = true)) slot.roomNumber else "Room ${slot.roomNumber}",
              fontFamily = PanelFontFamily,
              fontSize = 12.sp,
              color = palette.muted,
              maxLines = 1
            )
          }
          Icon(Icons.Outlined.ChevronRight, null, Modifier.size(18.dp), tint = palette.mutedSoft)
        }
      }
    }
  }
}

@Composable fun TeacherLeave(repository: ErpDataRepository, apply: () -> Unit) {
  val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
  val palette = teacherPanelPalette(dark)
  val actor by repository.currentUser.collectAsState()
  val all by repository.leaveRequests.collectAsState()
  val own = all.filter { it.applicantId == actor.id }
  var filter by rememberSaveable { mutableIntStateOf(0) }
  var detail by remember { mutableStateOf<LeaveRequest?>(null) }

  val pendingCount = own.count { it.status == LeaveStatus.PENDING }
  val approvedCount = own.count { it.status == LeaveStatus.APPROVED }
  val visible = own.filter {
    when (filter) {
      1 -> it.status == LeaveStatus.PENDING
      2 -> it.status == LeaveStatus.APPROVED
      else -> true
    }
  }

  detail?.let { request ->
    AlertDialog(
      onDismissRequest = { detail = null },
      title = { Text(request.leaveType, fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("${request.startDate} – ${request.endDate}", fontFamily = PanelFontFamily, fontWeight = FontWeight.SemiBold)
          Text(request.status.label, fontFamily = PanelFontFamily, color = palette.muted)
          Text(request.reason, fontFamily = PanelFontFamily)
          if (request.approverRemark.isNotBlank()) Text(request.approverRemark, fontFamily = PanelFontFamily)
        }
      },
      confirmButton = { TextButton(onClick = { detail = null }) { Text("Close", fontFamily = PanelFontFamily) } }
    )
  }

  Column(
    Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .testTag("teacher_leave")
  ) {
    PanelParabolicBand(
      overline = "My leave",
      title = "Leave requests.",
      tone = PanelUrgencyTone.MINT_CLEAR,
      palette = palette
    ) { ink, muted ->
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PanelBandCounterPill("All", own.size.toString(), filter == 0, ink, muted, dark, Modifier.weight(1f)) { filter = 0 }
        PanelBandCounterPill("Pending", pendingCount.toString(), filter == 1, ink, muted, dark, Modifier.weight(1f)) { filter = 1 }
        PanelBandCounterPill("Approved", approvedCount.toString(), filter == 2, ink, muted, dark, Modifier.weight(1f)) { filter = 2 }
      }
    }

    LazyColumn(
      Modifier.weight(1f),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      if (visible.isEmpty()) {
        item { EmptyStateView("No leave requests", "Your own requests and confirmed decisions appear here.") }
      }
      items(visible, key = { it.id }) { request ->
        val approved = request.status == LeaveStatus.APPROVED
        val declined = request.status == LeaveStatus.REJECTED
        val wash = when {
          approved -> palette.mintWash
          declined -> palette.coralWash
          else -> palette.yellowWash
        }
        val iconTint = when {
          approved -> palette.onMint
          declined -> palette.onCoral
          else -> palette.onYellow
        }
        Surface(
          onClick = { detail = request },
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          color = palette.card,
          border = BorderStroke(1.dp, palette.hairline)
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
          ) {
            PanelDiamondBadge(
              icon = if (approved) Icons.Outlined.CheckCircle else if (declined) Icons.Outlined.Cancel else Icons.Outlined.Schedule,
              wash = wash,
              tint = iconTint
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text(
                request.leaveType.uppercase(),
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp,
                letterSpacing = 0.7.sp,
                color = palette.muted
              )
              Text(
                "${request.startDate} – ${request.endDate}",
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                color = palette.ink
              )
              if (request.reason.isNotBlank()) {
                Text(
                  request.reason,
                  fontFamily = PanelFontFamily,
                  fontSize = 12.sp,
                  color = palette.muted,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
            Surface(shape = CircleShape, color = wash) {
              Text(
                request.status.label,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = iconTint
              )
            }
          }
        }
      }
    }

    Button(
      onClick = apply,
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 114.dp)
        .heightIn(min = 50.dp)
        .testTag("fab_apply_leave"),
      shape = RoundedCornerShape(16.dp),
      colors = ButtonDefaults.buttonColors(
        containerColor = if (dark) PanelColors.Yellow else Color(0xFF17161A),
        contentColor = if (dark) Color(0xFF17161A) else Color.White
      )
    ) {
      Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
      Spacer(Modifier.width(6.dp))
      Text("New request", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold)
    }
  }
}
