package com.example.ui.screens.principal

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.ErpDataRepository
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.screens.attendance.parseSchoolRecordDate
import kotlinx.coroutines.*
import java.time.LocalDate
import java.time.DayOfWeek
import java.time.temporal.TemporalAdjusters

/** Escape both CSV syntax and spreadsheet formula cells. No remote export service. */
internal fun principalCsv(rows:List<List<String>>):String=rows.joinToString("\r\n") {row->row.joinToString(",") {cell->
 val safe=if(cell.trimStart().firstOrNull() in listOf('=','+','-','@')||cell.startsWith('\t')||cell.startsWith('\r'))"'$cell" else cell
 "\"${safe.replace("\"","\"\"")}\""
}}+"\r\n"
private data class SavedReport(val name:String,val uri:Uri,val bytes:Int,val date:String)
private data class PendingReport(val actor:String,val name:String,val csv:String)

@Composable fun PrincipalReports(repository:ErpDataRepository) {
 val students by repository.students.collectAsState();val staff by repository.teachers.collectAsState()
 val fees by repository.feeRecords.collectAsState();val registers by repository.classAttendance.collectAsState()
 val cards by repository.reportCards.collectAsState();val actor by repository.currentUser.collectAsState()
 var period by rememberSaveable(actor.id){mutableStateOf("All records")}
 var category by rememberSaveable(actor.id){mutableStateOf("Attendance")};var detail by rememberSaveable(actor.id){mutableStateOf(false)}
 val context=LocalContext.current;val scope=rememberCoroutineScope();val tableScroll=rememberScrollState()
 var pending by remember(actor.id){mutableStateOf<PendingReport?>(null)}
 var busy by remember(actor.id){mutableStateOf(false)};var message by remember(actor.id){mutableStateOf<String?>(null)}
 val recent=remember(actor.id){mutableStateListOf<SavedReport>()}
 fun inPeriod(value:String):Boolean {
  if(period=="All records")return true
  val date=parseSchoolRecordDate(value) ?: return false;val now=LocalDate.now()
  val start=if(period=="This week")now.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))else now.withDayOfMonth(1)
  return !date.isBefore(start)&&!date.isAfter(now)
 }
 val rows:List<List<String>> = when(category) {
  "Attendance"->listOf(listOf("Date","Class","Slot","Present / total"))+registers.values.filter{inPeriod(it.date)}.sortedByDescending{parseSchoolRecordDate(it.date)}.map{listOf(it.date,"${it.classGrade}-${it.division}",it.sessionSlot,"${it.presentCount+it.lateCount+it.excusedCount} / ${it.totalStudents}")}
  "Results"->listOf(listOf("Student","Class","Term","Score","Status"))+cards.map{listOf(it.studentName,"${it.classGrade}-${it.division}",it.term,"${it.totalObtained} / ${it.totalMax}",if(it.published)"Published"else"Draft")}
  "Fees"->listOf(listOf("Student","Class","Billed INR","Collected INR","Due INR"))+fees.map{listOf(it.studentName,"${it.classGrade}-${it.division}",java.math.BigDecimal.valueOf(it.totalFee,2).toPlainString(),java.math.BigDecimal.valueOf(it.paidAmount,2).toPlainString(),java.math.BigDecimal.valueOf(it.pendingAmount,2).toPlainString())}
  "Admissions"->listOf(listOf("Student","Class","Admission","Date","Status"))+students.filter{inPeriod(it.admissionDate)}.map{listOf(it.name,it.fullClass,it.admissionNumber,it.admissionDate,it.status)}
  else->listOf(listOf("Staff","Department","Classes","Status"))+staff.map{listOf(it.name,it.department,it.assignedClasses.joinToString(),it.status)}
 }
 val scopeLabel=if(category in listOf("Attendance","Admissions"))period else "Loaded school session"
 val launcher=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) {uri->
  val request=pending;pending=null
  if(uri==null){busy=false;message="Export cancelled"}
  else if(request==null||repository.currentUser.value.id!=request.actor){busy=false;message="Export stopped: account changed"}
  else scope.launch {
   try {
    check(repository.currentUser.value.id==request.actor)
    val bytes=request.csv.toByteArray(Charsets.UTF_8)
    withContext(Dispatchers.IO){context.contentResolver.openOutputStream(uri,"w")?.use{it.write(bytes)} ?: error("No document writer")}
    if(repository.currentUser.value.id==request.actor){recent.add(0,SavedReport(request.name,uri,bytes.size,LocalDate.now().toString()));message="Report saved"}
   } catch(e:CancellationException){throw e}
   catch(e:Exception){message="Could not save report. Check the selected location and retry."}
   finally {busy=false}
  }
 }
 BackHandler(detail){detail=false}
 val back=LocalWorkspaceBack.current
 CompositionLocalProvider(LocalWorkspaceBack provides if(detail)({detail=false})else back) {
 val palette=principalPanelPalette(LocalPrincipalDark.current)
 Scaffold(containerColor=palette.canvas,bottomBar={Column(Modifier.padding(start=16.dp,end=16.dp,top=8.dp,bottom=114.dp)) {
  Text("$category · $scopeLabel",fontFamily=PanelFontFamily,style=MaterialTheme.typography.bodySmall,color=palette.muted)
  message?.let{Text(it,fontFamily=PanelFontFamily,style=MaterialTheme.typography.bodySmall,color=palette.muted)}
  Button(onClick={if(!busy){val name="Revenex-${category.lowercase()}-${LocalDate.now()}.csv";pending=PendingReport(actor.id,name,principalCsv(rows));busy=true;message=null;try{launcher.launch(name)}catch(e:Exception){pending=null;busy=false;message="No document picker available"}}},enabled=!busy&&rows.size>1,modifier=Modifier.fillMaxWidth().testTag("principal_export"),shape=RoundedCornerShape(14.dp)){Icon(Icons.Outlined.FileUpload,null);Spacer(Modifier.width(Spacing.sm8));Text(if(busy)"Saving…"else"Export $category",fontFamily=PanelFontFamily,fontWeight=FontWeight.SemiBold)}
 }}) {padding->
 LazyColumn(Modifier.fillMaxSize().padding(padding).background(palette.canvas).testTag("principal_reports"),contentPadding=PaddingValues(bottom=16.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
  item {
   PanelParabolicBand(
    overline="PRINCIPAL · REPORTS",
    title=if(detail)category else "Export center.",
    tone=PanelUrgencyTone.MINT_CLEAR,
    palette=palette
   ) { _, muted ->
    Text(if(detail)"$scopeLabel · ${rows.size-1} records" else "Generate clean CSV summaries from loaded school records.",fontFamily=PanelFontFamily,fontSize=12.5.sp,color=muted)
   }
  }
  if(!detail) {
   item {
    Row(Modifier.fillMaxWidth().padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
     listOf(Triple("Students",students.size,palette.lavenderWash to palette.onLavender),Triple("Registers",registers.size,palette.mintWash to palette.onMint),Triple("Fees",fees.size,palette.coralWash to palette.onCoral)).forEach{(lbl,cnt,colors)->
      Surface(Modifier.weight(1f),shape=RoundedCornerShape(16.dp),color=colors.first) {
       Column(Modifier.padding(vertical=10.dp,horizontal=8.dp),horizontalAlignment=androidx.compose.ui.Alignment.CenterHorizontally) {
        Text(cnt.toString(),fontFamily=PanelFontFamily,fontWeight=FontWeight.ExtraBold,fontSize=19.sp,color=colors.second)
        Text(lbl.uppercase(),fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold,fontSize=9.sp,letterSpacing=0.6.sp,color=colors.second.copy(alpha=0.78f))
       }
      }
     }
    }
   }
   item {Box(Modifier.padding(horizontal=16.dp)){PrincipalModules(listOf(PrincipalModule("Attendance",PrincipalIcons.Students,"Attendance",0),PrincipalModule("Results",PrincipalIcons.Reports,"Results",2),PrincipalModule("Fees",Icons.Outlined.CurrencyRupee,"Fees",3),PrincipalModule("Admissions",Icons.Outlined.PersonAdd,"Admissions",3),PrincipalModule("Staff",Icons.Outlined.People,"Staff",0)),{category=it;detail=true;message=null},compact=true)}}
   item {Column(Modifier.padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
    PanelSectionHeader("Recent",palette)
    if(recent.isEmpty())PanelInfoCard(palette){Row(Modifier.padding(14.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){PanelDiamondBadge(Icons.Outlined.Description,palette.mintWash,palette.onMint,size=40.dp);Column(Modifier.weight(1f)){Text("No exports yet",fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold,fontSize=14.sp,color=palette.ink);Text("Pick a category above to save a CSV summary.",fontFamily=PanelFontFamily,fontSize=12.sp,color=palette.muted)}}}
    recent.forEach {file->PanelInfoCard(palette=palette){SchoolRow(file.name,"CSV · ${file.bytes} bytes · ${file.date}",Icons.Outlined.Description,{
     try{context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(file.uri,"text/csv").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))}catch(e:Exception){message="No CSV reader installed. Open the file from your document app."}
    })}}
   }}
  } else {
   item {Column(Modifier.padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){if(category in listOf("Attendance","Admissions"))PrincipalSelect(period,listOf("All records","This week","This month"),{period=it})}}
   if(rows.size==1)item {Box(Modifier.padding(horizontal=16.dp)){EmptyStateView("No records","No authorized records match this report scope.")}}
   itemsIndexed(rows) {index,row->
    Row(Modifier.fillMaxWidth().padding(horizontal=16.dp).horizontalScroll(tableScroll).padding(vertical=Spacing.md12)) {
     row.forEach {cell->Text(cell,Modifier.width(PrincipalLayout.reportColumn).padding(end=Spacing.sm8),fontFamily=PanelFontFamily,style=MaterialTheme.typography.bodyMedium,fontWeight=if(index==0)FontWeight.Bold else FontWeight.Normal)}
    }
    HorizontalDivider(color=palette.hairline)
   }
  }
 }
 }
 }
}
