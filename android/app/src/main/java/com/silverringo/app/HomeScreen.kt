package com.silverringo.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.silverringo.app.ui.theme.SilverRingoTheme
import kotlinx.coroutines.launch
import androidx.compose.foundation.Image
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import com.silverlingo.app.R

import com.silverlingo.app.ui.theme.AmberAccent

internal val Navy = Color(0xFF061641)
internal val examples = listOf(
    "글씨가 너무 작아요" to "가", "전화 소리가 안 나요" to "🔊",
    "키오스크를 배우고 싶어요" to "🛍️", "화면이 너무 어두워요" to "☀️",
    "병원 접수를 도와주세요" to "🏥",
    "화면이 자꾸 꺼져요" to "⏱️", "아이콘이 너무 작아요" to "🔍"
)
private val Yellow = AmberAccent

/** 호스트 화면에서 두 콜백에 각 시스템의 진입 동작을 연결합니다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onLearnClick: () -> Unit,
    onGuideClick: () -> Unit,
    modifier: Modifier = Modifier,
    questions: List<Int> = examples.indices.take(3),
    onChatClick: (String) -> Unit = {}
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(Modifier.widthIn(max = 340.dp)) {
                Text("Silver Ringo", Modifier.padding(24.dp), fontSize = 26.sp, fontWeight = FontWeight.Bold)
                HorizontalDivider()
                listOf("홈", "IT 기능 배우기", "생활 가이드", "AI 도우미").forEachIndexed { index, label ->
                    NavigationDrawerItem(
                        label = { Text(label, fontSize = 20.sp) },
                        selected = index == 0,
                        onClick = {
                            scope.launch {
                                drawerState.close()
                                when (index) { 1 -> onLearnClick(); 2 -> onGuideClick(); 3 -> onChatClick("") }
                            }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    ) {

        Scaffold(
            modifier = modifier,
            containerColor = Navy,
            bottomBar = { MainTabs("home", onLearnClick, {}, onGuideClick) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Silver Ringo", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Color.White) },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Canvas(Modifier.size(26.dp).semantics { contentDescription = "전체 메뉴" }) {
                                for (y in listOf(.2f, .5f, .8f))
                                    drawLine(Color.White, Offset(0f, size.height*y), Offset(size.width, size.height*y), 3.dp.toPx(), StrokeCap.Round)
                            }
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Navy)
                )
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).background(Color.White).verticalScroll(rememberScrollState())) {
                Box(Modifier.fillMaxWidth()) {
                    Canvas(Modifier.matchParentSize()) {
                        val w = size.width
                        val h = size.height
                        drawRect(Brush.verticalGradient(listOf(Navy, Color(0xFF0B3984), Navy)))
                        for (i in 1..26) {
                            val x = w * ((i*37)%100)/100
                            val y = h * ((i*13)%64)/100
                            if (x < .56f*w && y > .12f*h && y < .48f*h) continue
                            drawCircle(if(i%3==0) Yellow else Color.White, (if(i%4==0) 2.dp else 1.dp).toPx(), Offset(x,y))
                        }
                        drawPath(Path().apply {
                            moveTo(0f,h*.62f)
                            cubicTo(w*.25f,h*.38f,w*.32f,h*.9f,w*.69f,h*.55f)
                            lineTo(w,h*.63f); lineTo(w,h); lineTo(0f,h); close()
                        }, Brush.verticalGradient(listOf(Color(0xFF236AC5), Navy), h*.48f,h*.84f))
                    }
                    Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("무엇을\n도와드릴까요?", Modifier.weight(1.15f), color = Color.White,
                                fontSize = 24.sp, lineHeight = 34.sp, fontWeight = FontWeight.ExtraBold)
                            Image(painterResource(R.drawable.home_ringo), "링고 도우미 마스코트",
                                Modifier.weight(1f).aspectRatio(1f))
                        }
                        Button(onClick = { onChatClick("") }, modifier = Modifier.fillMaxWidth().heightIn(min = 68.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Yellow, contentColor = Navy),
                            contentPadding = PaddingValues(10.dp)) {
                            Canvas(Modifier.size(30.dp)) {
                                drawOval(Navy, size = size.copy(height = size.height*.85f))
                                drawPath(Path().apply { moveTo(4.dp.toPx(),size.height); lineTo(size.width*.23f,size.height*.56f); lineTo(size.width*.55f,size.height*.7f); close() },Navy)
                                for (x in listOf(.28f,.5f,.72f)) drawCircle(Yellow,2.dp.toPx(),Offset(size.width*x,size.height*.42f))
                            }
                            Spacer(Modifier.width(10.dp))
                            Text("AI 도우미와 대화하기", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
                Column(Modifier.fillMaxWidth().background(Navy).background(Color.White, RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("이런 것도 물어보세요", Modifier.padding(vertical = 6.dp), color = Navy, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    questions.forEachIndexed { index, id ->
                        val (question, icon) = examples[id]
                        Surface(onClick = { onChatClick(question) }, color = Color.White, contentColor = Navy,
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD4DBE7)), shape = RoundedCornerShape(18.dp)) {
                            Row(Modifier.fillMaxWidth().heightIn(min = 76.dp).padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                val tint = listOf(Color(0xFFC8ECFF), Color(0xFFFFDFE7), Color(0xFFC9F7E7))[index]
                                Box(Modifier.size(48.dp).background(tint, androidx.compose.foundation.shape.CircleShape), contentAlignment = Alignment.Center) {
                                    Text(icon, fontSize = 25.sp, fontWeight = FontWeight.Black)
                                }
                                Text(question, Modifier.weight(1f), fontSize = 19.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold)
                                Text("〉", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MainTabs(active: String, learn: () -> Unit, home: () -> Unit, guide: () -> Unit) {
    Column(Modifier.background(Color.White).navigationBarsPadding()) {
        HorizontalDivider()
        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
            listOf(Triple("learning","배우기",learn), Triple("home","홈",home), Triple("guide","가이드",guide)).forEach { (key,label,click) ->
                val selected = key == active
                Box(Modifier.weight(1f).selectable(selected, role = Role.Tab, onClick = click), contentAlignment = Alignment.Center) {
                    Column(Modifier.background(if (selected) Yellow else Color.Transparent, RoundedCornerShape(32.dp))
                        .padding(horizontal = 18.dp, vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Canvas(Modifier.size(30.dp)) {
                            val w = size.width
                            val stroke = Stroke(2.4.dp.toPx(), join = androidx.compose.ui.graphics.StrokeJoin.Round)
                            when(key) {
                                "home" -> drawPath(Path().apply {
                                    moveTo(.04f*w,.45f*w); lineTo(.5f*w,.04f*w); lineTo(.96f*w,.45f*w)
                                    lineTo(.85f*w,.45f*w); lineTo(.85f*w,.94f*w); lineTo(.6f*w,.94f*w)
                                    lineTo(.6f*w,.63f*w); lineTo(.4f*w,.63f*w); lineTo(.4f*w,.94f*w)
                                    lineTo(.15f*w,.94f*w); lineTo(.15f*w,.45f*w); close()
                                }, Navy)
                                "learning" -> for (side in listOf(-1,1)) drawPath(Path().apply {
                                    val edge = w*(.5f+.44f*side)
                                    moveTo(.5f*w,.22f*w); quadraticBezierTo(w*(.5f+.2f*side),.04f*w,edge,.15f*w)
                                    lineTo(edge,.83f*w); quadraticBezierTo(w*(.5f+.2f*side),.73f*w,.5f*w,.92f*w); close()
                                },Navy,style=stroke)
                                else -> {
                                    drawCircle(Navy,w*.44f,style=stroke)
                                    drawPath(Path().apply {
                                        moveTo(.74f*w,.26f*w); lineTo(.58f*w,.58f*w); lineTo(.26f*w,.74f*w); lineTo(.42f*w,.42f*w); close()
                                    },Navy)
                                }
                            }
                        }
                        Text(label, color = Navy, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                }
            }
        }
    }
}
