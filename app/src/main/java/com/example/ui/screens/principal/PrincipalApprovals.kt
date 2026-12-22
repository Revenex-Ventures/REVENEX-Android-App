package com.example.ui.screens.principal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.*
import com.example.data.repository.ErpDataRepository
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.*

@Composable fun PrincipalApprovals(repository:ErpDataRepository,open:(String)->Unit) {
 val principalDark=LocalPrincipalDark.current
 val requests by repository.leaveRequests.collectAsState();val actor by repository.currentUser.collectAsState()
 var tab by rememberSaveable(actor.id){mutableIntStateOf(0)}
 val pending=requests.filter{it.status==LeaveStatus.PENDING};val reviewed=requests.filter{it.status!=LeaveStatus.PENDING}
 val rows=if(tab==0)pending else reviewed
 val palette=principalPanelPalette(principalDark)
 LazyColumn(Modifier.fillMaxSize().background(palette.canvas).testTag("principal_approvals"),contentPadding=PaddingValues(bottom=116.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
  item {
   PanelParabolicBand(
    overline="PRINCIPAL · APPROVALS",
    title="Leave requests.",
    tone=PanelUrgencyTone.YELLOW_PENDING,
    palette=palette
   ) { ink, muted ->
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
     PanelBandCounterPill("Pending",pending.size.toString(),tab==0,ink,muted,principalDark,Modifier.weight(1f)){tab=0}
     PanelBandCounterPill("Reviewed",reviewed.size.toString(),tab==1,ink,muted,principalDark,Modifier.weight(1f)){tab=1}
    }
   }
  }
  if(rows.isEmpty())item {Box(Modifier.padding(horizontal=16.dp)){EmptyStateView("No requests","No leave requests in this view. Admission and fee-concession approvals are not configured.")}}
  items(rows,key={it.id}){request->
   val isPending=request.status==LeaveStatus.PENDING
   val isApproved=request.status==LeaveStatus.APPROVED
   val badgeWash=when{isPending->palette.yellowWash;isApproved->palette.mintWash;else->palette.coralWash}
   val badgeTint=when{isPending->palette.onYellow;isApproved->palette.onMint;else->palette.onCoral}
   androidx.compose.material3.Surface(
    onClick={open(request.id)},
    modifier=Modifier.fillMaxWidth().padding(horizontal=16.dp).testTag("principal_approval_${request.id}"),
    shape=androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
    color=palette.card,
    border=androidx.compose.foundation.BorderStroke(1.dp,palette.hairline)
   ) {
    Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
     Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
      PanelDiamondBadge(
       icon=when{isPending->Icons.Outlined.EventNote;isApproved->Icons.Outlined.CheckCircle;else->Icons.Outlined.Cancel},
       wash=badgeWash,
       tint=badgeTint
      )
      Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
       Text(request.leaveType.uppercase(),fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold,fontSize=androidx.compose.ui.unit.TextUnit(9.5f,androidx.compose.ui.unit.TextUnitType.Sp),letterSpacing=androidx.compose.ui.unit.TextUnit(0.8f,androidx.compose.ui.unit.TextUnitType.Sp),color=badgeTint)
       Text(request.applicantName,fontFamily=PanelFontFamily,fontWeight=FontWeight.ExtraBold,fontSize=androidx.compose.ui.unit.TextUnit(16f,androidx.compose.ui.unit.TextUnitType.Sp),color=palette.ink)
       Text("${request.classOrDept} · ${request.startDate}",fontFamily=PanelFontFamily,fontSize=androidx.compose.ui.unit.TextUnit(12f,androidx.compose.ui.unit.TextUnitType.Sp),color=palette.muted)
      }
      if(isPending) {
       androidx.compose.material3.Surface(shape=androidx.compose.foundation.shape.CircleShape,color=if(principalDark)PanelColors.Yellow else androidx.compose.ui.graphics.Color(0xFF17161A)) {
        Text("Review",Modifier.padding(horizontal=13.dp,vertical=6.dp),fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold,fontSize=androidx.compose.ui.unit.TextUnit(11.5f,androidx.compose.ui.unit.TextUnitType.Sp),color=if(principalDark)androidx.compose.ui.graphics.Color(0xFF17161A) else androidx.compose.ui.graphics.Color.White)
       }
      } else {
       StatusBadge(request.status.label)
      }
     }
     if(request.reason.isNotBlank()) {
      Text(request.reason,fontFamily=PanelFontFamily,fontSize=androidx.compose.ui.unit.TextUnit(12.5f,androidx.compose.ui.unit.TextUnitType.Sp),color=palette.muted,maxLines=2)
     }
    }
   }
  }
 }
}

