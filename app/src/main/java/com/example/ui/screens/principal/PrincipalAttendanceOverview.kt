package com.example.ui.screens.principal

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.repository.ErpDataRepository
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.screens.attendance.parseSchoolRecordDate
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable fun PrincipalAttendanceOverview(repository:ErpDataRepository,openClass:(String,String)->Unit,report:()->Unit) {
 val students by repository.students.collectAsState();val saved by repository.classAttendance.collectAsState()
 val dates=saved.values.mapNotNull {parseSchoolRecordDate(it.date)}.distinct().sortedDescending()
 var selected by remember {mutableStateOf<LocalDate?>(null)}
 val date=selected ?: dates.firstOrNull() ?: LocalDate.now()
 val onDate=saved.values.filter {parseSchoolRecordDate(it.date)==date}
 val slots=onDate.map {it.sessionSlot}.distinct().sorted()
 var chosenSlot by remember(date){mutableStateOf<String?>(null)}
 val slot=chosenSlot ?: slots.firstOrNull {it.contains("Morning",true)} ?: slots.firstOrNull()
 val records=onDate.filter {it.sessionSlot==slot}
 var info by remember {mutableStateOf(false)}
 val total=records.sumOf {it.totalStudents};val present=records.sumOf {it.presentCount+it.lateCount+it.excusedCount};val absent=records.sumOf {it.absentCount}
 val format=DateTimeFormatter.ofPattern("dd MMM uuuu",Locale.getDefault())
 val choices=(listOf(LocalDate.now())+dates).distinct().sortedDescending()
 val palette=principalPanelPalette(LocalPrincipalDark.current)
 val presentPct=if(total==0)0 else (present*100/total)
 Scaffold(containerColor=palette.canvas,bottomBar={Button(onClick=report,shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth().padding(start=16.dp,end=16.dp,top=8.dp,bottom=114.dp)){Icon(Icons.Outlined.BarChart,null);Spacer(Modifier.width(Spacing.sm8));Text("View report",fontFamily=PanelFontFamily,fontWeight=FontWeight.SemiBold)}}) {padding->
 LazyColumn(Modifier.fillMaxSize().padding(padding).background(palette.canvas).testTag("principal_attendance_overview"),contentPadding=PaddingValues(bottom=16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
  item {
   PanelParabolicBand(
    overline="PRINCIPAL · ATTENDANCE",
    title="School registers.",
    tone=PanelUrgencyTone.MINT_CLEAR,
    palette=palette,
    trailing={IconButton(onClick={info=true}){Icon(Icons.Outlined.Info,"Attendance scope",tint=if(palette.isDark)Color(0xFFECFAF1) else Color(0xFF0E3924))}}
   ) { ink, muted ->
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
     PanelMiniRing(
      percent=presentPct,
      label="Present",
      ink=ink,
      muted=muted,
      trackColor=if(palette.isDark)Color.White.copy(alpha=0.14f) else Color.White.copy(alpha=0.52f),
      fillColor=if(palette.isDark)PanelColors.Mint else Color(0xFF0E5E3A),
      showDashWhenEmpty=true,
      isEmpty=total==0
     )
     Row(Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
      PanelBandCounterPill("Present",if(total==0)"—" else present.toString(),true,ink,muted,palette.isDark,Modifier.weight(1f)){}
      PanelBandCounterPill("Absent",if(total==0)"—" else absent.toString(),false,ink,muted,palette.isDark,Modifier.weight(1f)){}
     }
    }
   }
  }
  item {Column(Modifier.padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
   PrincipalSelect(date.format(format),choices.map {it.format(format)},{value->selected=choices.first {it.format(format)==value}})
   if(slots.size>1)PrincipalSelect(slot.orEmpty(),slots,{chosenSlot=it})
  }}
  items(students.map {it.fullClass}.distinct().sortedWith(compareByDescending<String> {c->records.any {"${it.classGrade}-${it.division}"==c}}.thenBy {it})) {cohort->
   val rows=records.filter {"${it.classGrade}-${it.division}"==cohort};val count=rows.sumOf {it.totalStudents};val p=rows.sumOf {it.presentCount+it.lateCount+it.excusedCount}
   val pct=if(count==0)0 else (p*100/count)
   val marked=count>0
   PanelInfoCard(palette=palette,modifier=Modifier.padding(horizontal=16.dp).testTag("principal_class_$cohort"),onClick={openClass(cohort,date.toString())}) {
    Row(Modifier.padding(14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
     PanelDiamondBadge(
      icon=if(marked)Icons.Outlined.CheckCircle else Icons.Outlined.Schedule,
      wash=if(marked)palette.mintWash else palette.yellowWash,
      tint=if(marked)palette.onMint else palette.onYellow,
      size=42.dp
     )
     Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(6.dp)) {
      Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
       Text("Class $cohort",Modifier.weight(1f),fontFamily=PanelFontFamily,style=MaterialTheme.typography.titleSmall,fontWeight=FontWeight.ExtraBold,color=palette.ink)
       androidx.compose.material3.Surface(shape=androidx.compose.foundation.shape.CircleShape,color=if(marked)palette.mintWash else palette.lavenderWash) {
        Text(if(marked)"$p/$count · $pct%" else "Pending",Modifier.padding(horizontal=9.dp,vertical=3.dp),fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold,fontSize=androidx.compose.ui.unit.TextUnit(10.5f,androidx.compose.ui.unit.TextUnitType.Sp),color=if(marked)palette.onMint else palette.onLavender)
       }
      }
      Box(Modifier.fillMaxWidth().height(6.dp).background(if(marked)palette.mintWash else palette.hairline,RoundedCornerShape(50))) {
       if(marked)Box(Modifier.fillMaxWidth((p.toFloat()/count).coerceIn(0.03f,1f)).fillMaxHeight().background(if(palette.isDark)palette.mint else Color(0xFF14543A),RoundedCornerShape(50)))
      }
     }
     Icon(Icons.Outlined.ChevronRight,null,tint=palette.mutedSoft)
    }
   }
  }
  if(students.isEmpty())item {Box(Modifier.padding(horizontal=16.dp)){EmptyStateView("No classes","No student classes are available to your account.")}}
 }
 }
 if(info)AlertDialog(onDismissRequest={info=false},title={Text("Attendance scope")},text={Text("Saved student registers for $date · ${slot ?: "no slot available"}. Staff attendance and corrections are not configured.")},confirmButton={TextButton(onClick={info=false}){Text("Done")}})
}


