package com.example.ui.screens.students.portal

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.data.repository.ErpDataRepository
import com.example.ui.components.*
import com.example.ui.navigation.Screen
import com.example.ui.screens.operations.WorkspaceDirectory
import com.example.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Presentation scope; the backend remains responsible for recipient authorization. */
internal fun studentInboxEntries(actor: UserProfile, entries: List<ErpNotification>) =
  entries.filter {
    actor.role == UserRole.STUDENT &&
      it.schoolId == actor.schoolId &&
      (it.targetRole == null || it.targetRole == UserRole.STUDENT)
  }

@Composable fun StudentInbox(repository: ErpDataRepository, navigate: (String) -> Unit) {
  val dark = LocalStudentDark.current
  val palette = panelPalette(dark)
  val actor by repository.currentUser.collectAsState()
  val all by repository.notifications.collectAsState()
  val student = ownStudent(repository)
  var tab by rememberSaveable { mutableIntStateOf(0) }
  var busy by remember { mutableStateOf(false) }
  var error by remember { mutableStateOf("") }
  val scope = rememberCoroutineScope()

  val scoped = studentInboxEntries(actor, all)
  val unreadCount = scoped.count { !it.isRead }
  val visible = scoped.filter { tab == 0 || !it.isRead }
  val recent = visible.filter { it.timestamp.contains("min", true) || it.timestamp.contains("hour", true) || it.timestamp.contains("just", true) || it.timestamp.contains("today", true) }
  val earlier = visible.filterNot { it in recent }
  val back = LocalWorkspaceBack.current

  @Composable fun InboxRow(notification: ErpNotification) {
    val unread = !notification.isRead
    val wash: Color
    val tint: Color
    val icon: androidx.compose.ui.graphics.vector.ImageVector
    val label: String
    when (notification.category) {
      NotificationCategory.FEES -> {
        wash = palette.coralWash; tint = palette.onCoral; icon = StudentIcons.Wallet; label = "FEES"
      }
      NotificationCategory.ATTENDANCE -> {
        wash = palette.mintWash; tint = palette.onMint; icon = StudentIcons.Calendar; label = "ATTENDANCE"
      }
      NotificationCategory.EXAMS -> {
        wash = palette.lavenderWash; tint = palette.onLavender; icon = StudentIcons.Results; label = "EXAMS"
      }
      NotificationCategory.HOMEWORK -> {
        wash = palette.yellowWash; tint = palette.onYellow; icon = StudentIcons.Clipboard; label = "HOMEWORK"
      }
      else -> when {
        notification.title.contains("PTM", true) || notification.title.contains("Meeting", true) -> {
          wash = palette.lavenderWash; tint = palette.onLavender; icon = Icons.Outlined.Event; label = "MEETING"
        }
        notification.title.contains("Leave", true) -> {
          wash = palette.mintWash; tint = palette.onMint; icon = Icons.Outlined.CheckCircle; label = "LEAVE"
        }
        else -> {
          wash = palette.yellowWash; tint = palette.onYellow; icon = Icons.Outlined.Campaign; label = "NOTICE"
        }
      }
    }

    Surface(
      onClick = {
        if (!busy) {
          busy = true; error = ""
          scope.launch {
            try {
              if (!notification.isRead) repository.readNotificationConfirmed(notification.id)
              val id = notification.actionableId
              val destination = when (notification.category) {
                NotificationCategory.HOMEWORK -> if (repository.assignments.value.any {
                    it.id == id && student != null && it.schoolId == student.schoolId &&
                      it.sessionId == student.sessionId && it.classGrade == student.classGrade &&
                      it.division == student.division
                  }
                ) Screen.StudentAssignment.createRoute(id) else Screen.Homework.route
                NotificationCategory.FEES -> if (repository.invoices.value.any {
                    it.id == id && student != null && it.studentId == student.id
                  }
                ) Screen.StudentInvoice.createRoute(id) else Screen.Fees.route
                NotificationCategory.ATTENDANCE -> Screen.Attendance.route
                NotificationCategory.EXAMS -> Screen.ReportCard.route
                else -> if (repository.notices.value.any { it.id == id && it.schoolId == actor.schoolId }) {
                  Screen.StudentNotice.createRoute(id)
                } else Screen.Notices.route
              }
              navigate(destination)
            } catch (cancelled: CancellationException) {
              throw cancelled
            } catch (_: Exception) {
              error = "Could not confirm read status. Tap the update to retry."
            } finally {
              busy = false
            }
          }
        }
      },
      enabled = !busy,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
        .semantics { stateDescription = if (notification.isRead) "Read" else "Unread" },
      shape = RoundedCornerShape(18.dp),
      color = palette.card,
      border = BorderStroke(
        width = if (unread) 1.25.dp else 1.dp,
        color = if (unread) tint.copy(alpha = if (dark) 0.55f else 0.35f) else palette.hairline
      )
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Slim semantic accent pill on unread rows (avoids clipping rounded corners)
        if (unread) {
          Box(
            Modifier
              .padding(start = 6.dp, top = 14.dp, bottom = 14.dp)
              .width(3.5.dp)
              .fillMaxHeight()
              .background(if (dark) PanelColors.Yellow else tint, CircleShape)
          )
        }
        Row(
          modifier = Modifier
            .weight(1f)
            .padding(start = if (unread) 10.dp else 14.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
          verticalAlignment = Alignment.Top,
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Surface(shape = RoundedCornerShape(13.dp), color = wash) {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
              Icon(icon, contentDescription = null, modifier = Modifier.size(19.dp), tint = tint)
            }
          }
          Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  label,
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 9.5.sp,
                  letterSpacing = 0.8.sp,
                  color = if (unread) (if (dark) PanelColors.Yellow else tint) else palette.muted
                )
                if (unread) {
                  Box(
                    Modifier
                      .size(6.dp)
                      .background(if (dark) PanelColors.Yellow else tint, CircleShape)
                  )
                }
              }
              Text(
                formatNotificationTimestamp(notification.timestamp),
                fontFamily = PanelFontFamily,
                fontWeight = if (unread) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 11.sp,
                color = palette.mutedSoft
              )
            }
            Text(
              notification.title,
              fontFamily = PanelFontFamily,
              fontWeight = if (unread) FontWeight.ExtraBold else FontWeight.Bold,
              fontSize = 15.sp,
              lineHeight = 19.sp,
              color = palette.ink,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              notification.message,
              fontFamily = PanelFontFamily,
              fontSize = 12.5.sp,
              lineHeight = 17.5.sp,
              color = palette.muted,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }
    }
  }

  LazyColumn(
    Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .testTag("student_inbox"),
    contentPadding = PaddingValues(top = 12.dp, bottom = 116.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    // Clean, editorial top header (no oversized curved banner)
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        if (back != null) {
          Surface(
            onClick = back,
            shape = RoundedCornerShape(12.dp),
            color = palette.card,
            border = BorderStroke(1.dp, palette.hairline),
            modifier = Modifier.size(40.dp)
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", Modifier.size(19.dp), tint = palette.ink)
            }
          }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              "Inbox",
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 24.sp,
              letterSpacing = (-0.5).sp,
              color = palette.ink
            )
            if (unreadCount > 0) {
              Surface(
                shape = CircleShape,
                color = if (dark) PanelColors.Yellow else palette.lavenderWash
              ) {
                Text(
                  "$unreadCount new",
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp),
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 10.5.sp,
                  color = if (dark) Color(0xFF17161A) else palette.onLavender
                )
              }
            }
          }
        }
        Surface(
          enabled = !busy && unreadCount > 0,
          onClick = {
            if (!busy && unreadCount > 0) {
              busy = true; error = ""
              scope.launch {
                try {
                  repository.readAllNotificationsConfirmed()
                } catch (cancelled: CancellationException) {
                  throw cancelled
                } catch (_: Exception) {
                  error = "Read status could not be saved. Please try again."
                } finally {
                  busy = false
                }
              }
            }
          },
          shape = CircleShape,
          color = if (unreadCount > 0) palette.card else Color.Transparent,
          border = if (unreadCount > 0) BorderStroke(1.dp, palette.hairline) else null
        ) {
          Text(
            "Mark all read",
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            fontFamily = PanelFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.5.sp,
            color = if (unreadCount > 0) palette.ink else palette.mutedSoft
          )
        }
      }
    }

    // Sleek compact filter pills
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        listOf(
          Triple("All", scoped.size, 0),
          Triple("Unread", unreadCount, 1)
        ).forEach { (label, count, idx) ->
          val active = tab == idx
          Surface(
            onClick = { tab = idx },
            modifier = Modifier.semantics {
              selected = active
              role = Role.Tab
            },
            shape = CircleShape,
            color = if (active) {
              if (dark) PanelColors.Yellow else Color(0xFF17161A)
            } else palette.card,
            border = if (active) null else BorderStroke(1.dp, palette.hairline)
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
              Text(
                label,
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp,
                color = if (active) (if (dark) Color(0xFF17161A) else Color.White) else palette.ink
              )
              Text(
                count.toString(),
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.5.sp,
                color = if (active) (if (dark) Color(0xFF3E2E00) else Color(0xFFD5CFC5)) else palette.muted
              )
            }
          }
        }
      }
    }

    if (busy) item { LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) }
    if (error.isNotBlank()) item { Text(error, Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.error) }
    if (visible.isEmpty()) {
      item {
        Box(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
          EmptyStateView(
            if (tab == 1) "All caught up" else "No updates",
            if (tab == 1) "You have no unread school notifications." else "Your school updates will appear here."
          )
        }
      }
    }

    if (recent.isNotEmpty()) {
      item {
        Text(
          "RECENT",
          modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 6.dp),
          fontFamily = PanelFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 10.sp,
          letterSpacing = 0.9.sp,
          color = palette.muted
        )
      }
      items(recent, key = { it.id }) { notification -> InboxRow(notification) }
    }

    if (earlier.isNotEmpty()) {
      item {
        Text(
          if (recent.isNotEmpty()) "EARLIER" else "UPDATES",
          modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = if (recent.isNotEmpty()) 10.dp else 6.dp),
          fontFamily = PanelFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 10.sp,
          letterSpacing = 0.9.sp,
          color = palette.muted
        )
      }
      items(earlier, key = { it.id }) { notification -> InboxRow(notification) }
    }

    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
      ) {
        Icon(Icons.Outlined.Info, null, Modifier.size(13.dp), tint = palette.mutedSoft)
        Text(
          "In-app updates only. Device push is not configured.",
          fontFamily = PanelFontFamily,
          fontSize = 11.5.sp,
          color = palette.mutedSoft
        )
      }
    }
  }
}

