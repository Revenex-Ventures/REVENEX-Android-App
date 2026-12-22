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
   OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),label={Text("Search students")},singleLine=true,leadingIcon={Icon(Icons.Outlined.Search,null)},shape=CircleShape,colors=OutlinedTextFieldDefaults.colors(focusedContainerColor=palette.card,unfocusedContainerColor=palette.card,focusedBorderColor=palette.lavender,unfocusedBorderColor=palette.hairline))
   PrincipalSelect(cohort,listOf("All classes")+students.map {it.fullClass}.distinct().sorted(),{cohort=it})
  }}
  if(rows.isEmpty())item {Box(Modifier.padding(horizontal=16.dp)){EmptyStateView("No students","No accessible records match these filters.")}}
  items(rows.chunked(columns),key={it.first().id}) {group->Row(Modifier.padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(Spacing.md12)){group.forEach{s->
   val toneIdx=kotlin.math.abs(s.rollNumber)%4
   val (avBg,avInk)=when(toneIdx){
    0->palette.lavenderWash to palette.onLavender
    1->palette.mintWash to palette.onMint
    2->palette.yellowWash to palette.onYellow
    else->palette.coralWash to palette.onCoral
   }
   val pct=s.attendancePercent.toInt()
   Surface(onClick={open(s.id)},modifier=Modifier.weight(1f).testTag("student_row_${s.id}"),shape=RoundedCornerShape(18.dp),color=palette.card,border=androidx.compose.foundation.BorderStroke(1.dp,palette.hairline)) {
    Row(Modifier.padding(horizontal=12.dp,vertical=11.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
     Avatar(s.name,size=42.dp,background=avBg,textColor=avInk)
     Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
      Text(s.name,fontFamily=PanelFontFamily,fontWeight=FontWeight.ExtraBold,fontSize=14.5.sp,color=palette.ink,maxLines=1)
      Text("Class ${s.fullClass} · Roll ${s.rollNumber}${if(s.status !in setOf("ACTIVE","ARCHIVED"))" · ${s.status}" else ""}",fontFamily=PanelFontFamily,fontSize=11.5.sp,color=palette.muted,maxLines=1)
     }
     Surface(shape=CircleShape,color=if(pct>=85)palette.mintWash else if(pct>=70)palette.yellowWash else palette.coralWash) {
      Text("$pct%",Modifier.padding(horizontal=8.dp,vertical=4.dp),fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold,fontSize=10.5.sp,color=if(pct>=85)palette.onMint else if(pct>=70)palette.onYellow else palette.onCoral)
     }
    }
   }
  };if(group.size<columns)Spacer(Modifier.weight(1f))}}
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
   OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),label={Text("Search staff")},singleLine=true,leadingIcon={Icon(Icons.Outlined.Search,null)},shape=CircleShape,colors=OutlinedTextFieldDefaults.colors(focusedContainerColor=palette.card,unfocusedContainerColor=palette.card,focusedBorderColor=palette.lavender,unfocusedBorderColor=palette.hairline))
   PrincipalSelect(department,listOf("All departments")+faculty.map {it.department}.distinct().sorted(),{department=it})
  }}
  if(rows.isEmpty())item {Box(Modifier.padding(horizontal=16.dp)){EmptyStateView("No staff","No accessible teaching records match these filters.")}}
  items(rows,key={it.id}){teacher->
   val toneIdx=kotlin.math.abs(teacher.name.hashCode())%4
   val (avBg,avInk)=when(toneIdx){
    0->palette.lavenderWash to palette.onLavender
    1->palette.mintWash to palette.onMint
    2->palette.yellowWash to palette.onYellow
    else->palette.coralWash to palette.onCoral
   }
   Surface(onClick={open(teacher.id)},modifier=Modifier.fillMaxWidth().padding(horizontal=16.dp),shape=RoundedCornerShape(18.dp),color=palette.card,border=androidx.compose.foundation.BorderStroke(1.dp,palette.hairline)) {
    Row(Modifier.padding(horizontal=12.dp,vertical=11.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
     Avatar(teacher.name.replace(Regex("^(Dr\\.?|Prof\\.?|Mr\\.?|Mrs\\.?|Ms\\.?)\\s+"),""),size=42.dp,background=avBg,textColor=avInk)
     Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
      Text(teacher.name,fontFamily=PanelFontFamily,fontWeight=FontWeight.ExtraBold,fontSize=14.5.sp,color=palette.ink,maxLines=1)
      Text("${teacher.department} · ${teacher.assignedClasses.joinToString()}",fontFamily=PanelFontFamily,fontSize=11.5.sp,color=palette.muted,maxLines=1)
     }
     Surface(shape=CircleShape,color=palette.lavenderWash) {
      Text("${teacher.weeklyPeriods}p/wk",Modifier.padding(horizontal=8.dp,vertical=4.dp),fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold,fontSize=10.5.sp,color=palette.onLavender)
     }
    }
   }
  }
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