@Composable fun PrincipalClassHistory(repository:ErpDataRepository,cohort:String,date:String,onBack:()->Unit) {
 val students by repository.students.collectAsState();val registers by repository.classAttendance.collectAsState()
 var selected by remember {mutableStateOf<String?>(null)};var query by remember {mutableStateOf("")}
 val day=registers.values.filter {"${it.classGrade}-${it.division}"==cohort&&parseSchoolRecordDate(it.date)?.toString()==date}
 val pupils=students.filter {it.fullClass==cohort&&(it.name.contains(query,true)||it.rollNumber.toString().contains(query))}.sortedBy {it.rollNumber}
 LazyColumn(Modifier.fillMaxSize().testTag("principal_class_history"),contentPadding=PaddingValues(if(LocalPrincipalDark.current)Spacing.xl20 else Spacing.screenPadding),verticalArrangement=Arrangement.spacedBy(Spacing.md12)) {
  item {PrincipalPageHeader("Class $cohort");Text(date,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
  item {OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),singleLine=true,placeholder={Text("Search students")},leadingIcon={Icon(Icons.Outlined.Search,null)})}
  if(pupils.isEmpty())item {EmptyStateView("No students","No accessible students match this class or search.")}
  items(pupils,key={it.id}){student->
   val entries=day.flatMap {it.studentList}.filter {it.studentId==student.id}
   PrincipalRecordRow(student.name,"Roll ${student.rollNumber}",{selected=student.id},Modifier.testTag("principal_history_${student.id}")) {
    Text(entries.joinToString {it.status.label}.ifBlank {"No record"},style=MaterialTheme.typography.labelSmall)
   }
  }
 }
 selected?.let {id->
  val student=students.firstOrNull {it.id==id}
  val rows=registers.values.mapNotNull {r->r.studentList.firstOrNull {it.studentId==id}?.let {Triple(r.date,r.sessionSlot,it.status)}}.sortedByDescending {parseSchoolRecordDate(it.first)}
  AlertDialog(onDismissRequest={selected=null},title={Text(student?.name ?: "Attendance history")},text={LazyColumn(Modifier.heightIn(max=PrincipalLayout.historyHeight),verticalArrangement=Arrangement.spacedBy(Spacing.sm8)) {
   if(rows.isEmpty())item {Text("No saved history")}
   items(rows){(day,slot,status)->Column {SchoolDetailRow(day,status.label);Text(slot,style=MaterialTheme.typography.bodySmall);HorizontalDivider()}}
  }},confirmButton={TextButton(onClick={selected=null}){Text("Done")}})
 }
}
