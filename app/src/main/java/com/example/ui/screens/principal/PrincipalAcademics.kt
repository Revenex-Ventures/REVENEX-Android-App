package com.example.ui.screens.principal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.ErpDataRepository
import com.example.ui.components.*
import com.example.ui.navigation.Screen
import com.example.ui.theme.*

@Composable fun PrincipalAcademics(repository:ErpDataRepository,navigate:(String)->Unit) {
 val principalDark=LocalPrincipalDark.current
 val cards by repository.reportCards.collectAsState()
 val students by repository.students.collectAsState()
 val mode by repository.dataMode.collectAsState()
 val sessions=students.map{it.sessionId}.distinct()
 val session=Regex("(20\\d{2})[_-](20\\d{2})").find(sessions.singleOrNull().orEmpty())
  ?.let{"${it.groupValues[1]}–${it.groupValues[2].takeLast(2)}"} ?: "Current session"
 val ready=cards.count{!it.published&&it.scores.any{score->mode!=com.example.data.datasource.DataMode.SUPABASE_DEMO||score.reviewState=="SUBMITTED"}}
 val palette=principalPanelPalette(principalDark)
 LazyColumn(Modifier.fillMaxSize().background(palette.canvas).testTag("principal_academics"),contentPadding=PaddingValues(bottom=116.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
  item {
   PanelParabolicBand(
    overline="PRINCIPAL · ACADEMICS",
    title="Curriculum & exams.",
    tone=PanelUrgencyTone.YELLOW_PENDING,
    palette=palette,
    trailing={Surface(shape=CircleShape,color=if(principalDark)Color.White.copy(alpha=0.10f) else Color.White.copy(alpha=0.65f)){Text(session,Modifier.padding(horizontal=10.dp,vertical=5.dp),fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold,fontSize=11.sp,color=if(principalDark)Color(0xFFFFF1C2) else Color(0xFF2B1F00))}}
   ) { ink, muted ->
    Text(if(ready>0)"$ready result draft(s) ready for review" else "All result drafts are reviewed",fontFamily=PanelFontFamily,fontWeight=FontWeight.Medium,fontSize=12.5.sp,color=muted)
   }
  }
  item {Box(Modifier.padding(horizontal=16.dp)){PrincipalModules(listOf(
   PrincipalModule("Timetable",Icons.Outlined.CalendarMonth,Screen.Timetable.route,3),
   PrincipalModule("Subjects",PrincipalIcons.Academics,Screen.PrincipalSubjects.route,0),
   PrincipalModule("Assignments",Icons.Outlined.Assignment,Screen.Homework.route,3),
   PrincipalModule("Exams",Icons.Outlined.Description,Screen.Exams.route,0),
   PrincipalModule("Results",PrincipalIcons.Reports,Screen.ReportCard.route,2),
   PrincipalModule("Calendar",Icons.Outlined.CalendarToday,Screen.PrincipalCalendar.route,0)
  ),navigate,compact=true)}}
  item {Column(Modifier.padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
   PanelSectionHeader("For review",palette)
   PanelUrgencyCard(
    overline=if(ready>0)"RESULT PUBLICATION" else "ACADEMICS STATUS",
    title=if(ready>0)"$ready result draft(s) ready" else "All result drafts reviewed",
    subtitle=if(ready>0)"Tap to review submitted scores before publishing" else "No submitted drafts awaiting approval right now",
    tone=if(ready>0)PanelUrgencyTone.CORAL_URGENT else PanelUrgencyTone.MINT_CLEAR,
    palette=palette,
    buttonLabel=if(ready>0)"Review" else "Results",
    onClick={navigate(Screen.ReportCard.route)}
   )
  }}
 }
}

@Composable fun PrincipalSubjects(repository:ErpDataRepository) {
 val principalDark=LocalPrincipalDark.current
 val timetable by repository.timetable.collectAsState()
 val assignments by repository.assignments.collectAsState()
 val subjects=(timetable.map{it.subject}+assignments.map{it.subject}).filter{it.isNotBlank()}.distinct().sorted()
 LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(start=if(principalDark)Spacing.xl20 else Spacing.screenPadding,end=if(principalDark)Spacing.xl20 else Spacing.screenPadding,top=if(principalDark)Spacing.xl20 else Spacing.screenPadding,bottom=114.dp),verticalArrangement=Arrangement.spacedBy(Spacing.md12)) {
  item {PrincipalPageHeader("Subjects");Text("From accessible timetable and assignment records",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
  if(subjects.isEmpty())item {EmptyStateView("No subjects","No subject records are loaded for your account.")}
  items(subjects){subject->SchoolGroup{SchoolDetailRow(subject,"${timetable.count{it.subject==subject}} lessons")}}
 }
}
@Composable fun PrincipalCalendar(repository:ErpDataRepository) {
 val principalDark=LocalPrincipalDark.current
 val events by repository.events.collectAsState()
 var selected by remember {mutableStateOf<String?>(null)}
 LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(start=if(principalDark)Spacing.xl20 else Spacing.screenPadding,end=if(principalDark)Spacing.xl20 else Spacing.screenPadding,top=if(principalDark)Spacing.xl20 else Spacing.screenPadding,bottom=114.dp),verticalArrangement=Arrangement.spacedBy(Spacing.md12)) {
  item {PrincipalPageHeader("Calendar")}
  if(events.isEmpty())item {EmptyStateView("No events","No school events are available in the loaded records.")}
  items(events.sortedBy{it.date},key={it.id}) {event->PrincipalRecordRow(event.title,"${event.date} · ${event.time}",{selected=event.id})}
 }
 events.firstOrNull{it.id==selected}?.let {event->AlertDialog(onDismissRequest={selected=null},title={Text(event.title)},text={Column(Modifier.heightIn(max=PrincipalLayout.historyHeight).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(Spacing.sm8)){SchoolDetailRow("Date",event.date);SchoolDetailRow("Time",event.time);SchoolDetailRow("Location",event.location);Text(event.description)}},confirmButton={TextButton(onClick={selected=null}){Text("Done")}})}
}
