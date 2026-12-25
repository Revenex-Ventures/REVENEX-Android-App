package com.example.ui.screens.students.portal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.*
import com.example.data.repository.ErpDataRepository
import com.example.ui.components.*
import com.example.ui.navigation.Screen
import com.example.ui.theme.*

internal fun studentPublishedReports(student:Student?,reports:List<ReportCard>)=reports.filter{student!=null&&it.published&&it.studentId==student.id&&it.schoolId==student.schoolId&&it.sessionId==student.sessionId}

@Composable fun StudentLearn(navigate:(String)->Unit) {
 val dark=LocalStudentDark.current
 val palette=panelPalette(dark)
 val back=LocalWorkspaceBack.current
 val bandBg=if(dark)androidx.compose.ui.graphics.Color(0xFF2B234A) else androidx.compose.ui.graphics.Color(0xFFC3B2FF)
 val bandBlob=if(dark)androidx.compose.ui.graphics.Color(0xFF3C3066) else androidx.compose.ui.graphics.Color(0xFFD5C8FF)
 val bandInk=if(dark)androidx.compose.ui.graphics.Color(0xFFF3EEFF) else androidx.compose.ui.graphics.Color(0xFF221352)
 val bandMuted=if(dark)androidx.compose.ui.graphics.Color(0xFFC4B6EC) else androidx.compose.ui.graphics.Color(0xFF4A3A82)
 data class LearnTile(val title:String,val subtitle:String,val route:String,val icon:androidx.compose.ui.graphics.vector.ImageVector,val bg:androidx.compose.ui.graphics.Color,val blob:androidx.compose.ui.graphics.Color,val iconBg:androidx.compose.ui.graphics.Color,val iconTint:androidx.compose.ui.graphics.Color,val titleInk:androidx.compose.ui.graphics.Color)
 val tiles=listOf(
  LearnTile("Assignments","Track due work & submit",Screen.Homework.route,StudentIcons.Clipboard,if(dark)androidx.compose.ui.graphics.Color(0xFF2D244B) else androidx.compose.ui.graphics.Color(0xFFECE4FF),if(dark)androidx.compose.ui.graphics.Color(0xFF3D3166) else androidx.compose.ui.graphics.Color(0xFFDAD0FF),palette.lavender,androidx.compose.ui.graphics.Color(0xFF241457),palette.ink),
  LearnTile("Results","Scores & report PDFs",Screen.ReportCard.route,StudentIcons.Results,if(dark)androidx.compose.ui.graphics.Color(0xFF173628) else androidx.compose.ui.graphics.Color(0xFFE5F8ED),if(dark)androidx.compose.ui.graphics.Color(0xFF224F3B) else androidx.compose.ui.graphics.Color(0xFFC4F0D7),palette.mint,androidx.compose.ui.graphics.Color(0xFF0F3B26),palette.ink),
  LearnTile("Library","Books & shelf catalog",Screen.Library.route,StudentIcons.Book,if(dark)androidx.compose.ui.graphics.Color(0xFF362C12) else androidx.compose.ui.graphics.Color(0xFFFFF4CC),if(dark)androidx.compose.ui.graphics.Color(0xFF4D3E19) else androidx.compose.ui.graphics.Color(0xFFFFE694),palette.yellow,androidx.compose.ui.graphics.Color(0xFF3A2A00),palette.ink),
  LearnTile("Resources","Notes & study packs",Screen.StudyMaterial.route,StudentIcons.Document,if(dark)androidx.compose.ui.graphics.Color(0xFF3E221B) else androidx.compose.ui.graphics.Color(0xFFFFE4DC),if(dark)androidx.compose.ui.graphics.Color(0xFF542E24) else androidx.compose.ui.graphics.Color(0xFFFFCBBE),palette.coral,androidx.compose.ui.graphics.Color(0xFF7D2A10),palette.ink)
 )
 LazyColumn(Modifier.fillMaxSize().background(palette.canvas),contentPadding=PaddingValues(bottom=116.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
  // 1. Curved parabolic Lavender hero band
  item{
   Box(Modifier.fillMaxWidth()){
    androidx.compose.foundation.Canvas(Modifier.matchParentSize()){
     val sagitta=28.dp.toPx();val w=size.width;val h=size.height
     val path=androidx.compose.ui.graphics.Path().apply{moveTo(0f,0f);lineTo(w,0f);lineTo(w,h);quadraticTo(w/2f,h-sagitta*2f,0f,h);close()}
     drawPath(path,color=bandBg)
     clipPath(path){
      drawCircle(color=bandBlob.copy(alpha=0.72f),radius=w*0.36f,center=androidx.compose.ui.geometry.Offset(w*0.90f,h*0.18f))
      drawCircle(color=bandBlob.copy(alpha=0.4f),radius=w*0.22f,center=androidx.compose.ui.geometry.Offset(w*0.08f,h*0.72f))
     }
    }
    Column(Modifier.fillMaxWidth().padding(start=18.dp,end=18.dp,top=12.dp,bottom=42.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
     Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
      if(back!=null){Surface(onClick=back,shape=androidx.compose.foundation.shape.RoundedCornerShape(12.dp),color=if(dark)androidx.compose.ui.graphics.Color.White.copy(alpha=0.10f) else androidx.compose.ui.graphics.Color.White.copy(alpha=0.65f),modifier=Modifier.size(38.dp)){Box(contentAlignment=Alignment.Center){Icon(Icons.Outlined.ArrowBack,"Back",Modifier.size(19.dp),tint=bandInk)}}}
      Text("LEARN",fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold,fontSize=androidx.compose.ui.unit.TextUnit(10.5f,androidx.compose.ui.unit.TextUnitType.Sp),letterSpacing=androidx.compose.ui.unit.TextUnit(1f,androidx.compose.ui.unit.TextUnitType.Sp),color=bandMuted)
     }
     Text("Your next\nchapter.",fontFamily=PanelFontFamily,fontWeight=FontWeight.ExtraBold,fontSize=androidx.compose.ui.unit.TextUnit(30f,androidx.compose.ui.unit.TextUnitType.Sp),lineHeight=androidx.compose.ui.unit.TextUnit(33f,androidx.compose.ui.unit.TextUnitType.Sp),letterSpacing=androidx.compose.ui.unit.TextUnit(-0.8f,androidx.compose.ui.unit.TextUnitType.Sp),color=bandInk)
     Text("Classwork, published results & study tools in one calm hub.",fontFamily=PanelFontFamily,fontSize=androidx.compose.ui.unit.TextUnit(13f,androidx.compose.ui.unit.TextUnitType.Sp),color=bandMuted)
    }
   }
  }
  // 2. Expressive Bento 2×2 Grid with soft overlapping corner blobs
  item{
   Column(Modifier.fillMaxWidth().padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
    tiles.chunked(2).forEach{row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)){
     row.forEach{tile->
      Surface(onClick={navigate(tile.route)},modifier=Modifier.weight(1f).heightIn(min=146.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(22.dp)),shape=androidx.compose.foundation.shape.RoundedCornerShape(22.dp),color=tile.bg,border=androidx.compose.foundation.BorderStroke(1.dp,tile.iconBg.copy(alpha=if(dark)0.24f else 0.42f))){
       Box(Modifier.fillMaxSize().clip(androidx.compose.foundation.shape.RoundedCornerShape(22.dp))){
        androidx.compose.foundation.Canvas(Modifier.matchParentSize()){drawCircle(color=tile.blob.copy(alpha=0.65f),radius=size.width*0.44f,center=androidx.compose.ui.geometry.Offset(size.width*0.92f,size.height*0.12f))}
        Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.SpaceBetween){
         Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.Top){
          Surface(shape=androidx.compose.foundation.shape.RoundedCornerShape(13.dp),color=tile.iconBg){Box(Modifier.size(42.dp),contentAlignment=Alignment.Center){Icon(tile.icon,null,Modifier.size(21.dp),tint=tile.iconTint)}}
          Surface(shape=androidx.compose.foundation.shape.CircleShape,color=if(dark)androidx.compose.ui.graphics.Color.White.copy(alpha=0.10f) else androidx.compose.ui.graphics.Color.White.copy(alpha=0.72f)){Icon(Icons.Outlined.NorthEast,null,Modifier.padding(5.dp).size(14.dp),tint=tile.titleInk)}
         }
         Column(verticalArrangement=Arrangement.spacedBy(2.dp)){
          Text(tile.title,fontFamily=PanelFontFamily,fontWeight=FontWeight.ExtraBold,fontSize=androidx.compose.ui.unit.TextUnit(16f,androidx.compose.ui.unit.TextUnitType.Sp),color=tile.titleInk)
          Text(tile.subtitle,fontFamily=PanelFontFamily,fontSize=androidx.compose.ui.unit.TextUnit(12f,androidx.compose.ui.unit.TextUnitType.Sp),color=palette.muted)
         }
        }
       }
      }
     }
    }}
   }
  }
  // 3. Featured Examinations ticket card with rotated diamond badge & dashed divider
  item{
   Surface(onClick={navigate(Screen.Exams.route)},modifier=Modifier.fillMaxWidth().padding(horizontal=16.dp),shape=androidx.compose.foundation.shape.RoundedCornerShape(22.dp),color=palette.card,border=androidx.compose.foundation.BorderStroke(1.dp,palette.hairline)){
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
     Box(Modifier.size(48.dp),contentAlignment=Alignment.Center){
      Box(Modifier.size(38.dp).rotate(45f).clip(androidx.compose.foundation.shape.RoundedCornerShape(11.dp)).background(palette.lavenderWash))
      Icon(StudentIcons.Calendar,null,Modifier.size(20.dp),tint=palette.onLavender)
     }
     Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)){
      Text("EXAMINATIONS",fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold,fontSize=androidx.compose.ui.unit.TextUnit(9.5f,androidx.compose.ui.unit.TextUnitType.Sp),letterSpacing=androidx.compose.ui.unit.TextUnit(0.8f,androidx.compose.ui.unit.TextUnitType.Sp),color=palette.muted)
      Text("Exam schedule & rooms",fontFamily=PanelFontFamily,fontWeight=FontWeight.ExtraBold,fontSize=androidx.compose.ui.unit.TextUnit(15.5f,androidx.compose.ui.unit.TextUnitType.Sp),color=palette.ink)
      Text("View published dates for your class",fontFamily=PanelFontFamily,fontSize=androidx.compose.ui.unit.TextUnit(12f,androidx.compose.ui.unit.TextUnitType.Sp),color=palette.muted)
     }
     Surface(shape=androidx.compose.foundation.shape.CircleShape,color=palette.lavenderWash){Icon(Icons.Outlined.ChevronRight,null,Modifier.padding(6.dp).size(18.dp),tint=palette.onLavender)}
    }
   }
  }
 }
}

