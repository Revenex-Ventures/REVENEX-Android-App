package com.example.ui.screens.teachers

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.datasource.DataMode
import com.example.data.model.Teacher
import com.example.data.repository.ErpDataRepository
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Redesigned Faculty Profile using the shared editorial [PanelProfileScaffold]
 * while preserving photo upload, editable fields, and teaching record details.
 */
@Composable
fun TeacherProfileScreen(repository: ErpDataRepository) {
  val cloudDemo = repository.dataMode.collectAsState().value == DataMode.SUPABASE_DEMO
  val context = LocalContext.current
  val teachers by repository.teachers.collectAsState()
  val students by repository.students.collectAsState()
  val assignments by repository.assignments.collectAsState()
  val notices by repository.notices.collectAsState()
  val currentUser by repository.currentUser.collectAsState()
  val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
  val palette = teacherPanelPalette(dark)

  val teacher = remember(teachers, currentUser) {
    teachers.firstOrNull { it.email.equals(currentUser.email, ignoreCase = true) }
      ?: teachers.firstOrNull { it.name.equals(currentUser.name, ignoreCase = true) }
  }

  if (teacher == null) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      Text("No faculty record linked to this account.", style = MaterialTheme.typography.bodyMedium, color = palette.ink)
    }
    return
  }

  val saveScope = rememberCoroutineScope()
  val imagePicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.GetContent()
  ) { uri ->
    if (uri == null) return@rememberLauncherForActivityResult
    saveScope.launch {
      val savedPath = withContext(Dispatchers.IO) {
        try {
          val dir = File(context.filesDir, "avatars").apply { mkdirs() }
          val out = File(dir, "teacher_${teacher.id}.jpg")
          context.contentResolver.openInputStream(uri)?.use { input ->
            val bmp = BitmapFactory.decodeStream(input)
            out.outputStream().use { fos ->
              bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, fos)
            }
          }
          out.absolutePath
        } catch (_: Exception) {
          null
        }
      }
      if (savedPath != null) {
        repository.updateTeacher(teacher.copy(avatarUrl = savedPath))
        Toast.makeText(context, "Profile picture updated", Toast.LENGTH_SHORT).show()
      }
    }
  }

  val ownAssignments = assignments.filter {
    "${it.classGrade}-${it.division}" in teacher.assignedClasses && it.subject in teacher.subjects
  }
  val publishedCount = ownAssignments.count { it.publicationState != "DRAFT" }
  val publishedPct = if (ownAssignments.isNotEmpty()) ((publishedCount * 100) / ownAssignments.size).coerceIn(0, 100) else 0
  val attPct = teacher.attendancePercent.toInt().coerceIn(0, 100)

  val focusItems = teacher.assignedClasses.map { cohort ->
    val cnt = students.count { it.fullClass == cohort }
    val tint = panelSubjectTint(teacher.subjects.firstOrNull().orEmpty(), dark)
    ProfileFocusItem(
      title = "Class $cohort",
      pill = if (cnt == 1) "1 student" else "$cnt students",
      status = teacher.subjects.firstOrNull() ?: "assigned",
      icon = Icons.Outlined.Groups,
      wash = tint.wash,
      tint = if (dark) tint.edge else Color(0xFF1E1A2A),
      onClick = {}
    )
  }

  val noteItems = notices.take(5).map { n ->
    ProfileNoteItem(
      date = n.publishedDate,
      title = n.title,
      snippet = n.content,
      icon = Icons.Outlined.Campaign,
      badgeBg = palette.lavenderWash,
      badgeTint = palette.onLavender,
      onClick = {}
    )
  }

  val pickPhoto: () -> Unit = {
    if (cloudDemo) {
      Toast.makeText(context, "Faculty updates are managed by the school office in this demo.", Toast.LENGTH_LONG).show()
    } else {
      imagePicker.launch("image/*")
    }
  }

  PanelProfileScaffold(
    name = teacher.name,
    badgePrimary = "Teacher",
    badgePrimaryIcon = Icons.Outlined.Badge,
    badgeSecondary = teacher.department.ifBlank { teacher.subjects.firstOrNull().orEmpty() },
    bannerStart = if (dark) Color(0xFF2B1424) else Color(0xFF4A2340),
    bannerEnd = if (dark) Color(0xFF4A253F) else Color(0xFF7D3D6B),
    orbColor = Color(0xFFF7BBD4),
    accentColor = if (dark) Color(0xFFC468A3) else Color(0xFF7A3566),
    onAccent = Color.White,
    palette = palette,
    avatarPath = teacher.avatarUrl,
    focusTitle = "My Classes",
    focusItems = focusItems,
    progressTitle = "My Progress",
    progressTag = "${teacher.weeklyPeriods}p / wk",
    rings = listOf(
      ProfileProgressRing("Attendance", attPct, "$attPct%", if (dark) Color(0xFF8FE6B2) else Color(0xFF3CC464)),
      ProfileProgressRing("Published", publishedPct, if (ownAssignments.isEmpty()) "—" else "$publishedPct%", if (dark) Color(0xFFB39DFF) else Color(0xFF8348E0), isEmpty = ownAssignments.isEmpty()),
      ProfileProgressRing("Classes", 100, teacher.assignedClasses.size.toString(), if (dark) Color(0xFFFFCA8A) else Color(0xFF5FA3EA), isEmpty = teacher.assignedClasses.isEmpty())
    ),
    notesTitle = "Notices",
    notes = noteItems,
    onEdit = pickPhoto
  ) {
    if (cloudDemo) {
      PanelInfoCard(palette) {
        Text(
          "Faculty updates are managed by the school office in this demo.",
          modifier = Modifier.padding(16.dp),
          fontFamily = PanelFontFamily,
          style = MaterialTheme.typography.bodyMedium,
          color = palette.muted
        )
      }
    } else {
      EditableFacultyCard(teacher = teacher, onSave = { updated -> repository.updateTeacher(updated) })
    }
    FacultyRecordCard(teacher = teacher)
  }
}

