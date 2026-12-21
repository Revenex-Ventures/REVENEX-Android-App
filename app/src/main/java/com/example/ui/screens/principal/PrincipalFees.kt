package com.example.ui.screens.principal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.example.data.datasource.DataMode
import com.example.data.repository.ErpDataRepository
import com.example.ui.components.*
import com.example.ui.theme.*
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

internal fun principalMoney(paise:Long):String=NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN")).apply{minimumFractionDigits=0;maximumFractionDigits=2}.format(BigDecimal.valueOf(paise,2))
@Composable fun PrincipalFees(repository:ErpDataRepository,receipt:(String)->Unit) {
 val principalDark=LocalPrincipalDark.current
 val invoices by repository.invoices.collectAsState();val fees by repository.feeRecords.collectAsState()
 val actor by repository.currentUser.collectAsState();val mode by repository.dataMode.collectAsState()
 var cohort by rememberSaveable(actor.id){mutableStateOf("All classes")};var tab by rememberSaveable(actor.id){mutableIntStateOf(0)}
 var selected by rememberSaveable(actor.id){mutableStateOf<String?>(null)}
 val visible=invoices.filter{cohort=="All classes"||it.cohort==cohort}
 val dues=visible.filter{it.pendingAmount>0}
 val history=fees.filter{f->visible.any{it.id==f.id}}.flatMap{f->f.transactions.map{f to it}}.distinctBy{it.second.transactionId}
 val palette=principalPanelPalette(principalDark)
 val paidSum=visible.sumOf{it.paidAmount};val dueSum=dues.sumOf{it.pendingAmount}
 val billed=paidSum+dueSum
 val collectedPct=if(billed>0L)((paidSum*100.0)/billed).toInt().coerceIn(0,100)else 0
 LazyColumn(Modifier.fillMaxSize().background(palette.canvas).testTag("principal_fees"),contentPadding=PaddingValues(bottom=116.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
  item {
   PanelParabolicBand(
    overline="PRINCIPAL · FEES",
    title="School ledger.",
    tone=PanelUrgencyTone.CORAL_URGENT,
    palette=palette
   ) { ink, muted ->
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
     PanelMiniRing(
      percent=collectedPct,
      label="Collected",
      ink=ink,
      muted=muted,
      trackColor=if(principalDark)Color.White.copy(alpha=0.14f) else Color.White.copy(alpha=0.52f),
      fillColor=if(principalDark)Color(0xFFFF9A7E) else Color(0xFF7B210B),
      isEmpty=billed==0L
     )
     Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)) {
      Column {
       Text("OUTSTANDING",fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold,fontSize=9.sp,letterSpacing=0.7.sp,color=muted)
       Text(principalMoney(dueSum),fontFamily=PanelFontFamily,fontWeight=FontWeight.ExtraBold,fontSize=24.sp,color=ink,maxLines=1)
       Text("Collected ${principalMoney(paidSum)}",fontFamily=PanelFontFamily,fontSize=11.5.sp,color=muted,maxLines=1)
      }
      Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
       PanelBandCounterPill("Dues",dues.size.toString(),tab==0,ink,muted,principalDark,Modifier.weight(1f)){tab=0}
       PanelBandCounterPill("Receipts",history.size.toString(),tab==1,ink,muted,principalDark,Modifier.weight(1f)){tab=1}
      }
     }
    }
   }
  }
  item {Box(Modifier.padding(horizontal=16.dp)){PrincipalSelect(cohort,listOf("All classes")+invoices.map{it.cohort}.distinct().sorted(),{cohort=it})}}
  if(tab==0) {
   if(dues.isEmpty())item {Box(Modifier.padding(horizontal=16.dp)){EmptyStateView("No dues","No outstanding invoices match this class.")}}
   items(dues,key={it.id}) {invoice->Box(Modifier.padding(horizontal=16.dp)){PrincipalRecordRow(invoice.studentName,invoice.cohort,{selected=invoice.id},Modifier.testTag("principal_invoice_${invoice.id}")){Text(principalMoney(invoice.pendingAmount),fontFamily=PanelFontFamily,style=MaterialTheme.typography.labelLarge,fontWeight=FontWeight.ExtraBold,color=palette.onCoral)}}}
  } else {
   if(history.isEmpty())item {Box(Modifier.padding(horizontal=16.dp)){EmptyStateView("No receipts","Receipts appear after a confirmed payment is recorded.")}}
   items(history,key={it.second.transactionId}) {(fee,tx)->Box(Modifier.padding(horizontal=16.dp)){PrincipalRecordRow(fee.studentName,"${tx.date} · ${tx.receiptNo}",{selected=fee.id}){Text(principalMoney(tx.amount),fontFamily=PanelFontFamily,style=MaterialTheme.typography.labelMedium,fontWeight=FontWeight.Bold,color=palette.onMint)}}}
  }
  item {Text(if(mode==DataMode.DEMO)"Local Demo ledger · sample payments" else "Loaded school session · Razorpay TEST payments",Modifier.padding(horizontal=16.dp),fontFamily=PanelFontFamily,style=MaterialTheme.typography.bodySmall,color=palette.muted)}
 }
 invoices.firstOrNull{it.id==selected}?.let {invoice->
  val record=fees.firstOrNull{it.id==invoice.id}
  AlertDialog(onDismissRequest={selected=null},title={Text("Invoice")},text={Column(Modifier.heightIn(max=PrincipalLayout.historyHeight).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(Spacing.sm8)) {
   Text(invoice.studentName,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
   SchoolDetailRow("Class",invoice.cohort);SchoolDetailRow("Invoice",invoice.invoiceNumber);SchoolDetailRow("Due date",invoice.dueDate)
   record?.let{SchoolDetailRow("Tuition",principalMoney(it.tuitionFee));SchoolDetailRow("Exams",principalMoney(it.examFee));SchoolDetailRow("Transport",principalMoney(it.transportFee));SchoolDetailRow("Lab / library",principalMoney(it.labLibraryFee));SchoolDetailRow("Scholarship",principalMoney(it.discountScholarship))}
   HorizontalDivider();SchoolDetailRow("Total",principalMoney(invoice.totalAmount));SchoolDetailRow("Collected",principalMoney(invoice.paidAmount));SchoolDetailRow("Outstanding",principalMoney(invoice.pendingAmount));StatusBadge(invoice.status.label)
   Text(invoice.description,style=MaterialTheme.typography.bodySmall)
   record?.transactions?.forEach{tx->HorizontalDivider();SchoolDetailRow(tx.receiptNo,principalMoney(tx.amount));Text("${tx.date} · ${tx.status}",style=MaterialTheme.typography.bodySmall)}
   if(mode==DataMode.SUPABASE_DEMO)TextButton(onClick={selected=null;receipt(invoice.id)}){Text("Check payment / receipt")}
   Text("Payment is made from the student's or guardian's account.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  }},confirmButton={TextButton(onClick={selected=null}){Text("Done")}})
 }
}
