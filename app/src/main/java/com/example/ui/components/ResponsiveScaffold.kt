package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.navigation.NavConfig
import com.example.ui.navigation.Screen
import com.example.ui.theme.*
import com.example.ui.screens.principal.PrincipalBottomNavigation
import java.util.Locale

// Device Form Factor Breakpoints
enum class WindowSizeClass {
  COMPACT_MOBILE,   // < 600dp
  MEDIUM_TABLET,    // 600dp .. 1024dp
  EXPANDED_DESKTOP  // > 1024dp
}

@Composable
fun rememberWindowSizeClass(): WindowSizeClass {
  val configuration = LocalConfiguration.current
  val screenWidthDp = configuration.screenWidthDp
  return when {
    screenWidthDp < 600 -> WindowSizeClass.COMPACT_MOBILE
    screenWidthDp <= 1024 -> WindowSizeClass.MEDIUM_TABLET
    else -> WindowSizeClass.EXPANDED_DESKTOP
  }
}

/**
 * Responsive ScholaOS Shell:
 * - Mobile: Top Institutional Bar + Content + Bottom Floating Dock (64dp, 10dp elevation)
 * - Tablet: Left Collapsed Navigation Rail (80dp) + Top Bar + Content
 * - Desktop: Left Fixed Navigation Drawer (260dp) with branding & profile + Wide Content
 */