@Composable fun PrincipalApprovalDetail(repository:ErpDataRepository,id:String) {
 val principalDark=LocalPrincipalDark.current
 val requests by repository.leaveRequests.collectAsState();val actor by repository.currentUser.collectAsState()
 val request=requests.firstOrNull{it.id==id&&it.schoolId==actor.schoolId}
 var comment by rememberSaveable(actor.id,id){mutableStateOf("")}
 var confirming by remember(actor.id,id){mutableStateOf<LeaveStatus?>(null)}
 var busy by remember(actor.id,id){mutableStateOf(false)};var message by remember(actor.id,id){mutableStateOf<String?>(null)}
 val scope=rememberCoroutineScope()
 val allowed=actor.role==UserRole.PRINCIPAL&&request?.status==LeaveStatus.PENDING
 if(request==null){Column(Modifier.padding(Spacing.screenPadding)){PrincipalPageHeader("Request");EmptyStateView("Request unavailable","Reload the school account or return to approvals.")};return}
 Scaffold(containerColor=MaterialTheme.colorScheme.background,bottomBar={if(allowed)Row(Modifier.fillMaxWidth().padding(Spacing.screenPadding),horizontalArrangement=Arrangement.spacedBy(Spacing.sm8)) {
  Button(onClick={if(!busy)confirming=LeaveStatus.APPROVED},enabled=!busy&&comment.length<=1000,modifier=Modifier.weight(1f).testTag("principal_approve"),shape=androidx.compose.foundation.shape.RoundedCornerShape(Radius.xs)){Text(if(busy)"Saving…"else"Approve")}
  OutlinedButton(onClick={if(!busy)confirming=LeaveStatus.REJECTED},enabled=!busy&&comment.length<=1000,modifier=Modifier.weight(1f),shape=androidx.compose.foundation.shape.RoundedCornerShape(Radius.xs)){Text("Decline")}
 }}) {padding->
 LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("principal_approval_detail"),contentPadding=PaddingValues(if(principalDark)Spacing.xl20 else Spacing.screenPadding),verticalArrangement=Arrangement.spacedBy(Spacing.md12)) {
  item {PrincipalPageHeader("Leave request"){StatusBadge(request.status.label)}}
  if(principalDark)item {PrincipalSummary("Applicant",request.applicantName,request.classOrDept,Icons.Outlined.Person,PrincipalColors.mint,PrincipalColors.mintInk)}
  if(!principalDark)item {Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(Spacing.md12)){Avatar(request.applicantName,size=PrincipalLayout.listAvatar,background=PrincipalColors.blue,textColor=PrincipalColors.blueInk);Column{Text(request.applicantName,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold);Text(request.classOrDept,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}}}
  item {SchoolDetailRow("Dates","${request.startDate} – ${request.endDate}");SchoolDetailRow("Duration","${request.daysCount} days");SchoolDetailRow("Type",request.leaveType);SchoolDetailRow("Reason",request.reason);SchoolDetailRow("Applied",request.appliedDate)}
  if(request.approverRemark.isNotBlank())item {SchoolDetailRow("Decision comment",request.approverRemark)}
  if(allowed)item {HorizontalDivider();OutlinedTextField(comment,{comment=it},Modifier.fillMaxWidth().testTag("principal_approval_comment"),enabled=!busy,label={Text("Comment (optional)")},minLines=2,isError=comment.length>1000,supportingText={Text("${comment.length}/1000 · Applicant receives an in-app update after confirmation.")})}
  message?.let{item{Text(it,color=if(allowed)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.testTag("principal_decision_feedback"))}}
 }
 }
 confirming?.let {status->AlertDialog(onDismissRequest={if(!busy)confirming=null},title={Text(if(status==LeaveStatus.APPROVED)"Approve leave?"else"Decline leave?")},text={Text("Confirm the decision for ${request.applicantName}. A confirmed decision cannot be overwritten here.")},confirmButton={TextButton(enabled=!busy,onClick={
  if(!busy){confirming=null;busy=true;message=null
   val actorId=actor.id;val remark=comment.trim()
   scope.launch{try{
    check(repository.currentUser.value.id==actorId)
    check(repository.leaveRequests.value.firstOrNull{it.id==id}?.status==LeaveStatus.PENDING)
    repository.decideLeaveConfirmed(id,status,remark)
    message="Decision confirmed"
   }catch(e:CancellationException){throw e}catch(e:Exception){message="Decision not confirmed. Reload the request and check your school access before retrying."}finally{busy=false}}
  }
 }){Text("Confirm")}},dismissButton={TextButton(onClick={confirming=null}){Text("Cancel")}})}
}
