package kr.silverringo.learning.phone

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.sp
import com.silverlingo.app.R

internal val Ink = Color(0xff151932)
internal val Gold = Color(0xffffdb38)
internal val Sky = Color(0xffc0d7e8)

@Composable
internal fun Picture(modifier: Modifier = Modifier) {
    Image(painterResource(R.drawable.sr_flower),
        "꽃 사진", modifier.background(Color.White),
        contentScale = ContentScale.Crop)
}

// Additional controls for screens not captured in the recording.
internal class PracticeFrame(
    val lesson: Lesson, val step: Step, val highlight: Boolean,
    val input: String, val edit: (String) -> Unit, val tap: ((String) -> Unit)?
) {
    val scene get() = step.scene
    @Composable
    fun control(
        action: String, mod: Modifier = Modifier, color: Color = Color.White,
        shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(14.dp),
        content: @Composable () -> Unit
    ) {
        val marked = highlight && action == step.action
        val outline = if (marked) Modifier.border(4.dp, Gold, shape).padding(4.dp)
            .border(3.dp, Ink, shape) else Modifier
        val touch = if (tap == null) Modifier else Modifier.testTag("practice:$action").clickable(role=Role.Button) { tap.invoke(action) }
        Box(mod.heightIn(min=56.dp).then(outline).clip(shape).background(color)
            .then(touch).padding(8.dp), contentAlignment = Alignment.Center) { content() }
    }

    @Composable
    fun button(action: String, mod: Modifier = Modifier.fillMaxWidth(), text: String = action,
               color: Color = Color.White, ink: Color = Ink) {
        control(action,mod,color) { Text(text, color=ink, fontSize=20.sp) }
    }

    @Composable
    fun symbol(action: String, icon: ImageVector, bg: Color = Color.White, ink: Color = Ink) {
        control(action,Modifier.size(62.dp),bg,CircleShape) {
            Icon(icon,action,Modifier.size(34.dp),tint=ink)
        }
    }

    @Composable
    fun field(label: String, mod: Modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(value=input,onValueChange={edit(it.take(60))},enabled=tap!=null,
            label={Text(label,fontSize=17.sp)},singleLine=true,modifier=mod,
            textStyle=LocalTextStyle.current.copy(fontSize=21.sp,color=Ink),
            colors=OutlinedTextFieldDefaults.colors(focusedContainerColor=Color.White,
                unfocusedContainerColor=Color.White,unfocusedBorderColor=Ink,unfocusedLabelColor=Ink))
    }
}

@Composable
internal fun PracticeFrame.Display() {
    val bg = when(lesson.week) {
        2 -> Color(0xff18181b)
        3,4 -> Sky
        else -> Color.White
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(bg).padding(12.dp),
        verticalArrangement=Arrangement.spacedBy(10.dp), horizontalAlignment=Alignment.CenterHorizontally) {
        when (lesson.week) {
            2 -> Camera()
            3,4 -> Chat()
            5 -> Videos()
        }
    }
}
