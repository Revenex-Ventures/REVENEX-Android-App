package com.example.ui.screens.principal

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import com.example.ui.components.PanelLiquidNavBar
import com.example.ui.components.PanelNavEntry
import com.example.ui.navigation.Screen
import com.example.ui.theme.*

@Composable internal fun PrincipalDarkModules(items:List<PrincipalModule>,navigate:(String)->Unit) {
 Column(verticalArrangement=Arrangement.spacedBy(Spacing.sm8)){
  items.chunked(3).forEach{row->Row(horizontalArrangement=Arrangement.spacedBy(Spacing.sm8)){
   row.forEach{item->Surface(onClick={navigate(item.route)},modifier=Modifier.weight(1f).testTag("principal_module_${item.title.lowercase()}"),color=PrincipalDarkPalette.surface,shape=RoundedCornerShape(Radius.hero)){
    Column(Modifier.fillMaxWidth().heightIn(min=PrincipalLayout.compactModuleHeight).padding(Spacing.md12),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(Spacing.sm8)){
     Icon(item.icon,null,Modifier.size(PrincipalLayout.moduleIcon),tint=PrincipalDarkPalette.muted)
     Text(item.title,style=MaterialTheme.typography.bodyMedium,textAlign=TextAlign.Center)
    }
   }};repeat(3-row.size){Spacer(Modifier.weight(1f))}
  }}
 }
}

@Composable internal fun PrincipalDarkNavigation(route:String?,navigate:(String)->Unit,currentScreenRoute:String?=route) {
 PrincipalPanelNavBar(route=route,currentScreenRoute=currentScreenRoute,dark=true,navigate=navigate)
}

@Composable internal fun PrincipalPanelNavBar(route:String?,currentScreenRoute:String?=route,dark:Boolean,navigate:(String)->Unit) {
 val palette=principalPanelPalette(dark)
 val primary=remember{listOf(
  PanelNavEntry(Screen.Dashboard.route,"Home",Icons.Outlined.Home),
  PanelNavEntry(Screen.Students.route,"People",Icons.Outlined.People),
  PanelNavEntry(Screen.Academics.route,"Academics",Icons.Outlined.MenuBook),
  PanelNavEntry(Screen.Reports.route,"Reports",Icons.Outlined.BarChart),
  PanelNavEntry(Screen.Profile.route,"You",Icons.Outlined.Person)
 )}
 val contextual=remember{listOf(
  PanelNavEntry(Screen.Teachers.route,"Staff",Icons.Outlined.Badge,false),
  PanelNavEntry(Screen.PrincipalAttendance.route,"Attend",Icons.Outlined.CalendarMonth,false),
  PanelNavEntry(Screen.Fees.route,"Fees",Icons.Outlined.CreditCard,false),
  PanelNavEntry(Screen.Leaves.route,"Approvals",Icons.Outlined.Description,false),
  PanelNavEntry(Screen.Notices.route,"Notices",Icons.Outlined.Campaign,false)
 )}
 val mappedPrimary=when(route){
  Screen.Students.route,Screen.Teachers.route,Screen.PrincipalAllocations.route->Screen.Students.route
  Screen.Academics.route,Screen.ReportCard.route,Screen.StudyMaterial.route,Screen.Homework.route,Screen.Timetable.route,Screen.Exams.route,Screen.PrincipalSubjects.route,Screen.PrincipalCalendar.route->Screen.Academics.route
  Screen.Reports.route,Screen.Fees.route->Screen.Reports.route
  Screen.Profile.route,Screen.Leaves.route,Screen.OperationsHub.route,Screen.Audit.route->Screen.Profile.route
  else->Screen.Dashboard.route
 }
 PanelLiquidNavBar(
  primaryEntries=primary,
  contextualEntries=contextual,
  selectedPrimaryRoute=mappedPrimary,
  currentScreenRoute=currentScreenRoute,
  palette=palette,
  primaryTagPrefix=if(dark)"principal_dark_nav_" else "principal_light_nav_",
  contextualTagPrefix="principal_ctx_nav_",
  barTestTag="principal_floating_navbar",
  navigate=navigate
 )
}
