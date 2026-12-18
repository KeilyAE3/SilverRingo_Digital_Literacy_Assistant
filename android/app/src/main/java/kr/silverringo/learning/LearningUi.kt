package kr.silverringo.learning

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.silverlingo.app.R
import kr.silverringo.learning.phone.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween

internal val Navy: Color @Composable get() = MaterialTheme.colorScheme.onSurface
internal val Muted: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
internal val Green: Color @Composable get() =
    if (MaterialTheme.colorScheme.surface.luminance() < .5f) Color(0xff85e3bb) else Color(0xff116949)
internal val Lilac: Color @Composable get() = MaterialTheme.colorScheme.secondaryContainer
internal val Line: Color @Composable get() = MaterialTheme.colorScheme.outlineVariant
internal val Bright = Color(0xffffe5a0)
internal val Paper: Color @Composable get() = MaterialTheme.colorScheme.background

@Composable
internal fun Label(text:String, size:Int=20, color:Color=Navy, bold:Boolean=false, mod:Modifier=Modifier) {
    Text(text,mod,fontSize=size.sp,lineHeight=(size*1.34f).sp,color=color,
        fontWeight=if(bold) FontWeight.Bold else FontWeight.Medium)
}

@Composable
internal fun Tile(
    mod:Modifier=Modifier, bg:Color=MaterialTheme.colorScheme.surface, border:Color=Line, round:Int=19,
    onTap:(()->Unit)?=null, content:@Composable BoxScope.()->Unit
) {
    val shape=RoundedCornerShape(round.dp)
    val source=remember { MutableInteractionSource() }
    val down by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if(down) .968f else 1f,tween(80),label="button")
    val view=LocalView.current
    val click=if(onTap==null) Modifier else Modifier.clickable(source,ripple(),role=Role.Button) {
        view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
        onTap()
    }
    val shadow=when {
        bg==Bright -> Color(0xffdda513)
        border==Bright -> Color(0xffebc843)
        else -> Line
    }
    Box(mod.graphicsLayer { scaleX=scale;scaleY=scale }
        .clip(shape).background(shadow).padding(top=if(down) 3.dp else 0.dp,bottom=if(down) 0.dp else 3.dp)
        .clip(shape).background(bg).border(if(border==Line) 1.dp else 2.dp,border,shape)
        .then(click),contentAlignment=Alignment.Center,content=content)
}

@Composable
internal fun Action(text:String,mod:Modifier=Modifier,main:Boolean=true,click:()->Unit) {
    val palette = MaterialTheme.colorScheme
    val colors = if (main) ButtonDefaults.buttonColors() else ButtonDefaults.buttonColors(
        containerColor = palette.surface, contentColor = palette.primary)
    Button(onClick = click, modifier = mod.fillMaxWidth().heightIn(min = 58.dp),
        colors = colors, border = if (main) null else BorderStroke(1.dp, palette.outlineVariant)) {
        Text(text, fontSize = 20.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f, fill = false))
        if (main) Icon(Icons.Default.ArrowForward, null, Modifier.padding(start = 8.dp))
    }
}

@Composable
internal fun Top(previous:String,back:()->Unit,read:()->Unit) {
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
        if(previous.isBlank()) Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically) {
            com.silverlingo.app.ui.ChunsikMascot(Modifier.size(42.dp))
            Spacer(Modifier.width(8.dp));Label("춘식이",23,Navy,true)
        } else TextButton(back,modifier=Modifier.weight(1f,fill=false).heightIn(min=50.dp),contentPadding=PaddingValues(0.dp)) {
            Icon(Icons.Default.ChevronLeft,null,Modifier.size(28.dp),tint=Navy)
            Label(previous,18,Navy,true)
        }
        OutlinedButton(read,Modifier.heightIn(min=48.dp),colors=ButtonDefaults.outlinedButtonColors(containerColor=MaterialTheme.colorScheme.surface),
            contentPadding=PaddingValues(horizontal=13.dp)) {
            Icon(Icons.Default.VolumeUp,null,tint=Navy);Spacer(Modifier.width(6.dp));Label("듣기",18,Navy,true)
        }
    }
}

@Composable
internal fun Meter(done:Int,total:Int,bar:Color=Green) {
    val progress by animateFloatAsState(done.toFloat()/total.coerceAtLeast(1),label="progress")
    Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Line)
        .semantics { progressBarRangeInfo=ProgressBarRangeInfo(progress,0f..1f) }) {
        Box(Modifier.fillMaxWidth(progress).fillMaxHeight().clip(CircleShape).background(bar))
    }
}

@Composable
internal fun Ribbon(current:Int) {
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        listOf("먼저 보기","따라 하기","혼자 하기").forEachIndexed { i,text ->
            Column(Modifier.weight(1f).semantics { selected=i==current },horizontalAlignment=Alignment.CenterHorizontally) {
                Label(if(i<current) "✓ $text" else text,17,when{ i<current->Green;i==current->Navy;else->Muted },true)
                Spacer(Modifier.height(7.dp))
                Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(when {
                    i<current -> Green; i==current -> Bright; else -> Line
                }))
            }
        }
    }
}

@Composable
internal fun Notice(text:String,ok:Boolean) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
        .background(if(ok) Color(0xffd9f4e8) else Color(0xffffefcd)).padding(14.dp)
        .semantics { liveRegion=LiveRegionMode.Polite },horizontalArrangement=Arrangement.spacedBy(9.dp),
        verticalAlignment=Alignment.CenterVertically) {
        val ink=if(ok) Color(0xff116949) else Color(0xff754009)
        Icon(if(ok) Icons.Default.CheckCircle else Icons.Default.Lightbulb,null,tint=ink)
        Label(text,19,ink,true)
    }
}
@Composable
internal fun Medal() {
    Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center) {
        Image(painterResource(R.drawable.learn_medal),null,Modifier.size(130.dp))
    }
}
