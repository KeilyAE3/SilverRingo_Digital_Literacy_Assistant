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
import androidx.compose.ui.draw.drawBehind
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.lazy.LazyColumn
import org.json.JSONObject
/** Stable host interface. Routes are owned by C, root navigation remains unchanged. */
@Composable
fun LearningEntry(onExit: () -> Unit, onResult: (String) -> Unit = {}, initialTopic: String = "", bottomBar: @Composable () -> Unit = {}) {
    LearningHubContent(onExit, onResult, initialTopic, bottomBar)
}

@Composable
private fun LearningHubContent(onExit: () -> Unit, onResult: (String) -> Unit, initialTopic: String, bottomBar: @Composable () -> Unit) {
    val entryWeek = initialTopic.substringBefore(":").removePrefix("week").toIntOrNull()?.takeIf { it in 1..phoneWeeks.size }
    var topic by rememberSaveable { mutableStateOf(when {
        entryWeek != null -> "phone"
        initialTopic == "payment" -> "kiosk"
        initialTopic in setOf("icons", "quick", "kiosk") -> initialTopic
        else -> ""
    }) }
    var week by rememberSaveable { mutableIntStateOf(entryWeek ?: 0) }
    val requested = initialTopic.substringAfter(":", "")
    val direct = phoneWeeks.firstOrNull { it.number == entryWeek && requested in it.ids }
    var lessonId by rememberSaveable { mutableStateOf(if (direct != null) requested else "") }
    val prefs = LocalContext.current.getSharedPreferences("sr_learning", Context.MODE_PRIVATE)
    LaunchedEffect(initialTopic) {
        if (direct != null) prefs.edit().putInt("recent.week", direct.number)
            .putString("recent.lesson", requested).apply()
    }
    var revision by remember { mutableIntStateOf(0) }
    val back: () -> Unit = {
        when { direct != null -> onExit(); lessonId.isNotEmpty() -> lessonId = ""; entryWeek != null -> onExit(); week != 0 -> week = 0; topic.isNotEmpty() -> topic = ""; else -> onExit() }
    }
    BackHandler(onBack = back)
    if (topic.isEmpty()) {
        LearningRoot(prefs, bottomBar, back, { topic=it }) { w,id ->
            topic="phone"; week=w; lessonId=id
        }
        return
    }
    LearningTheme {
        if (topic == "icons" || topic=="quick") { IconCourse(startNow=topic=="quick", fromChat=initialTopic == topic) { if (initialTopic == topic) onExit() else topic = "" }; return@LearningTheme }
        if (topic == "kiosk") { KioskLearningEntry(payment = initialTopic == "payment", onExit = { if (initialTopic == "kiosk" || initialTopic == "payment") onExit() else topic = "" }, onResult = onResult); return@LearningTheme }
        if (lessonId.isNotEmpty()) {
            if (week > 1) {
                val course = practiceCatalog.first { it.week == week && it.id == lessonId }
                PracticeCourse(course, back, fromChat = direct != null) { result ->
                    prefs.edit().putBoolean("${course.key}.done",true)
                        .putString("${course.key}.result",result).apply()
                    revision++
                    onResult(result)
                }
                return@LearningTheme
            }
            val lesson = PhoneLesson.fromId(lessonId)
            PhonePracticeScreen(lesson, onExit = back, fromChat = direct != null, onCompleted = { state ->
                if (state.complete && state.lesson == lesson) {
                    val result = JSONObject().put("schemaVersion", 1).put("topicId", "smartphone")
                        .put("weekId", 1).put("lessonId", lesson.id).put("passed", true)
                        .put("mode", if (state.guided) "learn" else "test")
                        .put("completionEvidence", state.evidence).put("courseVersion", 3)
                        .put("hints", state.hints).put("mistakes", state.mistakes).put("actions", state.actions)
                    prefs.edit().putBoolean("smartphone.week1.${lesson.id}.done", true)
                        .putString("smartphone.week1.${lesson.id}.result", result.toString()).apply()
                    revision++
                    onResult(result.toString())
                }
            })
            return@LearningTheme
        }
        val speak=rememberPhoneSpeaker()
        fun done(w:Int,id:String)=prefs.getBoolean("smartphone.week$w.$id.done",false)
        fun open(w:Int,id:String) {
            prefs.edit().putInt("recent.week",w).putString("recent.lesson",id).apply()
            topic="phone";week=w;lessonId=id
        }
        key(topic,week,revision) {
            val recent=phoneWeeks.find { it.number==prefs.getInt("recent.week",0) }
            val recentIndex=recent?.ids?.indexOf(prefs.getString("recent.lesson","").orEmpty()) ?: -1
            val total=phoneWeeks.sumOf { it.ids.size }
            val completed=phoneWeeks.sumOf { w -> w.ids.count { done(w.number,it) } }
            val selectedWeek=phoneWeeks.getOrNull(week-1)
            val name=selectedWeek?.title ?: "스마트폰 교육"
            val count=selectedWeek?.ids?.count {done(week,it)} ?: completed
            val courseTotal=selectedWeek?.ids?.size ?: total
            val current=if(recent!=null && recent.number==week && recentIndex>=0 && !done(week,recent.ids[recentIndex]))
                recentIndex else selectedWeek?.ids?.indexOfFirst { !done(week,it) } ?: -1
            Column(Modifier.fillMaxSize()) {
                LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(18.dp,12.dp),
                    verticalArrangement=Arrangement.spacedBy(14.dp)) {
                    item { Top(if(entryWeek != null) "채팅" else if(week==0) "배움터" else "주차 선택",back) {
                        speak(name+". "+when {
                            selectedWeek!=null -> selectedWeek.lessons.joinToString(". ")
                            else -> phoneWeeks.joinToString(". ") { "${it.number}주차, ${it.title}" }
                        })
                    } }
                    item { Column {
                        if(week!=0) Label("${week}주차",19,Muted,true)
                        Label(name,30,Navy,true,Modifier.semantics { heading() })
                    } }
                        item { Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                                Label("전체 ${courseTotal}개 수업",18);Label("${count}개 완료",18,Green,true)
                            }
                            Meter(count,courseTotal)
                        } }
                        if(selectedWeek==null) phoneWeeks.forEach { w ->
                            val n=w.ids.count{ done(w.number,it) }
                            item { HubCard(listOf(0,3,4,5,6)[w.number-1],"${w.number}주차 · ${w.title}",
                                "${w.ids.size}개 중 ${n}개 완료",n,w.ids.size,n in 1 until w.ids.size) { week=w.number } }
                        } else selectedWeek.lessons.forEachIndexed { index,title ->
                            val id=selectedWeek.ids[index]
                            val finished=done(week,id)
                            val active=index==current
                            item {
                                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),verticalAlignment=Alignment.CenterVertically,
                                    horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                                    val connector = Line
                                    Box(Modifier.width(47.dp).fillMaxHeight().drawBehind {
                                        val mid=size.height/2
                                        drawLine(connector,androidx.compose.ui.geometry.Offset(size.width/2,if(index==0) mid else -9.dp.toPx()),
                                            androidx.compose.ui.geometry.Offset(size.width/2,if(index==selectedWeek.ids.lastIndex) mid else size.height+9.dp.toPx()),4.dp.toPx())
                                    },contentAlignment=Alignment.Center) {
                                        Box(Modifier.size(46.dp).background(if(finished) Green else if(active) Lilac else MaterialTheme.colorScheme.surface,CircleShape)
                                            .border(2.dp,if(finished) Green else if(active) Navy else Line,CircleShape),contentAlignment=Alignment.Center) {
                                            if(finished) Icon(Icons.Default.Check,null,tint=Paper) else Label((index+1).toString(),20,Navy,true)
                                        }
                                    }
                                    HubCard(-1,title,when {
                                        finished -> "완료 · 다시 연습하기"
                                        active && recent?.number==week && recentIndex==index -> "이어서 배우기"
                                        else -> "시작하기"
                                    },active=active,finished=finished) { open(week,id) }
                                }
                            }
                        }
                    item { Action(if(entryWeek != null) "채팅으로 돌아가기" else "이전 목록",main=false,click=back) }
                }
            }
        }
    }
}

