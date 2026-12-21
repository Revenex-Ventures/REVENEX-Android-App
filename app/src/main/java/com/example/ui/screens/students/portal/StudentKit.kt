package com.example.ui.screens.students.portal

import androidx.compose.animation.core.*
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.*
import com.example.data.repository.ErpDataRepository
import com.example.ui.components.*
import com.example.ui.navigation.*
import com.example.ui.theme.*
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

internal fun studentDate(value:String):LocalDate? = listOf(DateTimeFormatter.ISO_LOCAL_DATE,DateTimeFormatter.ofPattern("dd MMM uuuu",Locale.US),DateTimeFormatter.ofPattern("dd-MM-uuuu",Locale.US)).firstNotNullOfOrNull{runCatching{LocalDate.parse(if(value.contains('T'))value.take(10)else value,it)}.getOrNull()}
internal fun studentToday():LocalDate=LocalDate.now(ZoneId.of("Asia/Kolkata"))
internal fun studentSubjectTone(subject:String):StudentTone=when{
 subject.contains("math",true)->StudentTone.ORANGE
 subject.contains("english",true)||subject.contains("hindi",true)||subject.contains("language",true)->StudentTone.LAVENDER
 subject.contains("history",true)||subject.contains("geography",true)||subject.contains("social",true)->StudentTone.MINT
 else->StudentTone.BLUE
}
internal fun studentSubjectIcon(subject:String):ImageVector=when(studentSubjectTone(subject)){
 StudentTone.ORANGE->StudentIcons.Document
 StudentTone.LAVENDER->StudentIcons.Book
 StudentTone.MINT->Icons.Outlined.AccountBalance
 else->Icons.Outlined.Science
}
/** Never falls back to another loaded profile or a UI-selected child. */
@Composable internal fun ownStudent(repository:ErpDataRepository):Student? {
 val actor by repository.currentUser.collectAsState();val students by repository.students.collectAsState()
 return students.firstOrNull{actor.role==UserRole.STUDENT&&it.id==actor.associatedStudentId&&it.schoolId==actor.schoolId}
}
@Composable internal fun StudentCard(modifier:Modifier=Modifier,tone:StudentTone?=null,onClick:(()->Unit)?=null,tag:String="",content:@Composable ColumnScope.()->Unit) {
 val interaction=remember{MutableInteractionSource()};val pressed by interaction.collectIsPressedAsState();val reduced=rememberReducedMotion()
 val scale by animateFloatAsState(if(pressed&&!reduced).98f else 1f,tween(if(reduced)0 else StudentLayout.pressMillis),label="Student press")
 val dark=LocalStudentDark.current
 val palette=panelPalette(dark)
 val color=when(tone){
  null->palette.card
  StudentTone.ORANGE->palette.yellowWash
  StudentTone.LAVENDER->palette.lavenderWash
  StudentTone.MINT->palette.mintWash
  StudentTone.BLUE->palette.lavenderWash
  StudentTone.ERROR->palette.coralWash
  StudentTone.NEUTRAL->palette.card
 }
 val borderColor=when(tone){
  null->palette.hairline
  StudentTone.ORANGE->palette.yellow.copy(alpha=if(dark)0.28f else 0.55f)
  StudentTone.LAVENDER->palette.lavender.copy(alpha=if(dark)0.28f else 0.55f)
  StudentTone.MINT->palette.mint.copy(alpha=if(dark)0.28f else 0.55f)
  StudentTone.BLUE->palette.lavender.copy(alpha=if(dark)0.28f else 0.50f)
  StudentTone.ERROR->palette.coral.copy(alpha=if(dark)0.35f else 0.65f)
  StudentTone.NEUTRAL->palette.hairline
 }
 val style=modifier.fillMaxWidth().testTag(tag).graphicsLayer{scaleX=scale;scaleY=scale}
 val border=BorderStroke(1.dp,borderColor)
 val shape=RoundedCornerShape(18.dp)
 val cardContent:@Composable ()->Unit={
  val ink=when(tone){
   StudentTone.ORANGE->palette.onYellow
   StudentTone.LAVENDER,StudentTone.BLUE->palette.onLavender
   StudentTone.MINT->palette.onMint
   StudentTone.ERROR->palette.onCoral
   else->palette.ink
  }
  MaterialTheme(colorScheme=MaterialTheme.colorScheme.copy(onSurface=ink,onBackground=ink,onSurfaceVariant=if(tone==null||tone==StudentTone.NEUTRAL)palette.muted else ink.copy(alpha=0.82f))) {
   CompositionLocalProvider(LocalContentColor provides ink){Column(content=content)}
  }
 }
 if(onClick==null)Surface(style,color=color,contentColor=palette.ink,shape=shape,border=border,content=cardContent)
 else Surface(onClick=onClick,modifier=style,color=color,contentColor=palette.ink,shape=shape,border=border,interactionSource=interaction,content=cardContent)
}
@Composable internal fun StudentIcon(icon:ImageVector,tone:StudentTone,size:androidx.compose.ui.unit.Dp=StudentLayout.iconWell) {
 val palette=panelPalette(LocalStudentDark.current)
 val bg=when(tone){
  StudentTone.ORANGE->palette.yellowWash
  StudentTone.LAVENDER,StudentTone.BLUE->palette.lavenderWash
  StudentTone.MINT->palette.mintWash
  StudentTone.ERROR->palette.coralWash
  StudentTone.NEUTRAL->palette.hairlineSoft
 }
 val tint=when(tone){
  StudentTone.ORANGE->palette.onYellow
  StudentTone.LAVENDER,StudentTone.BLUE->palette.onLavender
  StudentTone.MINT->palette.onMint
  StudentTone.ERROR->palette.onCoral
  StudentTone.NEUTRAL->palette.mutedDeep
 }
 Surface(shape=RoundedCornerShape(12.dp),color=bg){Box(Modifier.size(size),contentAlignment=Alignment.Center){Icon(icon,null,Modifier.size(if(size>40.dp)26.dp else 20.dp),tint=tint)}}
}
@Composable internal fun StudentHeading(title:String,action:String?=null,onClick:()->Unit={}) {
 val palette=panelPalette(LocalStudentDark.current)
 Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(title,Modifier.weight(1f),style=MaterialTheme.typography.titleLarge,fontFamily=PanelFontFamily,fontWeight=FontWeight.ExtraBold,color=palette.ink);if(action!=null)TextButton(onClick=onClick,colors=ButtonDefaults.textButtonColors(contentColor=palette.muted)){Text(action,fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold);Icon(Icons.Outlined.ChevronRight,null)}}
}
@Composable internal fun StudentRow(title:String,subtitle:String,icon:ImageVector,tone:StudentTone,onClick:()->Unit,trailing:String?=null,statusTone:StudentTone?=null) {
 val palette=panelPalette(LocalStudentDark.current)
 StudentCard(onClick=onClick){Row(Modifier.padding(StudentLayout.gap).heightIn(min=48.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(StudentLayout.gap)) {
  StudentIcon(icon,tone);Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)){Text(title,style=MaterialTheme.typography.titleSmall,fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold,color=palette.ink);if(subtitle.isNotBlank())Text(subtitle,style=MaterialTheme.typography.bodySmall,fontFamily=PanelFontFamily,color=palette.muted)}
  if(trailing!=null){if(statusTone==null)Text(trailing,style=MaterialTheme.typography.labelSmall,fontFamily=PanelFontFamily,fontWeight=FontWeight.SemiBold,color=palette.muted)else StudentBadge(trailing,statusTone)}
  Icon(Icons.Outlined.ChevronRight,null,tint=palette.mutedSoft)
 }}
}
@Composable internal fun StudentTabs(labels:List<String>,selected:Int,change:(Int)->Unit) {
 val reduced=rememberReducedMotion()
 val palette=panelPalette(LocalStudentDark.current)
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(Spacing.sm8)){labels.forEachIndexed{i,label->
  val active=i==selected
  val color by animateColorAsState(if(active)palette.activeCardBg else palette.card,tween(if(reduced)0 else StudentLayout.selectionMillis),label="Student selection")
  Surface(onClick={change(i)},modifier=Modifier.weight(1f).heightIn(min=46.dp).semantics{this.selected=active;role=Role.Tab},color=color,border=if(active)null else BorderStroke(1.dp,palette.hairline),shape=RoundedCornerShape(14.dp)){Box(Modifier.padding(Spacing.sm8),contentAlignment=Alignment.Center){Text(label,style=MaterialTheme.typography.labelMedium,fontFamily=PanelFontFamily,fontWeight=if(active)FontWeight.Bold else FontWeight.Medium,color=if(active)palette.activeCardText else palette.muted)}}
 }}
}
@Composable internal fun StudentAction(label:String,enabled:Boolean=true,onClick:()->Unit) {
 val interaction=remember{MutableInteractionSource()};val pressed by interaction.collectIsPressedAsState();val reduced=rememberReducedMotion()
 val palette=panelPalette(LocalStudentDark.current)
 val scale by animateFloatAsState(if(pressed&&!reduced).98f else 1f,tween(if(reduced)0 else StudentLayout.pressMillis),label="Action press")
 Button(onClick=onClick,enabled=enabled,interactionSource=interaction,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).graphicsLayer{scaleX=scale;scaleY=scale},shape=RoundedCornerShape(14.dp),colors=ButtonDefaults.buttonColors(containerColor=palette.heroButtonBg,contentColor=palette.heroButtonText)){if(LocalStudentDark.current){Text(label,Modifier.weight(1f),fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold);Icon(Icons.Outlined.NorthEast,null)}else Text(label,fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold)}
}
@Composable internal fun StudentBadge(label:String,tone:StudentTone) {
 val palette=panelPalette(LocalStudentDark.current)
 val bg=when(tone){
  StudentTone.ORANGE->palette.yellowWash
  StudentTone.LAVENDER,StudentTone.BLUE->palette.lavenderWash
  StudentTone.MINT->palette.mintWash
  StudentTone.ERROR->palette.coralWash
  StudentTone.NEUTRAL->palette.hairlineSoft
 }
 val fg=when(tone){
  StudentTone.ORANGE->palette.onYellow
  StudentTone.LAVENDER,StudentTone.BLUE->palette.onLavender
  StudentTone.MINT->palette.onMint
  StudentTone.ERROR->palette.onCoral
  StudentTone.NEUTRAL->palette.mutedDeep
 }
 Surface(color=bg,shape=RoundedCornerShape(10.dp)){Text(label,Modifier.padding(horizontal=Spacing.sm8,vertical=Spacing.xs4),style=MaterialTheme.typography.labelSmall,fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold,color=fg)}
}
@Composable fun StudentHeader(user:UserProfile,unread:Int,inbox:()->Unit,profile:()->Unit) {
 val palette=panelPalette(LocalStudentDark.current)
 Surface(color=palette.canvas){Row(Modifier.fillMaxWidth().padding(horizontal=StudentLayout.margin,vertical=Spacing.sm8),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(Spacing.sm8)){
  Box(Modifier.weight(1f)){RevenexBrand(nameWidth=EntryTokens.compactName)}
  IconButton(onClick=inbox){BadgedBox(badge={if(unread>0)Badge(containerColor=palette.yellow,contentColor=Color(0xFF2E2100)){Text(unread.toString(),fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold)}}){Icon(Icons.Outlined.Notifications,"Inbox, $unread unread",tint=palette.ink)}}
  Surface(onClick=profile,modifier=Modifier.size(34.dp).semantics{contentDescription="Your profile"},shape=androidx.compose.foundation.shape.CircleShape,color=palette.lavenderWash,border=BorderStroke(1.dp,palette.lavender)){Box(contentAlignment=Alignment.Center){Avatar(user.name,size=34.dp,background=palette.lavenderWash,textColor=palette.onLavender)}}
 }}
}
@Composable fun StudentNavigation(route:String?,navigate:(String)->Unit,currentScreenRoute:String?=route) {
 StudentFloatingNavbar(
  selectedPrimaryRoute=route,
  currentScreenRoute=currentScreenRoute,
  dark=LocalStudentDark.current,
  navigate=navigate
 )
}

/** Assignment text/inputs stay on the canvas in Dark, retaining the Light panel. */
@Composable internal fun StudentAssignmentPanel(content:@Composable ColumnScope.()->Unit){
 if(LocalStudentDark.current)Column(content=content)else StudentCard(content=content)
}
