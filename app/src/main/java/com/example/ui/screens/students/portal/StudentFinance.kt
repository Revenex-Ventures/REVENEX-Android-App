package com.example.ui.screens.students.portal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.datasource.DataMode
import com.example.data.repository.ErpDataRepository
import com.example.ui.components.*
import com.example.ui.navigation.Screen
import com.example.ui.theme.*
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

internal fun studentMoney(paise: Long): String {
  val prefix = if (paise < 0) "-₹" else "₹"
  val absPaise = if (paise == Long.MIN_VALUE) Long.MAX_VALUE else kotlin.math.abs(paise)
  return prefix + NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN")).apply {
    maximumFractionDigits = 2
  }.format(BigDecimal.valueOf(absPaise, 2))
}

@Composable fun StudentFees(repository: ErpDataRepository, navigate: (String) -> Unit) {
  val dark = LocalStudentDark.current
  val palette = panelPalette(dark)
  val student = ownStudent(repository)
  val invoices by repository.invoices.collectAsState()
  val own = invoices.filter { student != null && it.studentId == student.id }
  var tab by rememberSaveable { mutableIntStateOf(0) }
  val pendingList = own.filter { it.pendingAmount > 0 }
  val paidList = own.filter { it.pendingAmount == 0L }
  val visible = if (tab == 0) pendingList else paidList

  val total = own.sumOf { it.totalAmount }
  val paid = own.sumOf { it.paidAmount }
  val due = own.sumOf { it.pendingAmount }
  val paidPct = if (total > 0L) ((paid * 100L) / total).toInt().coerceIn(0, 100) else 100
  val firstDue = pendingList.firstOrNull()
  val tone = if (due > 0L) PanelUrgencyTone.CORAL_URGENT else PanelUrgencyTone.MINT_CLEAR

  LazyColumn(
    Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .testTag("student_fees"),
    contentPadding = PaddingValues(bottom = 116.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      PanelParabolicBand(
        overline = "Fee account",
        title = if (due > 0L) "Your dues." else "All clear.",
        tone = tone,
        palette = palette
      ) { ink, muted ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              studentMoney(due),
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 28.sp,
              lineHeight = 32.sp,
              letterSpacing = (-0.8).sp,
              color = ink
            )
            Text(
              firstDue?.let { "${it.title} · Due ${it.dueDate}" } ?: "No outstanding invoices",
              fontFamily = PanelFontFamily,
              fontSize = 12.sp,
              color = muted,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
            if (firstDue != null) {
              Surface(
                onClick = { navigate(Screen.StudentInvoice.createRoute(firstDue.id)) },
                shape = CircleShape,
                color = if (dark) Color(0xFFF6EFE6) else Color(0xFF17161A)
              ) {
                Text(
                  "View invoice",
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 12.sp,
                  color = if (dark) Color(0xFF17161A) else Color.White
                )
              }
            }
          }
          PanelMiniRing(
            percent = paidPct,
            label = "Paid",
            ink = ink,
            muted = muted,
            trackColor = ink.copy(alpha = 0.16f),
            fillColor = ink,
            showDashWhenEmpty = true,
            isEmpty = total == 0L
          )
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          PanelBandCounterPill("Pending", pendingList.size.toString(), tab == 0, ink, muted, dark, Modifier.weight(1f)) { tab = 0 }
          PanelBandCounterPill("Paid", paidList.size.toString(), tab == 1, ink, muted, dark, Modifier.weight(1f)) { tab = 1 }
        }
      }
    }

    if (own.isNotEmpty()) {
      item {
        PanelInfoCard(palette, Modifier.padding(horizontal = 16.dp)) {
          Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text("ACADEMIC ACCOUNT", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.5.sp, letterSpacing = 0.8.sp, color = palette.muted)
              Text("$paidPct% paid", fontFamily = PanelFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = palette.ink)
            }
            Box(Modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(palette.hairline)) {
              Box(
                Modifier
                  .fillMaxWidth((paidPct / 100f).coerceIn(0f, 1f))
                  .fillMaxHeight()
                  .clip(CircleShape)
                  .background(if (due > 0L) palette.coral else palette.mint)
              )
            }
            StudentAmount("Total invoiced", total)
            StudentAmount("Already paid", paid)
            StudentAmount("Remaining", due)
          }
        }
      }
    }

    if (visible.isEmpty()) {
      item {
        Box(Modifier.padding(horizontal = 16.dp)) {
          EmptyStateView(
            if (tab == 0) "No outstanding invoices" else "No paid invoices",
            "Invoices available to your account appear here."
          )
        }
      }
    }

    items(visible, key = { it.id }) { invoice ->
      val isPending = tab == 0
      Surface(
        onClick = { navigate(Screen.StudentInvoice.createRoute(invoice.id)) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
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
            icon = if (isPending) StudentIcons.Wallet else Icons.Outlined.CheckCircle,
            wash = if (isPending) palette.coralWash else palette.mintWash,
            tint = if (isPending) palette.onCoral else palette.onMint
          )
          Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              invoice.title,
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 15.sp,
              color = palette.ink,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              "Due ${invoice.dueDate} · ${invoice.invoiceNumber}",
              fontFamily = PanelFontFamily,
              fontSize = 12.sp,
              color = palette.muted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
          Text(
            studentMoney(if (isPending) invoice.pendingAmount else invoice.paidAmount),
            fontFamily = PanelFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp,
            color = palette.ink
          )
        }
      }
    }
  }
}