@Composable fun StudentResults(repository:ErpDataRepository,reportId:String?=null) {
 val student=ownStudent(repository);val reports by repository.reportCards.collectAsState()
 StudentPanelResults(student=student,published=studentPublishedReports(student,reports),initialId=reportId,dark=LocalStudentDark.current)
}

@Composable fun StudentResources(repository:ErpDataRepository) {
 val dark=LocalStudentDark.current
 val palette=panelPalette(dark)
 val student=ownStudent(repository);val materials by repository.studyMaterials.collectAsState()
 val own=materials.filter{student!=null&&it.schoolId==student.schoolId&&it.classGrade==student.classGrade}
 var query by rememberSaveable{mutableStateOf("")}
 var subject by rememberSaveable{mutableStateOf("All")}
 var selected by rememberSaveable{mutableStateOf("")}
 val focused=own.firstOrNull{it.id==selected}
 androidx.activity.compose.BackHandler(focused!=null){selected=""}
 val subjects=listOf("All")+own.map{it.subject}.distinct()
 val visible=own.filter{(subject=="All"||it.subject==subject)&&(it.title.contains(query,true)||it.description.contains(query,true))}

 LazyColumn(Modifier.fillMaxSize().background(palette.canvas).testTag("student_resources"),contentPadding=PaddingValues(bottom=116.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  if(focused!=null){
   item{
    PanelParabolicBand(
     overline="${focused.subject} · Class ${focused.classGrade}",
     title=focused.title,
     tone=PanelUrgencyTone.CORAL_URGENT,
     palette=palette,
     onBack={selected=""}
    ){_,muted->
     Text("${focused.fileType} · ${focused.fileSize}",fontFamily=PanelFontFamily,fontSize=androidx.compose.ui.unit.TextUnit(12.5f,androidx.compose.ui.unit.TextUnitType.Sp),color=muted)
    }
   }
   item{
    PanelInfoCard(palette,Modifier.padding(horizontal=16.dp)){
     Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
      Text("ABOUT THIS RESOURCE",fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold,fontSize=androidx.compose.ui.unit.TextUnit(9.5f,androidx.compose.ui.unit.TextUnitType.Sp),letterSpacing=androidx.compose.ui.unit.TextUnit(0.8f,androidx.compose.ui.unit.TextUnitType.Sp),color=palette.muted)
      Text(focused.description.ifBlank{"No additional description."},fontFamily=PanelFontFamily,color=palette.ink)
      HorizontalDivider(color=palette.hairline)
      Text("Shared by ${focused.teacherName.ifBlank{"School faculty"}}",fontFamily=PanelFontFamily,color=palette.muted,style=MaterialTheme.typography.bodySmall)
      if(focused.attachmentUrl.isNotBlank())SchoolDocumentButton(focused.attachmentUrl,focused.attachmentName.ifBlank{"Open document"})
      else Text("Download link unavailable",fontFamily=PanelFontFamily,color=palette.muted,style=MaterialTheme.typography.bodySmall)
     }
    }
   }
   return@LazyColumn
  }
  item{
   PanelParabolicBand(
    overline="Study pack",
    title="Resources.",
    tone=PanelUrgencyTone.CORAL_URGENT,
    palette=palette
   ){ink,_->
    OutlinedTextField(
     query,{query=it},
     placeholder={Text("Search notes or topics",fontFamily=PanelFontFamily)},
     leadingIcon={Icon(Icons.Outlined.Search,null,tint=palette.muted)},
     singleLine=true,
     shape=androidx.compose.foundation.shape.CircleShape,
     modifier=Modifier.fillMaxWidth(),
     colors=OutlinedTextFieldDefaults.colors(
      focusedContainerColor=if(dark)palette.card else androidx.compose.ui.graphics.Color.White,
      unfocusedContainerColor=if(dark)palette.card else androidx.compose.ui.graphics.Color.White,
      focusedBorderColor=androidx.compose.ui.graphics.Color.Transparent,
      unfocusedBorderColor=androidx.compose.ui.graphics.Color.Transparent
     )
    )
    if(subjects.size>1){
     LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp)){
      items(subjects){value->
       val active=subject==value
       Surface(
        onClick={subject=value},
        shape=androidx.compose.foundation.shape.CircleShape,
        color=if(active)(if(dark)PanelColors.Yellow else androidx.compose.ui.graphics.Color(0xFF17161A)) else ink.copy(alpha=0.14f)
       ){
        Text(
         value,
         modifier=Modifier.padding(horizontal=13.dp,vertical=7.dp),
         fontFamily=PanelFontFamily,
         fontWeight=FontWeight.Bold,
         fontSize=androidx.compose.ui.unit.TextUnit(11.5f,androidx.compose.ui.unit.TextUnitType.Sp),
         color=if(active)(if(dark)androidx.compose.ui.graphics.Color(0xFF17161A) else androidx.compose.ui.graphics.Color.White) else ink
        )
       }
      }
     }
    }
   }
  }
  if(visible.isEmpty())item{Box(Modifier.padding(horizontal=16.dp)){EmptyStateView("No resources","Notes shared for your class will appear here.")}}
  items(visible,key={it.id}){material->
   val tint=panelSubjectTint(material.subject,dark)
   Surface(
    onClick={selected=material.id},
    modifier=Modifier.fillMaxWidth().padding(horizontal=16.dp),
    shape=androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
    color=palette.card,
    border=androidx.compose.foundation.BorderStroke(1.dp,palette.hairline)
   ){
    Row(Modifier.padding(14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)){
     PanelDiamondBadge(StudentIcons.Document,tint.wash,if(dark)tint.edge else androidx.compose.ui.graphics.Color(0xFF1E1A2A))
     Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
      Text("${material.subject.uppercase()} · ${material.fileType}",fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold,fontSize=androidx.compose.ui.unit.TextUnit(9.5f,androidx.compose.ui.unit.TextUnitType.Sp),letterSpacing=androidx.compose.ui.unit.TextUnit(0.7f,androidx.compose.ui.unit.TextUnitType.Sp),color=palette.muted)
      Text(material.title,fontFamily=PanelFontFamily,fontWeight=FontWeight.ExtraBold,fontSize=androidx.compose.ui.unit.TextUnit(15f,androidx.compose.ui.unit.TextUnitType.Sp),color=palette.ink,maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
      if(material.description.isNotBlank())Text(material.description,fontFamily=PanelFontFamily,fontSize=androidx.compose.ui.unit.TextUnit(12f,androidx.compose.ui.unit.TextUnitType.Sp),color=palette.muted,maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
     }
     Icon(Icons.Outlined.ChevronRight,null,Modifier.size(18.dp),tint=palette.mutedSoft)
    }
   }
  }
 }
}

