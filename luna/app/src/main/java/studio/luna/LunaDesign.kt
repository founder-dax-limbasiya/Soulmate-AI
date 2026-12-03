package studio.luna

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Native adaptation of the Unslop design method by Damir Sokolovsky (CC BY 4.0).
// https://github.com/heydamir/unslop
internal fun lunaColors(dark: Boolean): ColorScheme = if (dark) {
    darkColorScheme(
        primary=Color(0xFFE4B785),onPrimary=Color(0xFF2B1A0F),
        primaryContainer=Color(0xFF352B22),onPrimaryContainer=Color(0xFFF2DFCA),
        secondary=Color(0xFFBEB3A7),onSecondary=Color(0xFF211F1D),
        secondaryContainer=Color(0xFF352B22),onSecondaryContainer=Color(0xFFF2DFCA),
        tertiary=Color(0xFFBEB3A7),onTertiary=Color(0xFF211F1D),
        tertiaryContainer=Color(0xFF292623),onTertiaryContainer=Color(0xFFF2EBE3),
        background=Color(0xFF161514),onBackground=Color(0xFFF2EBE3),
        surface=Color(0xFF1C1A18),onSurface=Color(0xFFF2EBE3),
        surfaceVariant=Color(0xFF292623),onSurfaceVariant=Color(0xFFBEB3A7),
        surfaceContainer=Color(0xFF211F1D),surfaceContainerHigh=Color(0xFF292623),
        outline=Color(0xFF8E8276),outlineVariant=Color(0xFF37312C),
        error=Color(0xFFF6B6AB),onError=Color(0xFF430D07)
    )
} else {
    lightColorScheme(
        primary=Color(0xFF794C2C),onPrimary=Color.White,
        primaryContainer=Color(0xFFF1E4D5),onPrimaryContainer=Color(0xFF352519),
        secondary=Color(0xFF63584F),onSecondary=Color.White,
        secondaryContainer=Color(0xFFF1E4D5),onSecondaryContainer=Color(0xFF352519),
        tertiary=Color(0xFF63584F),onTertiary=Color.White,
        tertiaryContainer=Color(0xFFEDE7E0),onTertiaryContainer=Color(0xFF25201D),
        background=Color(0xFFF8F5F0),onBackground=Color(0xFF25201D),
        surface=Color(0xFFFFFCF7),onSurface=Color(0xFF25201D),
        surfaceVariant=Color(0xFFEDE7E0),onSurfaceVariant=Color(0xFF63584F),
        surfaceContainer=Color(0xFFF2EEE8),surfaceContainerHigh=Color(0xFFEDE7E0),
        outline=Color(0xFF84766B),outlineVariant=Color(0xFFDFD7CD),
        error=Color(0xFF992C22),onError=Color.White
    )
}

internal val LunaShapes = Shapes(
    small=RoundedCornerShape(8.dp),medium=RoundedCornerShape(12.dp),
    large=RoundedCornerShape(16.dp),extraLarge=RoundedCornerShape(20.dp)
)
internal val LunaTypography=Typography(
    headlineLarge=TextStyle(fontFamily=FontFamily.Serif,fontSize=34.sp,lineHeight=40.sp),
    headlineSmall=TextStyle(fontFamily=FontFamily.Serif,fontSize=26.sp,lineHeight=32.sp),
    titleLarge=TextStyle(fontWeight=FontWeight.Medium,fontSize=21.sp,lineHeight=28.sp),
    titleMedium=TextStyle(fontWeight=FontWeight.Medium,fontSize=16.sp,lineHeight=24.sp),
    bodyLarge=TextStyle(fontSize=16.sp,lineHeight=24.sp),
    bodyMedium=TextStyle(fontSize=14.sp,lineHeight=20.sp),
    bodySmall=TextStyle(fontSize=13.sp,lineHeight=18.sp),
    labelLarge=TextStyle(fontWeight=FontWeight.Medium,fontSize=14.sp,lineHeight=20.sp)
)
internal val LunaAvatarNames=linkedMapOf("☾" to "Crescent","🌸" to "Blossom","🪻" to "Lavender","🌙" to "Moon","🦋" to "Butterfly")

@Composable
internal fun LunaHeader(name:String,avatar:String,modelReady:Boolean,page:String,onPick:(String)->Unit){
    val colors=MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().background(colors.background)){
        Row(Modifier.fillMaxWidth().heightIn(min=64.dp).padding(horizontal=20.dp,vertical=8.dp),
            horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically){
            Text(name.ifBlank{"Luna"},Modifier.weight(1f),
                style=MaterialTheme.typography.headlineSmall,maxLines=1,overflow=TextOverflow.Ellipsis)
            // This is the user's selected avatar, not a navigation icon.
            Text(avatar, color=colors.primary,style=MaterialTheme.typography.titleLarge,
                modifier=Modifier.semantics { contentDescription=LunaAvatarNames[avatar] ?: "Companion avatar" })
        }
        Text(if(modelReady) "Model on this device" else "Offline model not installed",
            Modifier.padding(start=20.dp,end=20.dp,bottom=4.dp),
            style=MaterialTheme.typography.bodySmall,color=colors.onSurfaceVariant)
        Row(Modifier.fillMaxWidth().selectableGroup().horizontalScroll(rememberScrollState()).padding(horizontal=12.dp)){
            listOf("Chat","Companion","Memories","Settings").forEach { tab ->
                val selected=page==tab
                Box(Modifier.heightIn(min=48.dp).selectable(selected=selected,role=Role.Tab,onClick={onPick(tab)}),
                    contentAlignment=Alignment.Center){
                    Text(tab,Modifier.padding(horizontal=12.dp,vertical=8.dp),
                        color=if(selected) colors.primary else colors.onSurfaceVariant,
                        style=MaterialTheme.typography.labelLarge,maxLines=1)
                    if(selected) Box(Modifier.align(Alignment.BottomCenter)
                        .width(24.dp).height(2.dp).background(colors.primary))
                }
            }
        }
        HorizontalDivider(color=colors.outlineVariant)
    }
}

