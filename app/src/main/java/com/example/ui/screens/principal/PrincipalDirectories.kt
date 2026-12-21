package com.example.ui.screens.principal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.ErpDataRepository
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable fun PrincipalStudents(repository:ErpDataRepository,open:(String)->Unit,add:()->Unit) {
 val principalDark=LocalPrincipalDark.current
 val students by repository.students.collectAsState();val actor by repository.currentUser.collectAsState()
 var query by rememberSaveable(actor.id){mutableStateOf("")};var search by rememberSaveable(actor.id) {mutableStateOf(false)}
 var cohort by rememberSaveable(actor.id){mutableStateOf("All classes")};var status by rememberSaveable(actor.id){mutableIntStateOf(0)};var filters by remember {mutableStateOf(false)}
 val columns=if(androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp>=700)2 else 1
 val scoped=students.filter {(cohort=="All classes"||it.fullClass==cohort)&&(query.isBlank()||it.name.contains(query,true)||it.admissionNumber.contains(query,true))}
 val active=scoped.filter {it.status=="ACTIVE"};val archived=scoped.filter {it.status=="ARCHIVED"};val other=scoped.filter {it.status !in setOf("ACTIVE","ARCHIVED")}
 val hasOther=students.any{it.status !in setOf("ACTIVE","ARCHIVED")}
 val groups=listOf(active,archived)+if(hasOther)listOf(other)else emptyList()
 val rows=groups.getOrElse(status){emptyList()}
 val palette=principalPanelPalette(principalDark)
 LazyColumn(Modifier.fillMaxSize().background(palette.canvas).testTag("principal_students"),contentPadding=PaddingValues(bottom=116.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
  item {
   PanelParabolicBand(
    overline="PRINCIPAL · DIRECTORY",
    title="Students.",
    tone=PanelUrgencyTone.LAVENDER_INFO,
    palette=palette,
    trailing={
     Surface(onClick=add,shape=CircleShape,color=if(principalDark)PanelColors.Yellow else Color(0xFF17161A),modifier=Modifier.testTag("fab_admit_student")){
      Row(Modifier.padding(horizontal=13.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)){
       Icon(Icons.Outlined.Add,null,Modifier.size(16.dp),tint=if(principalDark)Color(0xFF17161A) else Color.White)
       Text("Add",fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold,fontSize=12.sp,color=if(principalDark)Color(0xFF17161A) else Color.White)
      }
     }
    }
   ) { ink, muted ->
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
     PanelBandCounterPill("Active",active.size.toString(),status==0,ink,muted,principalDark,Modifier.weight(1f)){status=0}
     PanelBandCounterPill("Archived",archived.size.toString(),status==1,ink,muted,principalDark,Modifier.weight(1f)){status=1}
     if(hasOther)PanelBandCounterPill("Other",other.size.toString(),status==2,ink,muted,principalDark,Modifier.weight(1f)){status=2}
    }
   }
  }
  item {Column(Modifier.padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
   OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),label={Text("Search students")},singleLine=true,leadingIcon={Icon(Icons.Outlined.Search,null)},shape=RoundedCornerShape(14.dp))
   PrincipalSelect(cohort,listOf("All classes")+students.map {it.fullClass}.distinct().sorted(),{cohort=it})
  }}
  if(rows.isEmpty())item {Box(Modifier.padding(horizontal=16.dp)){EmptyStateView("No students","No accessible records match these filters.")}}
  items(rows.chunked(columns),key={it.first().id}) {group->Row(Modifier.padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(Spacing.xl24)){group.forEach{s->Box(Modifier.weight(1f)){PrincipalRecordRow(s.name,"Class ${s.fullClass} · Roll ${s.rollNumber}${if(s.status !in setOf("ACTIVE","ARCHIVED"))" · ${s.status}" else ""}",{open(s.id)},Modifier.testTag("student_row_${s.id}"))}};if(group.size<columns)Spacer(Modifier.weight(1f))}}
 }
 if(filters)AlertDialog(onDismissRequest={filters=false},title={Text("Filters")},text={PrincipalSelect(cohort,listOf("All classes")+students.map{it.fullClass}.distinct().sorted(),{cohort=it})},confirmButton={TextButton(onClick={filters=false}){Text("Done")}})
}
@Composable fun PrincipalStaff(repository:ErpDataRepository,open:(String)->Unit,add:()->Unit,allocations:()->Unit={}) {
 val principalDark=LocalPrincipalDark.current
 val teachers by repository.teachers.collectAsState();val actor by repository.currentUser.collectAsState()
 var department by rememberSaveable(actor.id){mutableStateOf("All departments")};var query by rememberSaveable(actor.id){mutableStateOf("")};var search by rememberSaveable(actor.id) {mutableStateOf(false)}
 val faculty=teachers;val rows=faculty.filter {(department=="All departments"||it.department==department)&&(query.isBlank()||it.name.contains(query,true)||it.subjects.any {subject->subject.contains(query,true)})}
 val palette=principalPanelPalette(principalDark)
 Scaffold(containerColor=palette.canvas,bottomBar={Surface(color=palette.lavenderWash,shape=RoundedCornerShape(16.dp),border=androidx.compose.foundation.BorderStroke(1.dp,palette.lavender.copy(alpha=if(principalDark)0.28f else 0.45f)),modifier=Modifier.padding(start=16.dp,end=16.dp,top=8.dp,bottom=114.dp)){SchoolRow("Allocations","View subject and class allocations",Icons.Outlined.People,allocations)}}) {padding->
 LazyColumn(Modifier.fillMaxSize().padding(padding).background(palette.canvas).testTag("principal_staff"),contentPadding=PaddingValues(bottom=16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
  item {
   PanelParabolicBand(
    overline="PRINCIPAL · FACULTY",
    title="Teaching staff.",
    tone=PanelUrgencyTone.LAVENDER_INFO,
    palette=palette,
    trailing={
     Surface(onClick=add,shape=CircleShape,color=if(principalDark)PanelColors.Yellow else Color(0xFF17161A),modifier=Modifier.testTag("fab_add_faculty")){
      Row(Modifier.padding(horizontal=13.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)){
       Icon(Icons.Outlined.PersonAdd,null,Modifier.size(16.dp),tint=if(principalDark)Color(0xFF17161A) else Color.White)
       Text("Add",fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold,fontSize=12.sp,color=if(principalDark)Color(0xFF17161A) else Color.White)
      }
     }
    }
   ) { ink, muted ->
    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
     PanelBandCounterPill("Teaching",faculty.size.toString(),true,ink,muted,principalDark,Modifier.weight(1f)){}
     PanelBandCounterPill("Departments",faculty.map{it.department}.distinct().size.toString(),false,ink,muted,principalDark,Modifier.weight(1f)){}
    }
   }
  }
  item {Column(Modifier.padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
   OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),label={Text("Search staff")},singleLine=true,leadingIcon={Icon(Icons.Outlined.Search,null)},shape=RoundedCornerShape(14.dp))
   PrincipalSelect(department,listOf("All departments")+faculty.map {it.department}.distinct().sorted(),{department=it})
  }}
  if(rows.isEmpty())item {Box(Modifier.padding(horizontal=16.dp)){EmptyStateView("No staff","No accessible teaching records match these filters.")}}
  items(rows,key={it.id}){teacher->Box(Modifier.padding(horizontal=16.dp)){PrincipalRecordRow(teacher.name,"${teacher.department} · ${teacher.assignedClasses.joinToString()}${if(teacher.status!="ACTIVE")" · ${teacher.status}"else""}",{open(teacher.id)})}}
 }
 }
}

@Composable fun PrincipalAllocations(repository:ErpDataRepository,open:(String)->Unit) {
 val principalDark=LocalPrincipalDark.current
 val staff by repository.teachers.collectAsState()
 LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(start=if(principalDark)Spacing.xl20 else Spacing.screenPadding,end=if(principalDark)Spacing.xl20 else Spacing.screenPadding,top=if(principalDark)Spacing.xl20 else Spacing.screenPadding,bottom=114.dp),verticalArrangement=Arrangement.spacedBy(Spacing.md12)) {
  item {PrincipalPageHeader("Allocations")}
  if(staff.isEmpty())item {EmptyStateView("No allocations","No accessible teaching allocations are available.")}
  items(staff,key={it.id}){teacher->SchoolGroup {Column(Modifier.padding(Spacing.md12)) {
   PrincipalRecordRow(teacher.name,teacher.department,{open(teacher.id)})
   SchoolDetailRow("Subjects",teacher.subjects.joinToString())
   SchoolDetailRow("Classes",teacher.assignedClasses.joinToString())
   SchoolDetailRow("Weekly periods",teacher.weeklyPeriods.toString())
  }}}
 }
}
