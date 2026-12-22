package com.example.ui.screens.principal

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.datasource.DataMode
import com.example.data.repository.ErpDataRepository
import com.example.ui.components.*
import com.example.ui.navigation.Screen
import com.example.ui.screens.operations.*
import com.example.ui.theme.*

@Composable private fun AccountRow(title:String,value:String,icon:ImageVector,action:()->Unit) {
 val palette=principalPanelPalette(LocalPrincipalDark.current)
 PanelSettingRowCard(
  title=title,
  value=value,
  icon=icon,
  iconBg=palette.lavenderWash,
  iconTint=palette.onLavender,
  palette=palette,
  onClick=action
 )
}
@Composable fun PrincipalAccount(repository:ErpDataRepository,navigate:(String)->Unit) {
 val dark=LocalPrincipalDark.current
 val palette=principalPanelPalette(dark)
 val actor by repository.currentUser.collectAsState();val students by repository.students.collectAsState()
 val mode by repository.dataMode.collectAsState();val locked by repository.isAppLockEnabled.collectAsState()
 val session=if(mode==DataMode.SUPABASE_DEMO)runCatching{repository.supabaseDataSource.sessionId()}.getOrDefault("Not loaded")else students.map{it.sessionId}.distinct().singleOrNull() ?: "Loaded session"
 val year=Regex("(20\\d{2})[_-](20\\d{2})").find(session)?.let{"${it.groupValues[1]}–${it.groupValues[2].takeLast(2)}"} ?: "Loaded session"
 var dialog by rememberSaveable(actor.id){mutableStateOf<String?>(null)}
 LazyColumn(Modifier.fillMaxSize().background(palette.canvas).testTag("principal_account"),contentPadding=PaddingValues(bottom=116.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
  item {
   PanelParabolicBand(
    overline="PRINCIPAL · ACCOUNT",
    title=actor.name,
    tone=PanelUrgencyTone.LAVENDER_INFO,
    palette=palette
   ) { _, muted ->
    Text(if(mode==DataMode.DEMO)"Local Demo school · $year" else "School …${actor.schoolId.takeLast(6)} · $year",fontFamily=PanelFontFamily,fontSize=androidx.compose.ui.unit.TextUnit(12.5f,androidx.compose.ui.unit.TextUnitType.Sp),color=muted)
   }
  }
  item {Column(Modifier.padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
   PanelSettingRowCard("My profile",Icons.Outlined.Person,palette.yellowWash,palette.onYellow,palette,value="Contact & role details"){dialog="My profile"}
   PanelSettingRowCard("School",Icons.Outlined.School,palette.mintWash,palette.onMint,palette,value=if(mode==DataMode.DEMO)"Local Demo"else"…${actor.schoolId.takeLast(6)}"){dialog="School"}
   PanelSettingRowCard("Academic year",Icons.Outlined.CalendarMonth,palette.lavenderWash,palette.onLavender,palette,value=year){dialog="Academic year"}
   PanelSettingRowCard("Staff",Icons.Outlined.People,palette.coralWash,palette.onCoral,palette,value="Directory & allocations"){navigate(Screen.Teachers.route)}
   PanelSettingRowCard("Audit log",Icons.Outlined.History,palette.yellowWash,palette.onYellow,palette,value="Your school activity"){navigate(Screen.Audit.route)}
  }}
  item {
   val appearance=LocalAppearance.current
   val selector: @Composable () -> Unit = {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().testTag("principal_appearance")) {
     Appearance.entries.forEachIndexed { index, option ->
      SegmentedButton(
       selected = appearance?.selection == option,
       onClick = { appearance?.select(option) },
       icon = {}, shape = SegmentedButtonDefaults.itemShape(index, Appearance.entries.size),
       colors = SegmentedButtonDefaults.colors(activeContainerColor = MaterialTheme.colorScheme.primary, activeContentColor = MaterialTheme.colorScheme.onPrimary)
      ) { Text(option.label, fontFamily=PanelFontFamily, fontWeight=FontWeight.Bold, style = MaterialTheme.typography.labelMedium) }
     }
    }
   }
   PanelInfoCard(palette,Modifier.padding(horizontal=16.dp)) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(14.dp)) {
     if(maxWidth<PrincipalLayout.appearanceBreakpoint||LocalDensity.current.fontScale>1.2f)Column(verticalArrangement=Arrangement.spacedBy(Spacing.sm8)){Text("Appearance",fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold,color=palette.ink);selector()}
     else Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(Spacing.md12)){Icon(Icons.Outlined.LightMode,null,tint=palette.onYellow);Text("Appearance",fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold,color=palette.ink);Box(Modifier.weight(1f)){selector()}}
    }
   }
  }
  item {Box(Modifier.padding(horizontal=16.dp)) {
   PanelSettingRowCard("Language",Icons.Outlined.Language,palette.mintWash,palette.onMint,palette,value="English"){dialog="Language"}
  }}
  item {
   Surface(
    onClick={repository.logout();navigate(Screen.Auth.route)},
    modifier=Modifier.fillMaxWidth().padding(horizontal=16.dp).testTag("principal_sign_out"),
    shape=androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    color=palette.coralWash,
    border=androidx.compose.foundation.BorderStroke(1.dp,palette.coral.copy(alpha=0.45f))
   ) {
    Row(Modifier.padding(vertical=13.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center) {
     Icon(Icons.Outlined.Logout,null,Modifier.size(18.dp),tint=palette.onCoral)
     Spacer(Modifier.width(8.dp))
     Text("Sign out",fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold,color=palette.onCoral)
    }
   }
  }
 }
 dialog?.let {title->AlertDialog(onDismissRequest={dialog=null},title={Text(title)},text={Column(Modifier.heightIn(max=PrincipalLayout.historyHeight).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(Spacing.sm8)) {when(title){
  "My profile"->{Text(actor.name);SchoolDetailRow("Email",actor.email);SchoolDetailRow("Phone",actor.phone.ifBlank{"Not provided"});SchoolDetailRow("Role",actor.role.displayName)
   TextButton(onClick={dialog=null;navigate(Screen.Notifications.route)}){Text("Notifications")}
   TextButton(onClick={dialog=null;navigate(Screen.StudyMaterial.route)}){Text("Documents")}
   TextButton(onClick={dialog="App lock"}){Text("App lock · ${if(locked)"On"else"Off"}")}
   TextButton(onClick={dialog="Help"}){Text("Help")}
  }
  "School"->{SchoolDetailRow("School ID",actor.schoolId);Text(if(mode==DataMode.DEMO)"Local sample school. No cloud account or payment is used."else"Signed-in school account · Supabase")}
  "Academic year"->{SchoolDetailRow("Session",session);Text("Session changes are not available in this app. Contact the school administrator.")}
  "Language"->Text("The app interface currently supports English. School content is shown in its original language.")
  "App lock"->Row(verticalAlignment=Alignment.CenterVertically){Text("Require device authentication on resume",Modifier.weight(1f));Switch(locked,{repository.setAppLockEnabled(it)})}
  else->Text("Contact your school administrator for access or record corrections. Use the in-app inbox for updates. Background device push is not configured.")
 }}},confirmButton={TextButton(onClick={dialog=null}){Text("Done")}})}
}