@Composable
internal fun LunaAgeCheck(proceed:()->Unit,leave:()->Unit){
    val colors=MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
        .padding(horizontal=24.dp,vertical=32.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
        Image(painterResource(R.drawable.evening),"Illustrated adult AI companion",
            Modifier.fillMaxWidth().height(208.dp).clip(LunaShapes.large),contentScale=ContentScale.Crop)
        Text("Luna",style=MaterialTheme.typography.headlineLarge)
        Text("A fictional AI companion for adults",style=MaterialTheme.typography.titleMedium)
        Text("Replies can be mistaken. Your conversations stay on this phone.",
            style=MaterialTheme.typography.bodyLarge,color=colors.onSurfaceVariant)
        Button(onClick=proceed,shape=LunaShapes.medium){Text("I am 18 or older")}
        TextButton(onClick=leave){Text("Leave")}
    }
}

@Composable
internal fun LunaChatIntro(name:String,modelReady:Boolean,openSettings:()->Unit){
    val colors=MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(top=16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        Text(if(modelReady) "Talk with ${name.ifBlank { "Luna" }}" else "Set up offline chat",
            style=MaterialTheme.typography.headlineLarge)
        HorizontalDivider(Modifier.width(32.dp),color=colors.primary)
        Text(if(modelReady) "Your conversation stays on this phone."
            else "Install a model once. After that, you can chat without internet.",
            style=MaterialTheme.typography.bodyLarge,color=colors.onSurfaceVariant)
        if(!modelReady) Button(onClick=openSettings,shape=LunaShapes.medium){
            Text("Choose a model")
        }
    }
}

@Composable
internal fun LunaMessage(text:String,fromUser:Boolean,showActions:Boolean=false,
                         onListen:()->Unit={},onReport:()->Unit={}){
    val colors=MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth(),horizontalAlignment=if(fromUser) Alignment.End else Alignment.Start){
        if(fromUser){
            Surface(modifier=Modifier.widthIn(max=380.dp),shape=LunaShapes.medium,
                color=colors.primaryContainer,contentColor=colors.onPrimaryContainer){
                Text(text,Modifier.padding(horizontal=12.dp,vertical=8.dp),
                    style=MaterialTheme.typography.bodyLarge)
            }
        } else {
            Text(text,Modifier.widthIn(max=560.dp).padding(end=12.dp,top=4.dp),
                color=colors.onBackground,style=MaterialTheme.typography.bodyLarge)
        }
        if(showActions){
            Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){
                TextButton(onClick=onListen){Text("Listen")}
                TextButton(onClick=onReport){Text("Report")}
            }
        }
    }
}

@Composable
internal fun LunaComposer(input:String,onInput:(String)->Unit,name:String,busy:Boolean,modelReady:Boolean,
                          dictate:()->Unit,stop:()->Unit,send:()->Unit){
    val colors=MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().background(colors.surface)){
        HorizontalDivider(color=colors.outlineVariant)
        Column(Modifier.padding(horizontal=20.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)){
            OutlinedTextField(input,onInput,label={Text("Message ${name.ifBlank { "Luna" }}",
                maxLines=1,overflow=TextOverflow.Ellipsis)},enabled=modelReady && !busy,
                modifier=Modifier.fillMaxWidth(),maxLines=4,shape=LunaShapes.medium)
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,
                verticalAlignment=Alignment.CenterVertically){
                TextButton(onClick=dictate,enabled=modelReady && !busy){Text("Dictate")}
                if(busy) OutlinedButton(onClick=stop,shape=LunaShapes.medium){Text("Stop")}
                else Button(enabled=input.isNotBlank() && modelReady,onClick=send,shape=LunaShapes.medium){Text("Send")}
            }
        }
    }
}

@Composable
internal fun LunaSection(title:String,divider:Boolean=false){
    if(divider){
        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(4.dp))
    }
    Text(title,style=if(divider) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)
}

@Composable
internal fun LunaDetail(label:String,value:String){
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp),
        verticalAlignment=Alignment.CenterVertically){
        Text(label,Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium,
            color=MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value,style=MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun LunaSwitch(label:String,selected:Boolean,update:(Boolean)->Unit){
    Row(Modifier.fillMaxWidth().heightIn(min=48.dp),horizontalArrangement=Arrangement.spacedBy(12.dp),
        verticalAlignment=Alignment.CenterVertically){
        Text(label,Modifier.weight(1f))
        Switch(checked=selected,onCheckedChange=update, modifier=Modifier.semantics { contentDescription=label })
    }
}

@Composable
internal fun Choice(label:String,value:String,values:List<String>,display:(String)->String={it},onPick:(String)->Unit){
    Text(label,style=MaterialTheme.typography.labelLarge)
    Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        values.forEach{ v ->
            FilterChip(selected=v==value,onClick={onPick(v)},label={Text(display(v))},
                shape=LunaShapes.small,colors=FilterChipDefaults.filterChipColors(
                    selectedContainerColor=MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor=MaterialTheme.colorScheme.onPrimaryContainer
                ))
        }
    }
}