@Composable
private fun EditableFacultyCard(teacher: Teacher, onSave: (Teacher) -> Unit) {
  var editing by remember(teacher.id) { mutableStateOf(false) }
  var saved by remember(teacher.id) { mutableStateOf(true) }
  var name by remember(teacher.id) { mutableStateOf(teacher.name) }
  var dob by remember(teacher.id) { mutableStateOf(teacher.dob) }
  var phone by remember(teacher.id) { mutableStateOf(teacher.phone) }
  var email by remember(teacher.id) { mutableStateOf(teacher.email) }
  var department by remember(teacher.id) { mutableStateOf(teacher.department) }
  var designation by remember(teacher.id) { mutableStateOf(teacher.designation) }
  var qualification by remember(teacher.id) { mutableStateOf(teacher.qualification) }
  fun reset() {
    name = teacher.name; dob = teacher.dob; phone = teacher.phone; email = teacher.email
    department = teacher.department; designation = teacher.designation; qualification = teacher.qualification
    saved = true
  }
  Column(verticalArrangement = Arrangement.spacedBy(Spacing.lg16)) {
    SchoolSection("Personal details", if (editing) "Editing" else "Edit", { if (!editing) { reset(); editing = true } }) {
      if (editing) {
        OutlinedTextField(name, { name = it; saved = false }, Modifier.fillMaxWidth(), label = { Text("Full name") }, singleLine = true)
        OutlinedTextField(dob, { dob = it; saved = false }, Modifier.fillMaxWidth(), label = { Text("Date of birth") }, singleLine = true)
      } else SchoolGroup {
        Column(Modifier.padding(Spacing.md12)) {
          SchoolDetailRow("Full name", teacher.name)
          SchoolDetailRow("Date of birth", teacher.dob)
        }
      }
    }
    SchoolSection("Contact") {
      if (editing) {
        OutlinedTextField(phone, { phone = it; saved = false }, Modifier.fillMaxWidth(), label = { Text("Phone") }, singleLine = true, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone))
        OutlinedTextField(email, { email = it; saved = false }, Modifier.fillMaxWidth(), label = { Text("Email") }, singleLine = true, keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Email))
      } else SchoolGroup {
        Column(Modifier.padding(Spacing.md12)) {
          SchoolDetailRow("Phone", teacher.phone)
          SchoolDetailRow("Email", teacher.email)
        }
      }
    }
    SchoolSection("Professional") {
      if (editing) {
        OutlinedTextField(department, { department = it; saved = false }, Modifier.fillMaxWidth(), label = { Text("Department") }, singleLine = true)
        OutlinedTextField(designation, { designation = it; saved = false }, Modifier.fillMaxWidth(), label = { Text("Designation") }, singleLine = true)
        OutlinedTextField(qualification, { qualification = it; saved = false }, Modifier.fillMaxWidth(), label = { Text("Qualification") }, minLines = 2)
      } else SchoolGroup {
        Column(Modifier.padding(Spacing.md12)) {
          SchoolDetailRow("Department", teacher.department)
          SchoolDetailRow("Designation", teacher.designation)
          SchoolDetailRow("Qualification", teacher.qualification)
        }
      }
    }
    if (editing) {
      Text(if (saved) "No unsaved changes" else "Unsaved changes", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm8)) {
        OutlinedButton(onClick = { reset(); editing = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
        Button(
          onClick = {
            onSave(teacher.copy(name = name.trim(), dob = dob.trim(), phone = phone.trim(), email = email.trim(), department = department.trim(), designation = designation.trim(), qualification = qualification.trim()))
            saved = true; editing = false
          },
          enabled = !saved,
          modifier = Modifier.weight(1f)
        ) { Text("Save changes") }
      }
    }
  }
}

@Composable
private fun FacultyRecordCard(teacher: Teacher) {
  SchoolSection("Teaching record") {
    SchoolGroup {
      Column(Modifier.padding(Spacing.md12)) {
        SchoolDetailRow("Employee ID", teacher.employeeId)
        SchoolDetailRow("Experience / joined", "${teacher.experienceYears} years · ${teacher.joiningDate}")
        SchoolDetailRow("Weekly periods", teacher.weeklyPeriods.toString())
        SchoolDetailRow("Recorded attendance", "${teacher.attendancePercent}%")
        SchoolDetailRow("Assigned classes", teacher.assignedClasses.joinToString(", "))
        SchoolDetailRow("Subjects", teacher.subjects.joinToString(", "))
        SchoolDetailRow("Status", teacher.status)
      }
    }
  }
}
