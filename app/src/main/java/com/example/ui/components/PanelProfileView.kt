package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.PanelFontFamily
import com.example.ui.theme.PanelThemePalette

data class ProfileFocusItem(
  val title: String,
  val pill: String,
  val status: String,
  val icon: ImageVector,
  val wash: Color,
  val tint: Color,
  val onClick: () -> Unit
)

data class ProfileProgressRing(
  val label: String,
  val percent: Int,
  val displayText: String,
  val color: Color,
  val isEmpty: Boolean = false
)

data class ProfileNoteItem(
  val date: String,
  val title: String,
  val snippet: String,
  val icon: ImageVector,
  val badgeBg: Color,
  val badgeTint: Color,
  val onClick: () -> Unit
)

/**
 * Editorial role Profile layout inspired by the user's reference:
 *  - Role-colored atmospheric banner with soft glowing orb & back/edit buttons
 *  - Overlapping circular avatar with clean canvas ring + small edit badge
 *  - Centered bold name & dual pill badges
 *  - Horizontal focus cards ("My Subjects" / "School Focus" / "My Classes")
 *  - 3-ring Progress strip with real loaded metrics
 *  - Horizontal Notes / Notices mini-card strip
 *  - Optional trailing account & settings cards supplied per role
 */
@Composable
fun PanelProfileScaffold(
  name: String,
  badgePrimary: String,
  badgePrimaryIcon: ImageVector,
  badgeSecondary: String,
  bannerStart: Color,
  bannerEnd: Color,
  orbColor: Color,
  accentColor: Color,
  onAccent: Color,
  palette: PanelThemePalette,
  focusTitle: String,
  focusItems: List<ProfileFocusItem>,
  progressTitle: String,
  progressTag: String,
  rings: List<ProfileProgressRing>,
  notesTitle: String,
  notes: List<ProfileNoteItem>,
  modifier: Modifier = Modifier,
  avatarPath: String? = null,
  onBack: (() -> Unit)? = LocalWorkspaceBack.current,
  onEdit: (() -> Unit)? = null,
  onFocusSeeAll: (() -> Unit)? = null,
  onNotesSeeAll: (() -> Unit)? = null,
  bottomContent: @Composable ColumnScope.() -> Unit = {}
) {
  val bannerHeight = 114.dp
  val avatarSize = 96.dp
  val avatarOverlap = 48.dp

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(palette.canvas),
    contentPadding = PaddingValues(bottom = 118.dp),
    verticalArrangement = Arrangement.spacedBy(20.dp)
  ) {
    // 1. Atmospheric banner + overlapping avatar + centered name & dual badges
    item {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(bannerHeight + avatarOverlap)
        ) {
          // Banner background with soft moon/orb glow (clipped cleanly to banner edge)
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(bannerHeight)
              .clipToBounds()
              .background(Brush.verticalGradient(listOf(bannerStart, bannerEnd)))
          ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              // Soft glowing orb behind top-center avatar
              drawCircle(
                brush = Brush.radialGradient(
                  colors = listOf(orbColor.copy(alpha = 0.72f), orbColor.copy(alpha = 0.14f), Color.Transparent),
                  center = Offset(size.width * 0.50f, size.height * 0.22f),
                  radius = size.height * 0.92f
                ),
                radius = size.height * 0.92f,
                center = Offset(size.width * 0.50f, size.height * 0.22f)
              )
              drawCircle(
                color = orbColor.copy(alpha = 0.16f),
                radius = size.width * 0.26f,
                center = Offset(size.width * 0.88f, size.height * 0.24f)
              )
              drawCircle(
                color = orbColor.copy(alpha = 0.12f),
                radius = size.width * 0.22f,
                center = Offset(size.width * 0.12f, size.height * 0.78f)
              )
            }

            // Back + Edit buttons
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              if (onBack != null) {
                Surface(
                  onClick = onBack,
                  shape = RoundedCornerShape(11.dp),
                  color = Color.White.copy(alpha = 0.18f),
                  modifier = Modifier.size(36.dp)
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", Modifier.size(19.dp), tint = Color.White)
                  }
                }
              } else {
                Spacer(Modifier.size(36.dp))
              }
              if (onEdit != null) {
                Surface(
                  onClick = onEdit,
                  shape = RoundedCornerShape(11.dp),
                  color = Color.White.copy(alpha = 0.18f),
                  modifier = Modifier.size(36.dp)
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Edit, "Edit profile", Modifier.size(18.dp), tint = Color.White)
                  }
                }
              } else {
                Spacer(Modifier.size(36.dp))
              }
            }
          }

          // Centered overlapping avatar with canvas ring + small edit badge
          Box(
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .size(avatarSize),
            contentAlignment = Alignment.Center
          ) {
            Box(
              modifier = Modifier
                .size(avatarSize)
                .shadow(8.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.16f), spotColor = Color.Black.copy(alpha = 0.16f))
                .clip(CircleShape)
                .background(palette.canvas)
                .border(4.dp, palette.canvas, CircleShape),
              contentAlignment = Alignment.Center
            ) {
              val cleanName = name.replace(Regex("^(Dr\\.?|Prof\\.?|Mr\\.?|Mrs\\.?|Ms\\.?)\\s+"), "")
              Avatar(
                name = cleanName,
                size = avatarSize - 8.dp,
                imagePath = avatarPath?.takeIf { it.isNotBlank() },
                background = accentColor.copy(alpha = if (palette.isDark) 0.30f else 0.18f),
                textColor = if (palette.isDark) Color.White else accentColor
              )
            }
            if (onEdit != null) {
              Surface(
                onClick = onEdit,
                shape = CircleShape,
                color = palette.card,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, palette.hairline),
                modifier = Modifier
                  .align(Alignment.BottomEnd)
                  .offset(x = (-2).dp, y = (-2).dp)
                  .size(30.dp)
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(Icons.Outlined.Edit, "Edit", Modifier.size(15.dp), tint = accentColor)
                }
              }
            }
          }
        }

        Spacer(Modifier.height(10.dp))

        // Bold centered display name
        Text(
          name,
          modifier = Modifier.padding(horizontal = 24.dp),
          fontFamily = PanelFontFamily,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 22.sp,
          letterSpacing = (-0.4).sp,
          color = palette.ink,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(8.dp))

        // Dual compact pill badges
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Surface(shape = CircleShape, color = accentColor) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
              Icon(badgePrimaryIcon, null, Modifier.size(13.dp), tint = onAccent)
              Text(
                badgePrimary,
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                color = onAccent
              )
            }
          }
          if (badgeSecondary.isNotBlank()) {
            Surface(
              shape = CircleShape,
              color = accentColor.copy(alpha = if (palette.isDark) 0.22f else 0.14f)
            ) {
              Text(
                badgeSecondary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                color = if (palette.isDark) Color(0xFFF3EEFF) else accentColor
              )
            }
          }
        }
      }
    }

    // 2. Horizontal focus cards ("My Subjects" / "School Focus" / "My Classes")
    if (focusItems.isNotEmpty()) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              focusTitle,
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 17.sp,
              color = palette.ink
            )
            if (onFocusSeeAll != null) {
              Row(
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .clickable(onClick = onFocusSeeAll)
                  .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text("show all", fontFamily = PanelFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = palette.muted)
                Icon(Icons.Outlined.ChevronRight, null, Modifier.size(16.dp), tint = palette.muted)
              }
            }
          }

          LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            items(focusItems) { item ->
              Surface(
                onClick = item.onClick,
                modifier = Modifier.width(218.dp),
                shape = RoundedCornerShape(18.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.hairline)
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                  Surface(shape = RoundedCornerShape(14.dp), color = item.wash) {
                    Box(Modifier.size(50.dp), contentAlignment = Alignment.Center) {
                      Icon(item.icon, null, Modifier.size(24.dp), tint = item.tint)
                    }
                  }
                  Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                      item.title,
                      fontFamily = PanelFontFamily,
                      fontWeight = FontWeight.ExtraBold,
                      fontSize = 13.5.sp,
                      color = palette.ink,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Surface(shape = CircleShape, color = palette.hairlineSoft) {
                      Text(
                        item.pill,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp),
                        fontFamily = PanelFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.5.sp,
                        color = palette.mutedDeep,
                        maxLines = 1
                      )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                      Icon(Icons.Outlined.Schedule, null, Modifier.size(11.dp), tint = item.tint)
                      Text(
                        item.status,
                        fontFamily = PanelFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.5.sp,
                        color = item.tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    // 3. 3-ring Progress section
    if (rings.isNotEmpty()) {
      item {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              progressTitle,
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 17.sp,
              color = palette.ink
            )
            Surface(shape = RoundedCornerShape(10.dp), color = palette.hairlineSoft) {
              Text(
                progressTag,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                fontFamily = PanelFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                color = palette.mutedDeep
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
          ) {
            rings.forEach { ring ->
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Text(
                  ring.label,
                  fontFamily = PanelFontFamily,
                  fontWeight = FontWeight.Bold,
                  fontSize = 12.5.sp,
                  color = ring.color
                )
                Box(modifier = Modifier.size(86.dp), contentAlignment = Alignment.Center) {
                  val track = palette.hairline
                  Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                    val strokeW = 7.5.dp.toPx()
                    val arcSize = Size(size.width - strokeW, size.height - strokeW)
                    val topLeft = Offset(strokeW / 2f, strokeW / 2f)
                    drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(strokeW, cap = StrokeCap.Round))
                    if (!ring.isEmpty && ring.percent > 0) {
                      drawArc(
                        ring.color,
                        -90f,
                        (360f * ring.percent.coerceIn(0, 100) / 100f).coerceAtLeast(10f),
                        false,
                        topLeft,
                        arcSize,
                        style = Stroke(strokeW, cap = StrokeCap.Round)
                      )
                    }
                  }
                  Text(
                    ring.displayText,
                    fontFamily = PanelFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = palette.ink
                  )
                }
              }
            }
          }
        }
      }
    }

    // 4. Horizontal Notes / Notices mini-card strip
    if (notes.isNotEmpty()) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              notesTitle,
              fontFamily = PanelFontFamily,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 17.sp,
              color = palette.ink
            )
            if (onNotesSeeAll != null) {
              Row(
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .clickable(onClick = onNotesSeeAll)
                  .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text("show all", fontFamily = PanelFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = palette.muted)
                Icon(Icons.Outlined.ChevronRight, null, Modifier.size(16.dp), tint = palette.muted)
              }
            }
          }

          LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            items(notes) { note ->
              Surface(
                onClick = note.onClick,
                modifier = Modifier.width(146.dp).heightIn(min = 104.dp),
                shape = RoundedCornerShape(16.dp),
                color = palette.card,
                border = BorderStroke(1.dp, palette.hairline)
              ) {
                Column(
                  modifier = Modifier.padding(11.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                  ) {
                    Text(
                      note.date,
                      fontFamily = PanelFontFamily,
                      fontWeight = FontWeight.Medium,
                      fontSize = 10.sp,
                      color = palette.muted
                    )
                    Surface(shape = RoundedCornerShape(7.dp), color = note.badgeBg) {
                      Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
                        Icon(note.icon, null, Modifier.size(13.dp), tint = note.badgeTint)
                      }
                    }
                  }
                  Text(
                    note.title,
                    fontFamily = PanelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    color = palette.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                  )
                  if (note.snippet.isNotBlank()) {
                    Text(
                      note.snippet,
                      fontFamily = PanelFontFamily,
                      fontSize = 10.5.sp,
                      lineHeight = 14.sp,
                      color = palette.muted,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    // 5. Role-specific records, Appearance picker & account controls
    item {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = bottomContent
      )
    }
  }
}