@Composable
internal fun Feature(label:String,title:String,sub:String,action:String,go:()->Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(25.dp))
        .background(Brush.horizontalGradient(listOf(Color(0xff263e60),Color(0xff365f91)))).padding(18.dp),
        verticalArrangement=Arrangement.spacedBy(13.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                Label(label,17,Bright,true);Label(title,24,Color.White,true);Label(sub,17,Color.White)
            }
            com.silverlingo.app.ui.ChunsikMascot(Modifier.size(94.dp))
        }
        Action(action,click=go)
    }
}

@Composable
private fun HubCard(icon:Int,title:String,sub:String,n:Int=0,total:Int=0,active:Boolean=false,finished:Boolean=false,click:()->Unit) {
    Tile(Modifier.fillMaxWidth(),if(active) Lilac else MaterialTheme.colorScheme.surface,if(active) MaterialTheme.colorScheme.primary else Line,onTap=click) {
        Row(Modifier.fillMaxWidth().heightIn(min=84.dp).padding(13.dp),
            horizontalArrangement=Arrangement.spacedBy(11.dp),verticalAlignment=Alignment.CenterVertically) {
            if(icon>=0) {
                val art=listOf(R.drawable.learn_phone,R.drawable.learn_kiosk,R.drawable.learn_signs,
                    R.drawable.learn_camera,R.drawable.learn_talk,R.drawable.learn_group,R.drawable.learn_video)
                val tint=listOf(0xffdeedff,0xffffeadb,0xffece6ff,0xffd9f5ec,0xffffea72,0xffffeaca,0xffffe4e7)
                Image(painterResource(art[icon]),null,Modifier.size(53.dp).background(Color(tint[icon]),RoundedCornerShape(15.dp)).padding(6.dp))
            }
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                if(icon>=0 && total>0 && title.contains("주차 · ")) {
                    Label(title.substringBefore(" · "),17,Muted,true)
                    Label(title.substringAfter(" · "),20,Navy,true)
                } else Label(title,20,Navy,true)
                Label(sub,17,if(finished) Green else if(active) MaterialTheme.colorScheme.primary else Muted,active)
                if(total>0) Meter(n,total,if(active) Navy else Green)
            }
            Icon(if(active) Icons.Default.ArrowCircleRight else Icons.Default.ChevronRight,null,
                Modifier.size(if(active) 32.dp else 24.dp),tint=Navy)
        }
    }
}