@Composable
fun ScholaResponsiveScaffold(
  currentRoute: String?,
  currentUser: UserProfile,
  unreadNotificationsCount: Int,
  onNavigateToRoute: (String) -> Unit,
  onOpenCommandPalette: () -> Unit,
  onOpenNotifications: () -> Unit,
  onOpenProfile: () -> Unit,
  onLogout: () -> Unit,
  onBack: (() -> Unit)? = null,
  content: @Composable (PaddingValues) -> Unit
) {
  if (!com.example.data.model.MobileRoleAccess.supports(currentUser.role)) {
    com.example.ui.screens.auth.UnsupportedMobileAccountScreen(onLogout)
    return
  }
  val pageContent: @Composable () -> Unit = {
    CompositionLocalProvider(LocalWorkspaceBack provides onBack) { content(PaddingValues(0.dp)) }
  }
  val windowSizeClass = rememberWindowSizeClass()
  val studentDark = LocalStudentDark.current
  val selectDestination: (String) -> Unit = { route ->
    onNavigateToRoute(if(studentDark && route==Screen.OperationsHub.route) Screen.Profile.route else route)
  }
  val navItems = remember(currentUser.role,studentDark) {
    NavConfig.getBottomNavItems(currentUser.role).filterNot {
      currentUser.role == UserRole.TEACHER && it.route == Screen.TeacherProfile.route
    }.map {
      ScholaDockItem(
        route = it.route,
        label = if(studentDark && it.route==Screen.OperationsHub.route) "You" else it.label,
        selectedIcon = if(studentDark && it.route==Screen.OperationsHub.route) Icons.Outlined.Person else it.selectedIcon,
        unselectedIcon = if(studentDark && it.route==Screen.OperationsHub.route) Icons.Outlined.Person else it.unselectedIcon
      )
    }
  }

  val selectedPrimaryRoute = NavConfig.selectedPrimaryRoute(currentUser.role, currentRoute)
  val isTopLevelRoute = currentRoute in navItems.map { it.route } || currentRoute == Screen.Loading.route

  // Own device insets once at the shell boundary. Descendant scaffolds see
  // consumed insets, avoiding duplicate status/navigation padding.
  val roleDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
  val rolePalette = when (currentUser.role) {
    UserRole.STUDENT -> panelPalette(studentDark)
    UserRole.TEACHER -> teacherPanelPalette(roleDark)
    UserRole.PRINCIPAL -> principalPanelPalette(LocalPrincipalDark.current)
    UserRole.PARENT -> parentPanelPalette(roleDark)
    else -> null
  }
  val shellBg = rolePalette?.canvas ?: MaterialTheme.colorScheme.background
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(shellBg)
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .imePadding()
  ) {
  when (windowSizeClass) {
    WindowSizeClass.COMPACT_MOBILE -> {
      // 1. MOBILE LAYOUT (< 600dp)
      val floatStudentNav = currentUser.role == UserRole.STUDENT && currentRoute !in setOf(Screen.Auth.route, Screen.Loading.route)
      val floatTeacherNav = currentUser.role == UserRole.TEACHER && currentRoute !in setOf(Screen.Auth.route, Screen.Loading.route, Screen.Attendance.route)
      val floatPrincipalNav = currentUser.role == UserRole.PRINCIPAL && currentRoute !in setOf(Screen.Auth.route, Screen.Loading.route, Screen.PrincipalApprovalDetail.route, Screen.Profile.route)
      val floatParentNav = currentUser.role == UserRole.PARENT && isTopLevelRoute && currentRoute !in setOf(Screen.Auth.route, Screen.Loading.route, Screen.Attendance.route)
      val floatAnyRoleNav = floatStudentNav || floatTeacherNav || floatPrincipalNav || floatParentNav
      val roleOwnsHero = currentRoute == Screen.Dashboard.route && currentUser.role in setOf(UserRole.STUDENT, UserRole.TEACHER, UserRole.PRINCIPAL, UserRole.PARENT)
      val teacherOwnsBand = currentUser.role == UserRole.TEACHER && currentRoute in setOf(
        Screen.TeacherClasses.route,
        Screen.TeacherClass.route,
        Screen.Homework.route,
        Screen.Timetable.route,
        Screen.Leaves.route,
        Screen.Profile.route,
        Screen.TeacherProfile.route
      )
      Box(Modifier.fillMaxSize()) {
        Scaffold(
          containerColor = shellBg,
          topBar = {
            if (roleOwnsHero || teacherOwnsBand) {
              // Each redesigned role Home and Teacher parabolic-band screen owns its full-bleed header.
            } else if (currentRoute == Screen.Dashboard.route || (currentUser.role==UserRole.TEACHER && currentRoute !in setOf(Screen.Auth.route,Screen.Loading.route))) {
              if(currentUser.role==UserRole.STUDENT)com.example.ui.screens.students.portal.StudentHeader(currentUser,unreadNotificationsCount,onOpenNotifications,onOpenProfile) else ScholaTopAppBar(
                title = "REVENEX",
                subtitle = "School ERP demonstration",
                currentRole = currentUser.role,
                currentUserName = currentUser.name,
                unreadCount = unreadNotificationsCount,
                onSearchClick = onOpenCommandPalette,
                onNotificationClick = onOpenNotifications,
                onProfileClick = onOpenProfile,
                onLogoutClick = onLogout
              )
            }
          },
          bottomBar = {
            if (!floatAnyRoleNav && isTopLevelRoute && currentRoute != Screen.Auth.route && currentRoute != Screen.Attendance.route) {
              ScholaFloatingDock(
                items = navItems,
                currentRoute = selectedPrimaryRoute,
                onItemSelected = selectDestination,
                modifier = Modifier.padding(
                  start = Spacing.s2,
                  end = Spacing.s2,
                  top = Spacing.xs4,
                  bottom = Spacing.xs4
                )
              )
            }
          }
        ) { paddingValues ->
          GlassBackground {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
              val contentPadding = if (floatAnyRoleNav) {
                PaddingValues(
                  top = paddingValues.calculateTopPadding(),
                  start = 0.dp,
                  end = 0.dp,
                  bottom = 0.dp
                )
              } else paddingValues
              Box(
                Modifier
                  .widthIn(max = 1200.dp)
                  .fillMaxSize()
                  .padding(contentPadding)
                  .consumeWindowInsets(paddingValues)
              ) { pageContent() }
            }
          }
        }
        if (floatAnyRoleNav) {
          PanelNavScrim(canvasColor = shellBg, modifier = Modifier.align(Alignment.BottomCenter))
          Box(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            when {
              floatStudentNav -> com.example.ui.screens.students.portal.StudentNavigation(selectedPrimaryRoute, onNavigateToRoute, currentRoute)
              floatTeacherNav -> com.example.ui.screens.teachers.TeacherNavigation(selectedPrimaryRoute, onNavigateToRoute, currentRoute)
              floatPrincipalNav -> PrincipalBottomNavigation(selectedPrimaryRoute, onNavigateToRoute, currentRoute)
              floatParentNav -> PanelLiquidNavBar(
                primaryEntries = navItems.map { PanelNavEntry(it.route, it.label, it.unselectedIcon, true, it.route) },
                selectedPrimaryRoute = selectedPrimaryRoute,
                currentScreenRoute = currentRoute,
                palette = parentPanelPalette(roleDark),
                primaryTagPrefix = if (roleDark) "parent_dark_nav_" else "parent_light_nav_",
                contextualTagPrefix = "parent_ctx_nav_",
                barTestTag = "parent_floating_navbar",
                navigate = selectDestination
              )
            }
          }
        }
      }
    }

    WindowSizeClass.MEDIUM_TABLET -> {
      // 2. TABLET LAYOUT (600dp .. 1024dp)
      Surface(
        modifier = Modifier.fillMaxSize(),
        color = GlassBgTransparent
      ) {
        Row(modifier = Modifier.fillMaxSize()) {
          // Left Collapsed Navigation Rail (80dp)
          if (currentRoute != Screen.Auth.route) {
            TabletNavigationRail(
              items = navItems,
              currentRoute = selectedPrimaryRoute,
              onItemSelected = selectDestination,
              onOpenCommandPalette = onOpenCommandPalette,
              currentUser = currentUser
            )
          }

          // Right Content Area
          Scaffold(
            containerColor = GlassBgTransparent,
            topBar = {
              if (currentRoute == Screen.Dashboard.route || (currentUser.role==UserRole.TEACHER && currentRoute !in setOf(Screen.Auth.route,Screen.Loading.route))) {
                if(currentUser.role==UserRole.STUDENT)com.example.ui.screens.students.portal.StudentHeader(currentUser,unreadNotificationsCount,onOpenNotifications,onOpenProfile) else ScholaTopAppBar(
                  title = "REVENEX",
                  subtitle = "School ERP demonstration",
                  currentRole = currentUser.role,
                  currentUserName = currentUser.name,
                  unreadCount = unreadNotificationsCount,
                  onSearchClick = onOpenCommandPalette,
                  onNotificationClick = onOpenNotifications,
                  onProfileClick = onOpenProfile,
                  onLogoutClick = onLogout
                )
              }
            }
          ) { paddingValues ->
            GlassBackground {
              Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.widthIn(max = 1200.dp).fillMaxSize().padding(paddingValues).consumeWindowInsets(paddingValues)) { pageContent() }
          }
            }
          }
        }
      }
    }

    WindowSizeClass.EXPANDED_DESKTOP -> {
      // 3. DESKTOP LAYOUT (> 1024dp)
      Surface(
        modifier = Modifier.fillMaxSize(),
        color = GlassBgTransparent
      ) {
        Row(modifier = Modifier.fillMaxSize()) {
          // Left Fixed Navigation Drawer (260dp)
          if (currentRoute != Screen.Auth.route) {
            DesktopNavigationDrawer(
              items = navItems,
              currentRoute = selectedPrimaryRoute,
              currentUser = currentUser,
              unreadCount = unreadNotificationsCount,
              onItemSelected = selectDestination,
              onOpenCommandPalette = onOpenCommandPalette,
              onOpenNotifications = onOpenNotifications,
              onOpenProfile = onOpenProfile,
              onLogout = onLogout
            )
          }

          // Main Expanded Content Canvas
          Scaffold(
            containerColor = GlassBgTransparent,
            topBar = {
              if (currentRoute == Screen.Dashboard.route || (currentUser.role==UserRole.TEACHER && currentRoute !in setOf(Screen.Auth.route,Screen.Loading.route))) {
                if(currentUser.role==UserRole.STUDENT)com.example.ui.screens.students.portal.StudentHeader(currentUser,unreadNotificationsCount,onOpenNotifications,onOpenProfile) else ScholaTopAppBar(
                  title = "REVENEX",
                  subtitle = "School ERP demonstration",
                  currentRole = currentUser.role,
                  currentUserName = currentUser.name,
                  unreadCount = unreadNotificationsCount,
                  onSearchClick = onOpenCommandPalette,
                  onNotificationClick = onOpenNotifications,
                  onProfileClick = onOpenProfile,
                  onLogoutClick = onLogout
                )
              }
            }
          ) { paddingValues ->
            GlassBackground {
              Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.widthIn(max = 1200.dp).fillMaxSize().padding(paddingValues).consumeWindowInsets(paddingValues)) { pageContent() }
          }
            }
          }
        }
      }
    }
  }
}

}

