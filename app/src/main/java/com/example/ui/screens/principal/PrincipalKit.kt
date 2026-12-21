package com.example.ui.screens.principal

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.navigation.*
import com.example.data.model.UserRole

@Composable internal fun PrincipalHeading(title:String,action:String?=null,onAction:()->Unit={},content:@Composable ColumnScope.()->Unit) {
 Column(verticalArrangement=Arrangement.spacedBy(Spacing.sm8)) {
  Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
   Text(title,Modifier.weight(1f),style=MaterialTheme.typography.titleLarge.copy(fontSize=PrincipalLayout.sectionSize),fontWeight=FontWeight.Bold)
   if(action!=null)Row(Modifier.clickable(onClick=onAction).heightIn(min=Spacing.xxl32),verticalAlignment=Alignment.CenterVertically){Text(action,style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.primary);Icon(Icons.Default.ChevronRight,null,Modifier.size(Spacing.lg16),tint=MaterialTheme.colorScheme.primary)}
  };content()
 }
}
@Composable internal fun PrincipalMetric(value:String,label:String,icon:ImageVector,background:Color,ink:Color,modifier:Modifier=Modifier,onClick:()->Unit={}) {
 Surface(onClick=onClick,modifier=modifier.heightIn(min=PrincipalLayout.metricHeight),shape=RoundedCornerShape(Radius.md),color=background) {
  Column(Modifier.padding(Spacing.md12),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(Spacing.xs4)) {
   Icon(icon,null,Modifier.size(PrincipalLayout.moduleIcon),tint=ink)
   Text(value,style=MaterialTheme.typography.headlineSmall.copy(fontSize=PrincipalLayout.metricSize),fontWeight=FontWeight.Bold,textAlign=TextAlign.Center)
   Text(label,style=MaterialTheme.typography.bodyMedium,textAlign=TextAlign.Center,color=MaterialTheme.colorScheme.onSurfaceVariant)
  }
 }
}
internal data class PrincipalModule(val title:String,val icon:ImageVector,val route:String,val tone:Int)
@Composable internal fun PrincipalModules(items:List<PrincipalModule>,navigate:(String)->Unit,compact:Boolean=false) {
 val palette=principalPanelPalette(LocalPrincipalDark.current)
 Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
  items.chunked(3).forEach {row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
   row.forEach {item->
    val (bg,iconBg,ink)=when(item.tone){
     0->Triple(palette.lavenderWash,palette.lavender,palette.onLavender)
     1->Triple(palette.mintWash,palette.mint,Color(0xFF0F3B26))
     2->Triple(palette.yellowWash,palette.yellow,Color(0xFF3A2A00))
     else->Triple(palette.coralWash,palette.coral,Color(0xFF7D2A10))
    }
    Column(Modifier.weight(1f).clickable {navigate(item.route)}.testTag("principal_module_${item.title.lowercase()}"),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(Spacing.sm8)) {
     Surface(shape=RoundedCornerShape(18.dp),color=bg,border=BorderStroke(1.dp,iconBg.copy(alpha=if(palette.isDark)0.26f else 0.4f)),modifier=if(compact)Modifier.fillMaxWidth().heightIn(min=PrincipalLayout.compactModuleHeight)else Modifier.size(PrincipalLayout.moduleWell)) {
      if(compact)Column(Modifier.padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)) {
       Surface(shape=RoundedCornerShape(11.dp),color=iconBg){Box(Modifier.size(36.dp),contentAlignment=Alignment.Center){Icon(item.icon,null,Modifier.size(20.dp),tint=ink)}}
       Text(item.title,fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.bodySmall,color=palette.ink,textAlign=TextAlign.Center)
      }
      else Box(contentAlignment=Alignment.Center){Icon(item.icon,null,Modifier.size(PrincipalLayout.moduleIcon),tint=ink)}
     }
     if(!compact)Text(item.title,fontFamily=PanelFontFamily,fontWeight=FontWeight.SemiBold,style=MaterialTheme.typography.bodyMedium,color=palette.ink,textAlign=TextAlign.Center)
    }
   };repeat(3-row.size){Spacer(Modifier.weight(1f))}
  }}
 }
}
@Composable internal fun PrincipalRecordRow(name:String,detail:String,onClick:()->Unit,modifier:Modifier=Modifier,trailing:@Composable ()->Unit={}) {
 val palette=principalPanelPalette(LocalPrincipalDark.current)
 Surface(onClick=onClick,modifier=modifier.fillMaxWidth().padding(vertical=4.dp),shape=RoundedCornerShape(16.dp),color=palette.card,border=BorderStroke(1.dp,palette.hairline)) {
  Row(Modifier.fillMaxWidth().heightIn(min=PrincipalLayout.rowHeight).padding(horizontal=12.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
   Avatar(name.replace(Regex("^(Dr\\.?|Prof\\.?|Mr\\.?|Mrs\\.?|Ms\\.?)\\s+"),""),size=PrincipalLayout.listAvatar,background=palette.lavenderWash,textColor=palette.onLavender)
   Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)){
    Text(name,fontFamily=PanelFontFamily,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,color=palette.ink)
    Text(detail,fontFamily=PanelFontFamily,style=MaterialTheme.typography.bodySmall,color=palette.muted)
   }
   trailing();Icon(Icons.Default.ChevronRight,null,Modifier.size(Spacing.lg16),tint=palette.mutedSoft)
  }
 }
}
@Composable internal fun PrincipalSelect(value:String,options:List<String>,onSelect:(String)->Unit,modifier:Modifier=Modifier) {
 val palette=principalPanelPalette(LocalPrincipalDark.current)
 var open by remember {mutableStateOf(false)}
 Box(modifier){OutlinedButton(onClick={open=true},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp),shape=RoundedCornerShape(14.dp),colors=ButtonDefaults.outlinedButtonColors(containerColor=palette.card,contentColor=palette.ink),border=BorderStroke(1.dp,palette.hairline)) {
  Text(value,Modifier.weight(1f),fontFamily=PanelFontFamily,fontWeight=FontWeight.Medium,style=MaterialTheme.typography.bodyMedium);Icon(Icons.Default.ExpandMore,null,tint=palette.muted)
 };DropdownMenu(open,{open=false}){options.forEach {v->DropdownMenuItem(text={Text(v,fontFamily=PanelFontFamily)},onClick={onSelect(v);open=false})}}}
}
@Composable internal fun PrincipalTabs(labels:List<String>,selected:Int,onSelect:(Int)->Unit) {
 val palette=principalPanelPalette(LocalPrincipalDark.current)
 Row(Modifier.fillMaxWidth().padding(vertical=8.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)){
  labels.forEachIndexed{i,label->
   val active=i==selected
   Surface(onClick={onSelect(i)},modifier=Modifier.weight(1f),color=if(active)palette.activeCardBg else palette.card,contentColor=if(active)palette.activeCardText else palette.muted,border=if(active)null else BorderStroke(1.dp,palette.hairline),shape=RoundedCornerShape(14.dp)){
    Box(Modifier.heightIn(min=46.dp).padding(horizontal=10.dp,vertical=8.dp),contentAlignment=Alignment.Center){
     Text(label,fontFamily=PanelFontFamily,fontWeight=if(active)FontWeight.Bold else FontWeight.Medium,style=MaterialTheme.typography.labelMedium,textAlign=TextAlign.Center)
    }
   }
  }
 }
}
@Composable fun PrincipalBottomNavigation(route:String?,navigate:(String)->Unit,currentScreenRoute:String?=route) {
 PrincipalPanelNavBar(route=route,currentScreenRoute=currentScreenRoute,dark=LocalPrincipalDark.current,navigate=navigate)
}