@Composable fun StudentInvoice(
  repository: ErpDataRepository,
  id: String,
  pay: (String, String, Long) -> Unit,
  check: (String) -> Unit
) {
  val dark = LocalStudentDark.current
  val palette = panelPalette(dark)
  val student = ownStudent(repository)
  val invoices by repository.invoices.collectAsState()
  val fees by repository.feeRecords.collectAsState()
  val mode by repository.dataMode.collectAsState()
  val invoice = invoices.firstOrNull { it.id == id && student != null && it.studentId == student.id }
  if (invoice == null) {
    EmptyStateView("Invoice unavailable", "This invoice is not available to your signed-in student account.")
    return
  }
  val fee = fees.firstOrNull {
    student != null && it.id == id && it.studentId == student.id && it.schoolId == student.schoolId && it.sessionId == student.sessionId
  }
  val transactions = fees.filter {
    student != null && it.id == id && it.studentId == student.id && it.schoolId == student.schoolId && it.sessionId == student.sessionId
  }.flatMap { it.transactions }.filter {
    it.status.equals("SUCCESS", true) || it.status.equals("CAPTURED", true) || it.status.equals("REFUNDED", true)
  }

  LazyColumn(
    Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .testTag("student_invoice"),
    contentPadding = PaddingValues(bottom = 116.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      PanelParabolicBand(
        overline = "Invoice ${invoice.invoiceNumber}",
        title = invoice.title,
        tone = if (invoice.pendingAmount > 0L) PanelUrgencyTone.CORAL_URGENT else PanelUrgencyTone.MINT_CLEAR,
        palette = palette
      ) { ink, muted ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Surface(shape = CircleShape, color = ink.copy(alpha = 0.14f)) {
            Text(
              if (mode == DataMode.SUPABASE_DEMO) "Test mode" else "Local sample",
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 10.5.sp,
              color = ink
            )
          }
          Surface(shape = CircleShape, color = ink) {
            Text(
              if (invoice.pendingAmount > 0L) "Unpaid" else "Paid",
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 10.5.sp,
              color = if (dark) Color(0xFF17161A) else Color.White
            )
          }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text("AMOUNT DUE", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.5.sp, letterSpacing = 0.8.sp, color = muted)
          Text(
            studentMoney(invoice.pendingAmount),
            fontFamily = PanelFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 30.sp,
            letterSpacing = (-0.8).sp,
            color = ink
          )
          Text("Due ${invoice.dueDate}", fontFamily = PanelFontFamily, fontSize = 12.sp, color = muted)
        }
      }
    }

    item {
      PanelInfoCard(palette, Modifier.padding(horizontal = 16.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("BREAKDOWN", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.5.sp, letterSpacing = 0.8.sp, color = palette.muted)
          fee?.let { record ->
            listOf(
              "Tuition" to record.tuitionFee,
              "Examinations" to record.examFee,
              "Transport" to record.transportFee,
              "Lab / library" to record.labLibraryFee,
              "Scholarship / discount" to -record.discountScholarship
            ).filter { it.second != 0L }.forEach { StudentAmount(it.first, it.second) }
            HorizontalDivider(color = palette.hairline)
          }
          StudentAmount("Invoice total", invoice.totalAmount)
          StudentAmount("Paid", invoice.paidAmount)
          HorizontalDivider(color = palette.hairline)
          StudentAmount("Balance", invoice.pendingAmount)
          if (invoice.description.isNotBlank()) {
            Text(invoice.description, fontFamily = PanelFontFamily, fontSize = 12.sp, color = palette.muted)
          }
          if (invoice.pendingAmount > 0L) {
            Button(
              onClick = { pay(invoice.id, invoice.studentName, invoice.pendingAmount) },
              modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
              shape = RoundedCornerShape(14.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = if (dark) PanelColors.Yellow else Color(0xFF17161A),
                contentColor = if (dark) Color(0xFF17161A) else Color.White
              )
            ) {
              Text(
                if (mode == DataMode.SUPABASE_DEMO) "Pay ${studentMoney(invoice.pendingAmount)}" else "Sign in to pay",
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Bold
              )
            }
          }
          if (mode == DataMode.SUPABASE_DEMO) {
            OutlinedButton(
              colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.ink),
              border = BorderStroke(1.dp, palette.hairline),
              shape = RoundedCornerShape(14.dp),
              onClick = { check(id) },
              modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp)
            ) { Text("Check payment status", fontFamily = PanelFontFamily, fontWeight = FontWeight.SemiBold) }
          }
          Text(
            if (mode == DataMode.SUPABASE_DEMO) "Razorpay TEST checkout. A receipt appears only after server verification."
            else "Sample invoice. Cloud sign-in is required for test checkout.",
            fontFamily = PanelFontFamily,
            fontSize = 11.5.sp,
            color = palette.muted
          )
        }
      }
    }

    item {
      Box(Modifier.padding(horizontal = 16.dp)) {
        PanelSectionHeader("Payment history", palette)
      }
    }

    if (transactions.isEmpty()) {
      item {
        Box(Modifier.padding(horizontal = 16.dp)) {
          Text(
            "No payment receipt recorded for this invoice.",
            fontFamily = PanelFontFamily,
            fontSize = 13.sp,
            color = palette.muted
          )
        }
      }
    }

    items(transactions) { transaction ->
      Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(18.dp),
        color = palette.card,
        border = BorderStroke(1.dp, palette.hairline)
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          PanelDiamondBadge(Icons.Outlined.ReceiptLong, palette.mintWash, palette.onMint, size = 40.dp)
          Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(studentMoney(transaction.amount), fontFamily = PanelFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = palette.ink)
            Text("${transaction.date} · ${transaction.status}", fontFamily = PanelFontFamily, fontSize = 12.sp, color = palette.muted)
            Text("Receipt ${transaction.receiptNo.ifBlank { "not available" }} · ${transaction.method}", fontFamily = PanelFontFamily, fontSize = 11.5.sp, color = palette.muted)
          }
        }
      }
    }
  }
}

@Composable private fun StudentAmount(label: String, paise: Long) {
  val palette = panelPalette(LocalStudentDark.current)
  Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Text(label, Modifier.weight(1f), fontFamily = PanelFontFamily, fontSize = 13.5.sp, color = palette.muted)
    Text(studentMoney(paise), fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.ink)
  }
}