// Tablet Navigation Rail (80dp width, dark onyx / warm linen hybrid)
@Composable
private fun TabletNavigationRail(
  items: List<ScholaDockItem>,
  currentRoute: String?,
  onItemSelected: (String) -> Unit,
  onOpenCommandPalette: () -> Unit,
  currentUser: UserProfile
) {
  Surface(
    modifier = Modifier
      .width(80.dp)
      .fillMaxHeight(),
    color = MaterialTheme.colorScheme.surfaceVariant,
    tonalElevation = Elev.e2
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(androidx.compose.foundation.rememberScrollState())
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(vertical = Spacing.s4),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      // Top Crest Emblem
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(
          if(MaterialTheme.colorScheme.background.luminance()<.5f)com.example.R.drawable.revenex_monogram else com.example.R.drawable.revenex_monogram_ink),"Revenex RV logo",Modifier.size(Spacing.xxl32))

        Spacer(modifier = Modifier.height(Spacing.s4))

        // ⌘K Search trigger icon
        IconButton(
          onClick = onOpenCommandPalette,
          modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
        ) {
          Icon(
            imageVector = Icons.Default.Search,
            contentDescription = "Command Palette",
            tint = SemanticColors.onWarning,
            modifier = Modifier.size(20.dp)
          )
        }

        Spacer(modifier = Modifier.height(Spacing.s4))

        // Nav Item Icons
        items.forEach { item ->
          val isSelected = currentRoute == item.route
          Box(
            modifier = Modifier
              .width(76.dp).heightIn(min = 64.dp)
              .clip(RoundedCornerShape(Radius.md))
              .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
              .clickable { onItemSelected(item.route) }
              .padding(4.dp),
            contentAlignment = Alignment.Center
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Icon(
                imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                contentDescription = item.label,
                tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
              )
              Text(
                text = item.label,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
              )
            }
          }
          Spacer(modifier = Modifier.height(Spacing.s2))
        }
      }

      // User Avatar Footer
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(RoleAccent.of(currentUser.role)),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = currentUser.name.take(2).uppercase(Locale.getDefault()),
          color = RoleAccent.onAccent,
          fontWeight = FontWeight.Bold,
          fontSize = 12.sp
        )
      }
    }
  }
}