@Composable fun PrincipalMore(repository:ErpDataRepository,navigate:(String)->Unit,addStudent:()->Unit,addStaff:()->Unit,notice:()->Unit) {
 val actor by repository.currentUser.collectAsState();var query by rememberSaveable(actor.id){mutableStateOf("")}
 val destinations=WorkspaceDirectory.visible(actor.role,query).filterNot{it.route in setOf(Screen.Students.route,Screen.Teachers.route,Screen.Fees.route,Screen.Attendance.route,Screen.PrincipalAttendance.route)}
 LazyColumn(Modifier.fillMaxSize().testTag("principal_more"),contentPadding=PaddingValues(start=Spacing.screenPadding,end=Spacing.screenPadding,top=Spacing.sm8,bottom=114.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
  item {PrincipalPageHeader("More");OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),singleLine=true,placeholder={Text("Search modules")},leadingIcon={Icon(Icons.Outlined.Search,null)})}
  if(query.isBlank())item {PrincipalHeading("Create") {SchoolRow("Add student","Admission",Icons.Outlined.PersonAdd,addStudent);SchoolRow("Add staff","Faculty record",Icons.Outlined.PersonAdd,addStaff);SchoolRow("Publish notice","School announcement",Icons.Outlined.Campaign,notice)}}
  if(destinations.isEmpty())item {EmptyStateView("No modules","Try a different search.")}
  items(destinations,key={it.route}){d->
   val label=when(d.route){Screen.Leaves.route->"Approvals";Screen.Profile.route->"School & account";Screen.Exams.route->"Exams";Screen.Audit.route->"Audit log";else->d.title}
   AccountRow(label,"",when(d.area){WorkspaceArea.ACADEMICS->Icons.Outlined.MenuBook;WorkspaceArea.REPORTS->Icons.Outlined.BarChart;WorkspaceArea.COMMUNICATION->Icons.Outlined.Notifications;WorkspaceArea.SETTINGS->Icons.Outlined.Settings;else->Icons.Outlined.Apps}){navigate(d.route)}
  }
 }
}