@Composable
private fun LearningRoot(
    prefs: android.content.SharedPreferences,
    bottomBar: @Composable () -> Unit,
    back: () -> Unit,
    navigate: (String) -> Unit,
    open: (Int, String) -> Unit
) {
    val speak = rememberPhoneSpeaker()
    val recent = phoneWeeks.find { it.number == prefs.getInt("recent.week", 0) }
    val id = prefs.getString("recent.lesson", "").orEmpty()
    val resume = recent != null && id in recent.ids &&
        !prefs.getBoolean("smartphone.week${recent.number}.$id.done", false)
    val course = if (resume) requireNotNull(recent) else phoneWeeks.firstOrNull { w ->
        w.ids.any { !prefs.getBoolean("smartphone.week${w.number}.$it.done", false) }
    } ?: phoneWeeks.first()
    val lessons = course.ids
    val pending = lessons.filterNot { prefs.getBoolean("smartphone.week${course.number}." + it + ".done", false) }
    val done = lessons.size - pending.size
    Column(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                    Text("배움터",Modifier.weight(1f),fontSize=27.sp,fontWeight=FontWeight.Bold)
                    OutlinedButton({speak("스마트폰 교육, 키오스크 배우기, 화면 기호 익히기")}) {
                        Text("듣기",fontSize=18.sp)
                    }
                }
            }
            item { Text("무엇을 배워 볼까요?", fontSize = 23.sp) }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("스마트폰 ${course.number}주차", fontSize = 22.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                                Text("실습 " + done + " / " + lessons.size + " 완료", fontSize = 18.sp)
                            }
                            com.silverlingo.app.ui.ChunsikMascot(Modifier.size(82.dp))
                        }
                        LinearProgressIndicator(progress = done.toFloat()/lessons.size, modifier = Modifier.fillMaxWidth())
                        Button(onClick = {
                            val target = if (resume) id else pending.firstOrNull().orEmpty()
                            if (target.isNotEmpty()) prefs.edit().putInt("recent.week",course.number)
                                .putString("recent.lesson",target).apply()
                            open(course.number,target)
                        }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                            Text(when { resume -> "계속 배우기"; done == 0 -> "처음부터 배우기"; pending.isEmpty() -> "다시 연습하기"; else -> "이어서 배우기" }, fontSize = 20.sp)
                        }
                    }
                }
            }
            item { Text("전체 과정", fontSize = 22.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) }
            item { com.silverlingo.app.ui.MenuRow("스마트폰 교육", "기본 사용법부터 차근차근", 5) { navigate("phone") } }
            item { com.silverlingo.app.ui.MenuRow("키오스크 배우기", "햄버거 주문 연습", 6) { navigate("kiosk") } }
            item { HubCard(2,"화면 기호 익히기","최고 기록 ${prefs.getInt("signs.best.mixed",0)} / 6") { navigate("icons") } }
            item { Action("퀴즈 시작하기") { navigate("quick") } }
            item { TextButton(onClick = back) { Text("학습 나가기", fontSize = 18.sp) } }
        }
        bottomBar()
    }
}