@Composable internal fun PrincipalPageHeader(title:String,modifier:Modifier=Modifier,actions:@Composable RowScope.()->Unit={}) {
 val palette=principalPanelPalette(LocalPrincipalDark.current)
 PanelSubPageHeader(
  title=title,
  palette=palette,
  modifier=modifier,
  overline="Principal",
  actions=actions
 )
}

@Composable internal fun PrincipalSummary(label:String,value:String,caption:String,icon:ImageVector,bg:Color,ink:Color,modifier:Modifier=Modifier) {
 val palette=principalPanelPalette(LocalPrincipalDark.current)
 val cardBg=if(bg==PrincipalColors.mint)palette.mintWash else if(bg==PrincipalColors.peach)palette.coralWash else if(bg==PrincipalColors.lavender)palette.lavenderWash else palette.lavenderWash
 val iconBg=if(bg==PrincipalColors.mint)palette.mint else if(bg==PrincipalColors.peach)palette.coral else palette.lavender
 val iconInk=if(bg==PrincipalColors.mint)Color(0xFF0F3B26) else if(bg==PrincipalColors.peach)Color(0xFF7D2A10) else palette.onLavender
 Surface(modifier=modifier,shape=RoundedCornerShape(18.dp),color=cardBg,border=BorderStroke(1.dp,iconBg.copy(alpha=if(palette.isDark)0.28f else 0.45f)),contentColor=palette.ink) {
  Row(Modifier.heightIn(min=PrincipalLayout.summaryHeight).padding(14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
   Surface(shape=RoundedCornerShape(12.dp),color=iconBg){Box(Modifier.size(40.dp),contentAlignment=Alignment.Center){Icon(icon,null,Modifier.size(22.dp),tint=iconInk)}}
   Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(1.dp)) {
    Text(label.uppercase(),fontFamily=PanelFontFamily,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.labelSmall,color=palette.muted)
    Text(value,fontFamily=PanelFontFamily,style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.ExtraBold,color=palette.ink)
    if(caption.isNotBlank())Text(caption,fontFamily=PanelFontFamily,style=MaterialTheme.typography.bodySmall,color=palette.muted)
   }
  }
 }
}
