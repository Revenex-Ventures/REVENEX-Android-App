package com.example.ui.screens.parents

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.NotificationCategory
import com.example.data.model.Student
import com.example.ui.components.*
import com.example.ui.navigation.Screen
import com.example.ui.theme.*
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ParentPanelUpdate(
  val title: String,
  val timestamp: String,
  val category: NotificationCategory
)

data class ParentPanelEvent(
  val title: String,
  val date: String,
  val time: String,
  val location: String
)

private data class ParentShortcut(
  val title: String,
  val icon: ImageVector,
  val route: String,
  val wash: Color,
  val badge: Color,
  val tint: Color
)

/**
 * Redesigned Parent / Guardian Home built on the calm Mint PanelPalette.
 * Plug the morning illustration drawable into [characterRes] once received.
 */
@Composable
fun ParentPanelHome(
  child: Student,
  children: List<Student>,
  pendingCount: Int,
  noticesCount: Int,
  balancePaise: Long,
  balanceFormatted: String,
  notifications: List<ParentPanelUpdate>,
  upcomingEvents: List<ParentPanelEvent>,
  dark: Boolean,
  onSelectChild: (String) -> Unit,
  navigate: (String) -> Unit,
  @DrawableRes characterRes: Int? = null
) {
  val palette = parentPanelPalette(dark)
  val fontScale = LocalDensity.current.fontScale
  val nowZdt = ZonedDateTime.now(ZoneId.of("Asia/Kolkata"))
  val today = nowZdt.toLocalDate()
  val childFirst = child.name.substringBefore(' ')
  var choosing by remember(child.id) { mutableStateOf(false) }

  val shortcuts = listOf(
    ParentShortcut("Attendance", Icons.Outlined.FactCheck, Screen.Attendance.route, palette.mintWash, palette.mint, Color(0xFF0F3B26)),
    ParentShortcut("Homework", Icons.Outlined.Assignment, Screen.Homework.route, palette.lavenderWash, palette.lavender, palette.onLavender),
    ParentShortcut("Timetable", Icons.Outlined.CalendarMonth, Screen.Timetable.route, palette.yellowWash, palette.yellow, Color(0xFF3A2A00)),
    ParentShortcut("Fees", Icons.Outlined.AccountBalanceWallet, Screen.Fees.route, palette.coralWash, palette.coral, Color(0xFF7D2A10)),
    ParentShortcut("Notices", Icons.Outlined.Campaign, Screen.Notices.route, palette.lavenderWash, palette.lavender, palette.onLavender),
    ParentShortcut("Resources", Icons.Outlined.FolderOpen, Screen.StudyMaterial.route, palette.yellowWash, palette.yellow, Color(0xFF3A2A00))
  )

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .testTag("student_dashboard_list"),
    contentPadding = PaddingValues(bottom = 114.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // 1. Calm Mint Hero with child switcher & optional morning character slot
    item {
      PanelHeroCard(
        dateLabel = today.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.US)).uppercase(Locale.US),
        overline = "PARENT  ·  CLASS ${child.fullClass}  ·  ROLL ${child.rollNumber}",
        greeting = "${childFirst}'s day",
        palette = palette,
        characterRes = characterRes,
        actionLabel = "View profile",
        actionIcon = Icons.Outlined.AccountCircle,
        onAction = { navigate(Screen.StudentDetail.createRoute(child.id)) },
        topLeadingSlot = {
          Box {
            Surface(
              onClick = { if (children.size > 1) choosing = true },
              shape = CircleShape,
              color = palette.searchBg
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Avatar(
                  child.name,
                  size = 18.dp,
                  background = palette.lavender,
                  textColor = palette.onLavender
                )
                Text(
                  childFirst,
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 11.sp,
                  color = if (dark) palette.onHero else palette.ink
                )
                if (children.size > 1) {
                  Icon(Icons.Outlined.ExpandMore, "Choose child", Modifier.size(14.dp), tint = palette.searchIcon)
                }
              }
            }
            DropdownMenu(choosing, { choosing = false }) {
              children.forEach { c ->
                DropdownMenuItem(
                  text = { Text("${c.name} · ${c.fullClass}", fontFamily = PanelFontFamily) },
                  onClick = { onSelectChild(c.id); choosing = false }
                )
              }
            }
          }
        },
        metrics = listOf(
          PanelHeroMetric("${child.attendancePercent.toInt()}%", "ATTENDANCE") { navigate(Screen.Attendance.route) },
          PanelHeroMetric(pendingCount.toString(), "TASKS DUE") { navigate(Screen.Homework.route) },
          PanelHeroMetric(noticesCount.toString(), "NOTICES") { navigate(Screen.Notices.route) }
        )
      )
    }

    // 2. Solid Fee Urgency Card (Coral for dues, Mint if all paid)
    item {
      Box(Modifier.padding(horizontal = 16.dp)) {
        PanelUrgencyCard(
          overline = "SCHOOL FEES  ·  MONEY",
          title = if (balancePaise > 0) balanceFormatted else "All fees paid",
          subtitle = if (balancePaise > 0) "Outstanding balance" else "No pending invoice due",
          tone = if (balancePaise > 0) PanelUrgencyTone.CORAL_URGENT else PanelUrgencyTone.MINT_CLEAR,
          palette = palette,
          buttonLabel = "View invoice",
          modifier = Modifier.testTag("family_fee_accounts"),
          onClick = { navigate(Screen.Fees.route) }
        )
      }
    }

    // 3. Latest updates
    item {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        PanelSectionHeader(
          title = "Latest updates",
          palette = palette,
          actionLabel = "VIEW ALL",
          onAction = { navigate(Screen.Notifications.route) }
        )
        PanelInfoCard(palette = palette) {
          if (notifications.isEmpty()) {
            Text(
              "No school updates yet.",
              modifier = Modifier.padding(16.dp),
              fontFamily = PanelFontFamily,
              fontSize = 13.sp,
              color = palette.muted
            )
          } else {
            notifications.take(3).forEachIndexed { idx, n ->
              val icon = when (n.category) {
                NotificationCategory.ATTENDANCE -> Icons.Outlined.HowToReg
                NotificationCategory.FEES -> Icons.Outlined.CurrencyRupee
                NotificationCategory.HOMEWORK -> Icons.Outlined.Description
                else -> Icons.Outlined.Campaign
              }
              val iconBg = when (n.category) {
                NotificationCategory.ATTENDANCE -> palette.mintWash
                NotificationCategory.FEES -> palette.coralWash
                NotificationCategory.HOMEWORK -> palette.yellowWash
                else -> palette.lavenderWash
              }
              val iconTint = when (n.category) {
                NotificationCategory.ATTENDANCE -> palette.onMint
                NotificationCategory.FEES -> palette.onCoral
                NotificationCategory.HOMEWORK -> palette.onYellow
                else -> palette.onLavender
              }
              Surface(
                onClick = { navigate(Screen.Notifications.route) },
                color = Color.Transparent
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                  Surface(shape = CircleShape, color = iconBg) {
                    Icon(icon, null, Modifier.padding(8.dp).size(18.dp), tint = iconTint)
                  }
                  Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(n.title, fontFamily = PanelFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(shortSchoolTimestamp(n.timestamp), fontFamily = PanelFontFamily, fontSize = 11.5.sp, color = palette.muted)
                  }
                  Icon(Icons.Outlined.ChevronRight, null, tint = palette.mutedSoft)
                }
              }
              if (idx < notifications.take(3).lastIndex) HorizontalDivider(color = palette.hairline)
            }
          }
        }
      }
    }

    // 4. Short cuts 2-column tinted grid
    item {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        PanelSectionHeader(title = "Short cuts", palette = palette)
        val columns = if (fontScale > 1.35f) 1 else 2
        shortcuts.chunked(columns).forEach { row ->
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { item ->
              PanelShortcutTile(
                title = item.title,
                icon = item.icon,
                wash = item.wash,
                badge = item.badge,
                iconTint = item.tint,
                palette = palette,
                modifier = Modifier.weight(1f),
                onClick = { navigate(item.route) }
              )
            }
            if (columns == 2 && row.size == 1) Spacer(Modifier.weight(1f))
          }
        }
      }
    }

    // 5. Upcoming events
    item {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        PanelSectionHeader(
          title = "Upcoming",
          palette = palette,
          actionLabel = "VIEW ALL",
          onAction = { navigate(Screen.Notices.route) }
        )
        PanelInfoCard(palette = palette) {
          if (upcomingEvents.isEmpty()) {
            Text(
              "No upcoming school events available.",
              modifier = Modifier.padding(16.dp),
              fontFamily = PanelFontFamily,
              fontSize = 13.sp,
              color = palette.muted
            )
          } else {
            upcomingEvents.take(2).forEachIndexed { idx, ev ->
              Surface(onClick = { navigate(Screen.Notices.route) }, color = Color.Transparent) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                  Surface(shape = CircleShape, color = palette.yellowWash) {
                    Icon(Icons.Outlined.CalendarMonth, null, Modifier.padding(8.dp).size(18.dp), tint = palette.onYellow)
                  }
                  Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(ev.title, fontFamily = PanelFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${ev.date}  ·  ${ev.time}  ·  ${ev.location}", fontFamily = PanelFontFamily, fontSize = 11.5.sp, color = palette.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                  Icon(Icons.Outlined.ChevronRight, null, tint = palette.mutedSoft)
                }
              }
              if (idx < upcomingEvents.take(2).lastIndex) HorizontalDivider(color = palette.hairline)
            }
          }
        }
      }
    }
  }
}