// Desktop Fixed Navigation Drawer (260dp width)
@Composable
private fun DesktopNavigationDrawer(
  items: List<ScholaDockItem>,
  currentRoute: String?,
  currentUser: UserProfile,
  unreadCount: Int,
  onItemSelected: (String) -> Unit,
  onOpenCommandPalette: () -> Unit,
  onOpenNotifications: () -> Unit,
  onOpenProfile: () -> Unit,
  onLogout: () -> Unit
) {
  Surface(
    modifier = Modifier
      .width(260.dp)
      .fillMaxHeight(),
    color = MaterialTheme.colorScheme.surfaceVariant,
    tonalElevation = Elev.e3
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(androidx.compose.foundation.rememberScrollState())
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(Spacing.s4),
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      // Top section: Crest Branding + ⌘K trigger pill + nav links
      Column {
        RevenexBrand(Modifier.padding(bottom=Spacing.lg16))

        // ⌘K Search Pill Trigger
        Surface(
          shape = RoundedCornerShape(Radius.lg),
          color = MaterialTheme.colorScheme.surface,
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radius.lg))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(Radius.lg))
            .clickable(onClick = onOpenCommandPalette)
        ) {
          Row(
            modifier = Modifier.padding(horizontal = Spacing.s3, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(Spacing.s2))
              Text("Omni Command...", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
            Surface(
              shape = RoundedCornerShape(Radius.sm),
              color = ScholaSlateNavyDark
            ) {
              Text("⌘K", color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
            }
          }
        }

        Spacer(modifier = Modifier.height(Spacing.s5))

        Text(
          text = "CORE WORKSPACES",
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          style = MaterialTheme.typography.labelSmall,
          letterSpacing = TypeTokens.trackingMicroLabel,
          fontSize = 12.sp,
          modifier = Modifier.padding(horizontal = Spacing.s2, vertical = Spacing.s1)
        )

        // Navigation Items List
        items.forEach { item ->
          val isSelected = currentRoute == item.route
          Surface(
            shape = RoundedCornerShape(Radius.md),
            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(Radius.md))
              .clickable { onItemSelected(item.route) }
          ) {
            Row(
              modifier = Modifier.padding(horizontal = Spacing.s3, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                contentDescription = item.label,
                tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
              )
              Spacer(modifier = Modifier.width(Spacing.s3))
              Text(
                text = item.label,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
              )
            }
          }
          Spacer(modifier = Modifier.height(2.dp))
        }
      }

      // User Profile Footer
      Surface(
        shape = RoundedCornerShape(Radius.lg),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(Radius.lg))
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(Radius.lg))
      ) {
        Row(
          modifier = Modifier.padding(Spacing.s3),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
          ) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(RoleAccent.of(currentUser.role)),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = currentUser.name.take(2).uppercase(Locale.getDefault()),
                color = RoleAccent.onAccent,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
              )
            }
            Spacer(modifier = Modifier.width(Spacing.s2))
            Column {
              Text(
                text = currentUser.name,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = currentUser.role.displayName,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                maxLines = 1
              )
            }
          }
          IconButton(onClick = onLogout, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Default.ExitToApp, contentDescription = "Logout", tint = SemanticColors.onDanger, modifier = Modifier.size(16.dp))
          }
        }
      }
    }
  }
}