@Composable fun StudentNotices(repository: ErpDataRepository, navigate: (String) -> Unit, id: String? = null) {
  val dark = LocalStudentDark.current
  val palette = panelPalette(dark)
  val actor by repository.currentUser.collectAsState()
  val notices by repository.notices.collectAsState()
  val own = notices.filter { it.schoolId == actor.schoolId }

  LazyColumn(
    Modifier
      .fillMaxSize()
      .background(palette.canvas),
    contentPadding = PaddingValues(bottom = 116.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    if (id == null) {
      item {
        PanelParabolicBand(
          overline = "School",
          title = "Notices.",
          tone = PanelUrgencyTone.YELLOW_PENDING,
          palette = palette,
          trailing = {
            Surface(shape = CircleShape, color = if (dark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.65f)) {
              Text(
                if (own.size == 1) "1 notice" else "${own.size} notices",
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = if (dark) Color(0xFFFFF1C2) else Color(0xFF2B1F00)
              )
            }
          }
        )
      }
      if (own.isEmpty()) {
        item {
          Box(Modifier.padding(horizontal = 16.dp)) {
            EmptyStateView("No notices", "Published school notices appear here.")
          }
        }
      }
      items(own, key = { it.id }) { notice ->
        Surface(
          onClick = { navigate(Screen.StudentNotice.createRoute(notice.id)) },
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
            PanelDiamondBadge(Icons.Outlined.Campaign, palette.yellowWash, palette.onYellow)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text(
                "${notice.category} · ${notice.publishedDate}".uppercase(),
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp,
                letterSpacing = 0.7.sp,
                color = palette.muted
              )
              Text(
                notice.title,
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                color = palette.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
              )
            }
            Icon(Icons.Outlined.ChevronRight, null, Modifier.size(18.dp), tint = palette.mutedSoft)
          }
        }
      }
    } else {
      val notice = own.firstOrNull { it.id == id }
      if (notice == null) {
        item {
          PanelParabolicBand("School", "Notice", PanelUrgencyTone.YELLOW_PENDING, palette)
        }
        item {
          Box(Modifier.padding(horizontal = 16.dp)) {
            EmptyStateView("Notice unavailable", "This notice is not available to this account.")
          }
        }
      } else {
        item {
          PanelParabolicBand(
            overline = "${notice.category} · Published ${notice.publishedDate}",
            title = notice.title,
            tone = PanelUrgencyTone.YELLOW_PENDING,
            palette = palette
          ) { ink, muted ->
            Text(
              "By ${notice.authorName}",
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.Medium,
              fontSize = 12.5.sp,
              color = muted
            )
          }
        }
        item {
          PanelInfoCard(palette, Modifier.padding(horizontal = 16.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Text(
                notice.content,
                fontFamily = PanelFontFamily,
                fontSize = 14.5.sp,
                lineHeight = 22.sp,
                color = palette.ink
              )
              if (notice.attachmentName.isNotBlank()) {
                HorizontalDivider(color = palette.hairline)
                Text(
                  "${notice.attachmentName} · Download link not provided",
                  fontFamily = PanelFontFamily,
                  fontSize = 12.sp,
                  color = palette.muted
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable fun StudentLibrary(repository: ErpDataRepository) {
  val dark = LocalStudentDark.current
  val palette = panelPalette(dark)
  val actor by repository.currentUser.collectAsState()
  val books by repository.libraryBooks.collectAsState()
  var tab by rememberSaveable { mutableIntStateOf(1) }
  var query by rememberSaveable { mutableStateOf("") }
  var selected by rememberSaveable { mutableStateOf("") }

  val scoped = books.filter { it.schoolId == actor.schoolId }
  val visible = scoped.filter { it.title.contains(query, true) || it.author.contains(query, true) || it.category.contains(query, true) }
  val focused = scoped.firstOrNull { it.id == selected }
  BackHandler(focused != null) { selected = "" }

  LazyColumn(
    Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .testTag("student_library"),
    contentPadding = PaddingValues(bottom = 116.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    if (focused != null) {
      item {
        PanelParabolicBand(
          overline = focused.category.ifBlank { "Library" },
          title = focused.title,
          tone = PanelUrgencyTone.MINT_CLEAR,
          palette = palette,
          onBack = { selected = "" }
        ) { ink, muted ->
          Text(focused.author, fontFamily = PanelFontFamily, fontSize = 13.sp, color = muted)
          Surface(shape = CircleShape, color = ink) {
            Text(
              "${focused.availableCopies} copies available",
              modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 11.sp,
              color = if (dark) Color(0xFF17161A) else Color.White
            )
          }
        }
      }
      item {
        PanelInfoCard(palette, Modifier.padding(horizontal = 16.dp)) {
          Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            StudentField("Category", focused.category.ifBlank { "General" })
            HorizontalDivider(color = palette.hairline)
            StudentField("Shelf location", focused.shelfLocation.ifBlank { "Not specified" })
            HorizontalDivider(color = palette.hairline)
            Text(
              "Borrowing is handled at your school library desk.",
              fontFamily = PanelFontFamily,
              fontSize = 12.sp,
              color = palette.muted
            )
          }
        }
      }
      return@LazyColumn
    }

    item {
      PanelParabolicBand(
        overline = "Library",
        title = "Reading room.",
        tone = PanelUrgencyTone.MINT_CLEAR,
        palette = palette
      ) { ink, muted ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          PanelBandCounterPill("Catalog", scoped.size.toString(), tab == 1, ink, muted, dark, Modifier.weight(1f)) { tab = 1 }
          PanelBandCounterPill("Borrowed", "—", tab == 0, ink, muted, dark, Modifier.weight(1f)) { tab = 0 }
        }
        if (tab == 1) {
          OutlinedTextField(
            query,
            { query = it },
            placeholder = { Text("Search books or authors", fontFamily = PanelFontFamily) },
            leadingIcon = { Icon(Icons.Outlined.Search, null, tint = palette.muted) },
            singleLine = true,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = if (dark) palette.card else Color.White,
              unfocusedContainerColor = if (dark) palette.card else Color.White,
              focusedBorderColor = Color.Transparent,
              unfocusedBorderColor = Color.Transparent
            )
          )
        }
      }
    }

    if (tab == 0) {
      item {
        Box(Modifier.padding(horizontal = 16.dp)) {
          EmptyStateView(
            "Borrowing details unavailable",
            "Your school connection does not expose personal loans or return dates. Use Catalog to browse availability."
          )
        }
      }
    } else {
      if (visible.isEmpty()) {
        item {
          Box(Modifier.padding(horizontal = 16.dp)) {
            EmptyStateView("No books found", "Try another title or author.")
          }
        }
      }
      items(visible, key = { it.id }) { book ->
        Surface(
          onClick = { selected = book.id },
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
            PanelDiamondBadge(StudentIcons.Book, palette.mintWash, palette.onMint)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text(
                book.title,
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                "${book.author} · Shelf ${book.shelfLocation}",
                fontFamily = PanelFontFamily,
                fontSize = 12.sp,
                color = palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            Surface(shape = CircleShape, color = palette.mintWash) {
              Text(
                "${book.availableCopies} avail",
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = palette.onMint
              )
            }
          }
        }
      }
    }
  }
}

@Composable fun StudentIdentity(repository: ErpDataRepository) {
  val dark = LocalStudentDark.current
  val palette = panelPalette(dark)
  val student = ownStudent(repository)
  val assignments by repository.assignments.collectAsState()
  val reports by repository.reportCards.collectAsState()
  val notices by repository.notices.collectAsState()
  val context = LocalContext.current
  var correction by remember { mutableStateOf(false) }
  if (student == null) {
    EmptyStateView("Student link unavailable", "Ask your school to link your account.")
    return
  }
  if (correction) {
    AlertDialog(
      onDismissRequest = { correction = false },
      title = { Text("Request a correction", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold) },
      text = {
        Text(
          "Contact your school administrator to correct your student record. No request has been sent from this app.",
          fontFamily = PanelFontFamily
        )
      },
      confirmButton = {
        TextButton(
          colors = ButtonDefaults.textButtonColors(contentColor = StudentColors.actionText),
          onClick = { correction = false }
        ) { Text("Close") }
      }
    )
  }

  val ownWork = assignments.filter {
    it.schoolId == student.schoolId && it.sessionId == student.sessionId &&
      it.classGrade == student.classGrade && it.division == student.division
  }
  val workDone = ownWork.count { it.isCompletedByStudent }
  val workPct = if (ownWork.isNotEmpty()) ((workDone * 100) / ownWork.size).coerceIn(0, 100) else 0
  val published = studentPublishedReports(student, reports)
  val latestReport = published.lastOrNull()
  val resultPct = latestReport?.let {
    val max = it.scores.sumOf { s -> s.maxMarks }
    val obt = it.scores.sumOf { s -> s.obtainedMarks }
    if (max > 0) ((obt * 100) / max).coerceIn(0, 100) else 0
  }
  val ownNotices = notices.filter { it.schoolId == student.schoolId }.take(5)
  val attPct = student.attendancePercent.toInt().coerceIn(0, 100)

  val focusItems = ownWork.take(5).map { hw ->
    val tint = panelSubjectTint(hw.subject, dark)
    ProfileFocusItem(
      title = hw.title,
      pill = hw.subject,
      status = if (hw.isCompletedByStudent) "submitted" else "due ${hw.dueDate}",
      icon = studentSubjectIcon(hw.subject),
      wash = tint.wash,
      tint = if (dark) tint.edge else Color(0xFF1E1A2A),
      onClick = { correction = false }
    )
  }
  val noteItems = ownNotices.map { n ->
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

  PanelProfileScaffold(
    name = student.name,
    badgePrimary = "Student",
    badgePrimaryIcon = Icons.Outlined.School,
    badgeSecondary = "Class ${student.fullClass} · Roll ${student.rollNumber}",
    bannerStart = if (dark) Color(0xFF2B1F54) else Color(0xFF6B4EBA),
    bannerEnd = if (dark) Color(0xFF423278) else Color(0xFF9477E8),
    orbColor = if (dark) Color(0xFFC3B2FF) else Color(0xFFEBC3FF),
    accentColor = if (dark) Color(0xFF8C6CEB) else Color(0xFF7B52DE),
    onAccent = Color.White,
    palette = palette,
    focusTitle = "My Coursework",
    focusItems = focusItems,
    progressTitle = "My Progress",
    progressTag = "this session",
    rings = listOf(
      ProfileProgressRing("Attendance", attPct, "$attPct%", if (dark) Color(0xFFB39DFF) else Color(0xFF8348E0)),
      ProfileProgressRing("Homework", workPct, if (ownWork.isEmpty()) "—" else "$workPct%", if (dark) Color(0xFF8FE6B2) else Color(0xFF3CC464), isEmpty = ownWork.isEmpty()),
      ProfileProgressRing("Results", resultPct ?: 0, resultPct?.let { "$it%" } ?: "—", if (dark) Color(0xFF8CC4FF) else Color(0xFF5FA3EA), isEmpty = resultPct == null)
    ),
    notesTitle = "Notices",
    notes = noteItems,
    modifier = Modifier.testTag("student_profile"),
    onEdit = { correction = true }
  ) {
    PanelInfoCard(palette) {
      Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("STUDENT RECORD", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.5.sp, letterSpacing = 0.8.sp, color = palette.muted)
        StudentField("Student ID", student.admissionNumber)
        HorizontalDivider(color = palette.hairline)
        StudentField("Class", student.fullClass)
        HorizontalDivider(color = palette.hairline)
        StudentField("School ID", student.schoolId)
      }
    }

    PanelInfoCard(palette) {
      Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("GUARDIAN CONTACT", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.5.sp, letterSpacing = 0.8.sp, color = palette.muted)
        Text(student.parentName, fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = palette.ink)
        Text(
          student.parentPhone.takeLast(4).let { if (it.isBlank()) "Not provided" else "•••• $it" },
          fontFamily = PanelFontFamily,
          fontSize = 12.5.sp,
          color = palette.muted
        )
        if (student.parentPhone.isNotBlank()) {
          OutlinedButton(
            colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.ink),
            border = BorderStroke(1.dp, palette.hairline),
            shape = RoundedCornerShape(14.dp),
            onClick = {
              runCatching {
                context.startActivity(
                  android.content.Intent(
                    android.content.Intent.ACTION_DIAL,
                    android.net.Uri.fromParts("tel", student.parentPhone, null)
                  )
                )
              }
            }
          ) {
            Icon(Icons.Outlined.Call, null, Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Open dialer", fontFamily = PanelFontFamily, fontWeight = FontWeight.SemiBold)
          }
        }
      }
    }

    OutlinedButton(
      colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.ink),
      border = BorderStroke(1.dp, palette.hairline),
      shape = RoundedCornerShape(14.dp),
      onClick = { correction = true },
      modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    ) {
      Icon(Icons.Outlined.Edit, null, Modifier.size(16.dp))
      Spacer(Modifier.width(6.dp))
      Text("Request correction", fontFamily = PanelFontFamily, fontWeight = FontWeight.SemiBold)
    }
  }
}

@Composable private fun StudentField(label: String, value: String) {
  val palette = panelPalette(LocalStudentDark.current)
  Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Text(label, Modifier.weight(1f), fontFamily = PanelFontFamily, fontSize = 12.5.sp, color = palette.muted)
    Text(value, Modifier.weight(1.2f), fontFamily = PanelFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = palette.ink)
  }
}

@Composable fun StudentSettings(repository: ErpDataRepository, navigate: (String) -> Unit, logout: () -> Unit) {
  val dark = LocalStudentDark.current
  val palette = panelPalette(dark)
  val appearance = LocalAppearance.current ?: rememberAppearancePreference()
  val experience = LocalStudentExperience.current ?: rememberStudentExperience()
  val actor by repository.currentUser.collectAsState()
  var signOut by remember { mutableStateOf(false) }
  val student = ownStudent(repository)
  val locked by repository.isAppLockEnabled.collectAsState()
  var help by remember { mutableStateOf(false) }
  var account by remember { mutableStateOf(false) }

  if (help) AlertDialog(
    onDismissRequest = { help = false },
    title = { Text("School support", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold) },
    text = { Text("Contact your school administrator for account access, password recovery or corrections. Your verified account determines access. Use Inbox for in-app updates; device push is not configured.", fontFamily = PanelFontFamily) },
    confirmButton = { TextButton(onClick = { help = false }) { Text("Close") } }
  )
  if (account) AlertDialog(
    onDismissRequest = { account = false },
    title = { Text("School account", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(actor.name, fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold)
        Text(actor.email, fontFamily = PanelFontFamily)
        Text("School: ${actor.schoolId}", fontFamily = PanelFontFamily)
        Text("Session: ${student?.sessionId ?: "Not loaded"}", fontFamily = PanelFontFamily)
      }
    },
    confirmButton = { TextButton(onClick = { account = false }) { Text("Close") } }
  )
  if (signOut) AlertDialog(
    onDismissRequest = { signOut = false },
    title = { Text("Sign out?", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold) },
    text = { Text("Your current school session will be closed.", fontFamily = PanelFontFamily) },
    confirmButton = { TextButton(onClick = { signOut = false; repository.logout(); logout() }) { Text("Sign out") } },
    dismissButton = { TextButton(onClick = { signOut = false }) { Text("Cancel") } }
  )

  LazyColumn(
    Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .testTag("student_settings"),
    contentPadding = PaddingValues(bottom = 116.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      PanelParabolicBand(
        overline = "Preferences",
        title = "Settings.",
        tone = PanelUrgencyTone.LAVENDER_INFO,
        palette = palette
      ) { ink, muted ->
        Text(
          student?.let { "${actor.name} · Class ${it.fullClass} · Roll ${it.rollNumber}" } ?: actor.name,
          fontFamily = PanelFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 13.sp,
          color = muted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Appearance.entries.forEach { mode ->
            val active = appearance.selection == mode
            Surface(
              onClick = { appearance.select(mode) },
              modifier = Modifier.weight(1f).semantics { selected = active; role = Role.Tab },
              shape = RoundedCornerShape(14.dp),
              color = if (active) (if (dark) PanelColors.Yellow else Color(0xFF17161A)) else (if (dark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.56f))
            ) {
              Box(Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                Text(
                  mode.label,
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 12.sp,
                  color = if (active) (if (dark) Color(0xFF17161A) else Color.White) else ink
                )
              }
            }
          }
        }
      }
    }

    item {
      PanelInfoCard(palette, Modifier.padding(horizontal = 16.dp)) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
          Text("EXPERIENCE", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.5.sp, letterSpacing = 0.8.sp, color = palette.muted)
          Spacer(Modifier.height(4.dp))
          StudentToggle("Reduce motion", experience.reduced, experience::reduce)
          HorizontalDivider(color = palette.hairline)
          StudentToggle("Sounds", experience.sounds, experience::sound)
          HorizontalDivider(color = palette.hairline)
          StudentToggle("Haptics", experience.haptics, experience::haptic)
          HorizontalDivider(color = palette.hairline)
          StudentToggle("App lock", locked, repository::setAppLockEnabled)
        }
      }
    }

    item {
      Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PanelSectionHeader("Account", palette)
        PanelSettingRowCard(actor.name, Icons.Outlined.Person, palette.yellowWash, palette.onYellow, palette, value = "Student record") { navigate(Screen.StudentIdentity.route) }
        PanelSettingRowCard("Notifications", Icons.Outlined.Notifications, palette.lavenderWash, palette.onLavender, palette, value = "Your school inbox") { navigate(Screen.Notifications.route) }
        PanelSettingRowCard("Documents", StudentIcons.Document, palette.coralWash, palette.onCoral, palette, value = "Notes and shared resources") { navigate(Screen.StudyMaterial.route) }
        PanelSettingRowCard("School account", StudentIcons.Book, palette.mintWash, palette.onMint, palette, value = "Verified account & school context") { account = true }
        PanelSettingRowCard("Help", Icons.Outlined.HelpOutline, palette.lavenderWash, palette.onLavender, palette, value = "School access and support") { help = true }
        if (dark) {
          PanelSettingRowCard("All school tools", Icons.Outlined.Apps, palette.yellowWash, palette.onYellow, palette, value = "More destinations") { navigate(Screen.OperationsHub.route) }
        }
      }
    }

    item {
      OutlinedButton(
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
        onClick = { signOut = true },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(min = 48.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
      ) {
        Icon(Icons.Outlined.Logout, null, Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Sign out", fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold)
      }
    }
  }
}

/** Student search never builds results from another loaded student's identity or ledger. */
@Composable fun StudentSearch(repository: ErpDataRepository, navigate: (String) -> Unit) {
  val dark = LocalStudentDark.current
  val palette = panelPalette(dark)
  val student = ownStudent(repository)
  val assignments by repository.assignments.collectAsState()
  val invoices by repository.invoices.collectAsState()
  val notices by repository.notices.collectAsState()
  var query by rememberSaveable { mutableStateOf("") }

  val work = assignments.filter {
    student != null && it.schoolId == student.schoolId && it.sessionId == student.sessionId &&
      it.classGrade == student.classGrade && it.division == student.division &&
      (it.title.contains(query, true) || it.subject.contains(query, true))
  }
  val ownInvoices = invoices.filter {
    student != null && it.studentId == student.id &&
      (it.title.contains(query, true) || it.invoiceNumber.contains(query, true))
  }
  val ownNotices = notices.filter {
    student != null && it.schoolId == student.schoolId &&
      (it.title.contains(query, true) || it.content.contains(query, true))
  }

  LazyColumn(
    Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .testTag("student_search"),
    contentPadding = PaddingValues(bottom = 116.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp)
  ) {
    item {
      PanelParabolicBand(
        overline = "Search",
        title = "Find anything.",
        tone = PanelUrgencyTone.LAVENDER_INFO,
        palette = palette
      ) { _, _ ->
        OutlinedTextField(
          query,
          { query = it },
          label = { Text("Search your school work", fontFamily = PanelFontFamily) },
          singleLine = true,
          shape = CircleShape,
          leadingIcon = { Icon(Icons.Outlined.Search, null, tint = palette.muted) },
          modifier = Modifier.fillMaxWidth(),
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = if (dark) palette.card else Color.White,
            unfocusedContainerColor = if (dark) palette.card else Color.White,
            focusedBorderColor = Color.Transparent,
            unfocusedBorderColor = Color.Transparent
          )
        )
      }
    }

    if (query.isBlank()) {
      item {
        Text(
          "Search your assignments, invoices and school notices.",
          modifier = Modifier.padding(horizontal = 18.dp),
          fontFamily = PanelFontFamily,
          fontSize = 13.sp,
          color = palette.muted
        )
      }
    } else {
      if (student != null && student.name.contains(query, true)) {
        item {
          Box(Modifier.padding(horizontal = 16.dp)) {
            PanelSettingRowCard(student.name, Icons.Outlined.Person, palette.yellowWash, palette.onYellow, palette, value = "Your student profile") { navigate(Screen.StudentIdentity.route) }
          }
        }
      }
      items(work, key = { "work_${it.id}" }) { item ->
        val tint = panelSubjectTint(item.subject, dark)
        Box(Modifier.padding(horizontal = 16.dp)) {
          PanelSettingRowCard(item.title, StudentIcons.Document, tint.wash, if (dark) tint.edge else Color(0xFF1E1A2A), palette, value = "${item.subject} · ${item.dueDate}") { navigate(Screen.StudentAssignment.createRoute(item.id)) }
        }
      }
      items(ownInvoices, key = { "fee_${it.id}" }) { item ->
        Box(Modifier.padding(horizontal = 16.dp)) {
          PanelSettingRowCard(item.title, StudentIcons.Wallet, palette.coralWash, palette.onCoral, palette, value = studentMoney(item.pendingAmount)) { navigate(Screen.StudentInvoice.createRoute(item.id)) }
        }
      }
      items(ownNotices, key = { "notice_${it.id}" }) { item ->
        Box(Modifier.padding(horizontal = 16.dp)) {
          PanelSettingRowCard(item.title, Icons.Outlined.Campaign, palette.yellowWash, palette.onYellow, palette, value = item.publishedDate) { navigate(Screen.StudentNotice.createRoute(item.id)) }
        }
      }
      if (work.isEmpty() && ownInvoices.isEmpty() && ownNotices.isEmpty() && (student == null || !student.name.contains(query, true))) {
        item {
          Box(Modifier.padding(horizontal = 16.dp)) {
            EmptyStateView("No matching records", "Try a subject, invoice number or notice title.")
          }
        }
      }
    }
  }
}

@Composable private fun StudentToggle(label: String, value: Boolean, change: (Boolean) -> Unit) {
  val palette = panelPalette(LocalStudentDark.current)
  Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
    Text(label, Modifier.weight(1f), fontFamily = PanelFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = palette.ink)
    Switch(
      value,
      change,
      modifier = Modifier.semantics { contentDescription = label },
      colors = SwitchDefaults.colors(
        checkedTrackColor = if (palette.isDark) PanelColors.Yellow else Color(0xFF17161A),
        checkedThumbColor = if (palette.isDark) Color(0xFF17161A) else Color.White,
        uncheckedTrackColor = palette.hairline,
        uncheckedThumbColor = palette.muted,
        uncheckedBorderColor = Color.Transparent
      )
    )
  }
}