@Composable fun StudentExaminations(repository:ErpDataRepository) {
 val dark=LocalStudentDark.current
 val palette=panelPalette(dark)
 val student=ownStudent(repository);val schedules by repository.examSchedules.collectAsState()
 val own=schedules.filter{student!=null&&it.isPublished&&it.schoolId==student.schoolId&&it.sessionId==student.sessionId&&it.classGrade==student.classGrade}
 LazyColumn(Modifier.fillMaxSize().background(palette.canvas),contentPadding=PaddingValues(bottom=116.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  item{
   PanelParabolicBand(
    overline="Examinations",
    title="Exam schedule.",
    tone=PanelUrgencyTone.LAVENDER_INFO,
    palette=palette,
    sagitta=10.dp,
    bottomPadding=22.dp,
    trailing={
     Surface(shape=androidx.compose.foundation.shape.CircleShape,color=if(dark)androidx.compose.ui.graphics.Color.White.copy(alpha=0.14f) else androidx.compose.ui.graphics.Color.White.copy(alpha=0.68f)){
      Text(
       if(own.size==1)"1 exam" else "${own.size} exams",
       modifier=Modifier.padding(horizontal=10.dp,vertical=5.dp),
       fontFamily=PanelFontFamily,
       fontWeight=FontWeight.Bold,
       fontSize=androidx.compose.ui.unit.TextUnit(11f,androidx.compose.ui.unit.TextUnitType.Sp),
       color=if(dark)androidx.compose.ui.graphics.Color(0xFFF3EEFF) else androidx.compose.ui.graphics.Color(0xFF221352)
      )
     }
    }
   )
  }
  if(own.isEmpty())item{Box(Modifier.padding(horizontal=16.dp)){EmptyStateView("No published examinations","Your class exam schedule will appear when published by school.")}}
  items(own,key={it.id}){exam->
   PanelInfoCard(palette,Modifier.padding(horizontal=16.dp)){
    Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
     Column(verticalArrangement=Arrangement.spacedBy(2.dp)){
      Text(exam.term.uppercase(),fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold,fontSize=androidx.compose.ui.unit.TextUnit(9.5f,androidx.compose.ui.unit.TextUnitType.Sp),letterSpacing=androidx.compose.ui.unit.TextUnit(0.8f,androidx.compose.ui.unit.TextUnitType.Sp),color=palette.muted)
      Text(exam.title,fontFamily=PanelFontFamily,fontWeight=FontWeight.ExtraBold,fontSize=androidx.compose.ui.unit.TextUnit(18f,androidx.compose.ui.unit.TextUnitType.Sp),color=palette.ink)
      Text("${exam.startDate} – ${exam.endDate}",fontFamily=PanelFontFamily,fontSize=androidx.compose.ui.unit.TextUnit(12f,androidx.compose.ui.unit.TextUnitType.Sp),color=palette.muted)
     }
     exam.subjects.forEach{subject->
      val tint=panelSubjectTint(subject.subjectName,dark)
      HorizontalDivider(color=palette.hairline)
      Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
       PanelDiamondBadge(studentSubjectIcon(subject.subjectName),tint.wash,if(dark)tint.edge else androidx.compose.ui.graphics.Color(0xFF1E1A2A),size=40.dp)
       Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)){
        Text(subject.subjectName,fontFamily=PanelFontFamily,fontWeight=FontWeight.ExtraBold,fontSize=androidx.compose.ui.unit.TextUnit(14.5f,androidx.compose.ui.unit.TextUnitType.Sp),color=palette.ink)
        Text("${subject.date} · ${subject.time} · ${subject.room}",fontFamily=PanelFontFamily,fontSize=androidx.compose.ui.unit.TextUnit(12f,androidx.compose.ui.unit.TextUnitType.Sp),color=palette.muted)
        Text("Passing marks: ${subject.passingMarks ?: "Not configured"}", fontFamily = PanelFontFamily, style = MaterialTheme.typography.bodySmall, color = palette.muted)
       }
       Surface(shape=androidx.compose.foundation.shape.CircleShape,color=palette.lavenderWash){
        Text("${subject.maxMarks} pt",modifier=Modifier.padding(horizontal=8.dp,vertical=4.dp),fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold,fontSize=androidx.compose.ui.unit.TextUnit(10f,androidx.compose.ui.unit.TextUnitType.Sp),color=palette.onLavender)
       }
      }
     }
    }
   }
  }
 }
}