@Composable fun StudentMore(navigate: (String) -> Unit) {
  val dark = LocalStudentDark.current
  val palette = panelPalette(dark)
  LazyColumn(
    Modifier
      .fillMaxSize()
      .background(palette.canvas),
    contentPadding = PaddingValues(bottom = 116.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    item {
      PanelParabolicBand(
        overline = "More",
        title = if (dark) "Profile." else "School tools.",
        tone = PanelUrgencyTone.LAVENDER_INFO,
        palette = palette
      )
    }
    if (dark) {
      item {
        Box(Modifier.padding(horizontal = 16.dp)) {
          PanelSettingRowCard("Preferences", Icons.Outlined.Settings, palette.lavenderWash, palette.onLavender, palette, value = "Appearance, motion and account") { navigate(Screen.Profile.route) }
        }
      }
    }
    item {
      Box(Modifier.padding(horizontal = 16.dp)) {
        PanelSettingRowCard("Profile", Icons.Outlined.Person, palette.yellowWash, palette.onYellow, palette, value = "Your student record") { navigate(Screen.StudentIdentity.route) }
      }
    }
    items(
      WorkspaceDirectory.visible(UserRole.STUDENT).filter {
        it.route !in setOf(Screen.Timetable.route, Screen.Homework.route, Screen.ReportCard.route, Screen.Library.route, Screen.Notifications.route)
      },
      key = { it.route }
    ) { destination ->
      val (icon, bg, tint) = when (destination.route) {
        Screen.Fees.route -> Triple(StudentIcons.Wallet, palette.coralWash, palette.onCoral)
        Screen.Attendance.route -> Triple(StudentIcons.Calendar, palette.mintWash, palette.onMint)
        Screen.Notices.route -> Triple(Icons.Outlined.Campaign, palette.yellowWash, palette.onYellow)
        else -> Triple(StudentIcons.Document, palette.lavenderWash, palette.onLavender)
      }
      Box(Modifier.padding(horizontal = 16.dp)) {
        PanelSettingRowCard(destination.title, icon, bg, tint, palette, value = destination.description) { navigate(destination.route) }
      }
    }
  }
}

internal fun formatNotificationTimestamp(raw: String): String {
  val trimmed = raw.trim()
  if (!trimmed.contains('T')) return raw
  return runCatching {
    val instant = java.time.OffsetDateTime.parse(trimmed).toInstant()
    java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", java.util.Locale.ENGLISH)
      .withZone(java.time.ZoneId.of("Asia/Kolkata"))
      .format(instant)
  }.getOrDefault(raw)
}
