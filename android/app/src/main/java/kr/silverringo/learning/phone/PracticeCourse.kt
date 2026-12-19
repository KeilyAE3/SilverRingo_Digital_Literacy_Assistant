package kr.silverringo.learning.phone

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import kr.silverringo.learning.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.delay

internal val LocalHit = compositionLocalOf { false }

internal enum class Phase { TEACH, GUIDE, CHOOSE, FINAL, DONE }

internal data class Progress(val phase: Phase = Phase.TEACH, val index:Int = 0) {
    fun advance(last: Int): Progress = when (phase) {
        Phase.TEACH -> if(index==last) Progress(Phase.GUIDE) else copy(index=index+1)
        Phase.GUIDE -> if(index==last) Progress(Phase.CHOOSE) else copy(index=index+1)
        Phase.CHOOSE -> Progress(Phase.FINAL)
        Phase.FINAL -> if(index==last) Progress(Phase.DONE) else copy(index=index+1)
        Phase.DONE -> this
    }
    fun previous(last: Int): Progress? = when {
        index>0 -> copy(index=index-1)
        phase==Phase.GUIDE -> Progress(Phase.TEACH,last)
        phase==Phase.FINAL -> Progress(Phase.CHOOSE)
        phase==Phase.CHOOSE -> Progress(Phase.GUIDE)
        else -> null
    }
}

@Composable
internal fun PracticeCourse(lesson: Lesson, exit: () -> Unit, fromChat: Boolean = false, save: (String) -> Unit) {
    val prefs=LocalContext.current.getSharedPreferences("sr_learning",0)
    val resume=lesson.key+".resume"
    val saved=remember(lesson.key) {
        prefs.getString(resume,null)?.split(",")?.mapNotNull { it.toIntOrNull() }
            ?.takeIf { it.size==5 && it[0] in 0 until Phase.DONE.ordinal && it[1] in lesson.steps.indices }
            ?: listOf(0,0,0,0,0)
    }
    var phase by rememberSaveable(lesson.id) { mutableStateOf(Phase.entries[saved[0]]) }
    var index by rememberSaveable { mutableIntStateOf(saved[1]) }
    var hints by rememberSaveable { mutableIntStateOf(saved[2]) }
    var errors by rememberSaveable { mutableIntStateOf(saved[3]) }
    var actions by rememberSaveable { mutableIntStateOf(saved[4]) }
    LaunchedEffect(phase,index,hints,errors,actions) {
        if(phase==Phase.DONE) prefs.edit().remove(resume).apply()
        else prefs.edit().putString(resume,listOf(phase.ordinal,index,hints,errors,actions).joinToString(",")).apply()
    }
    var evidence by rememberSaveable { mutableStateOf("") }
    val speak = rememberPhoneSpeaker()
    val pos = Progress(phase,index)
    val step = lesson.steps[index]
    val last = lesson.steps.lastIndex
    val active = phase==Phase.GUIDE || phase==Phase.FINAL
    fun go(to:Progress?) {
        if(to==null) { exit(); return }
        phase=to.phase
        index=to.index
    }
    fun finish(proof:String) {
        if(phase==Phase.DONE) return
        evidence=proof
        go(Progress(Phase.DONE))
        save(JSONObject().put("schemaVersion",1).put("topicId","smartphone")
            .put("weekId",lesson.week).put("lessonId",lesson.id).put("passed",true)
            .put("mode","test").put("courseVersion",1).put("completionEvidence",proof)
            .put("hints",hints).put("mistakes",errors).put("actions",actions).toString())
    }
    fun back() = if(phase==Phase.DONE) exit() else go(pos.previous(last))
    BackHandler { back() }
    key(phase,index) {
        var value by rememberSaveable { mutableStateOf("") }
        var feedback by rememberSaveable { mutableStateOf("") }
        var help by rememberSaveable { mutableStateOf(false) }
        val guided=phase!=Phase.FINAL || help
        val scroll=rememberScrollState()
        val keyboard=androidx.compose.ui.platform.LocalFocusManager.current
        val view=LocalView.current
        var hit by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(hit) {
            if(hit) {
                delay(550)
                val next=pos.advance(last)
                if(next.phase==Phase.DONE) finish("simulation_final") else go(next)
            }
        }
        val tap: (String)->Unit = tap@{ id ->
            if(hit || phase!=pos.phase || index!=pos.index) return@tap
            keyboard.clearFocus()
            actions++
            if(step.accepts(id,value)) {
                hit=true
                feedback=""
                view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
            } else {
                errors++
                feedback=when {
                    id=="주소" -> "모르는 사람이 보낸 주소는 열지 마세요."
                    id==step.action && step.input.isNotEmpty() -> "‘${step.input}’라고 써 보세요."
                    id=="광고 상품" -> "상품 광고예요. 다른 버튼을 찾아보세요."
                    guided -> step.guide
                    else -> "다시 해 보세요. 어려우면 도움말을 눌러요."
                }
            }
        }
        val info=when {
            phase==Phase.DONE -> lesson.result
            phase==Phase.CHOOSE || !guided -> lesson.goal
            else -> step.guide
        }
        Column(Modifier.fillMaxSize().imePadding().padding(16.dp,8.dp),
            verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Top(if (fromChat) "채팅" else "수업 목록",exit) { speak(feedback.ifBlank { info }) }
            Column(Modifier.weight(1f).verticalScroll(scroll),verticalArrangement=Arrangement.spacedBy(13.dp)) {
                Label(lesson.title,25,Navy,true,Modifier.semantics { heading() })
                if(active || phase==Phase.TEACH) {
                    Ribbon(when(phase) {Phase.TEACH -> 0;Phase.GUIDE -> 1;else -> 2})
                    val mode=if(active) "직접 눌러 보세요" else "먼저 살펴보세요"
                    Label("${index+1} / ${lesson.steps.size}   $mode",18,Muted,true)
                    Label(info,23,Navy,true)
                    if(phase==Phase.TEACH) {
                        step.example()?.let { example ->
                            Tile(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(8.dp)) { LessonExample(example,step.guide) }
                            }
                        } ?: Label(lesson.explanation,20,Muted)
                    } else {
                        val frame=PracticeFrame(lesson,step,guided,value,{value=it},tap)
                        val shot=step.example()?.photo
                        CompositionLocalProvider(LocalHit provides hit) {
                            if(shot==null) frame.Display() else frame.Recorded(shot)
                        }
                    }
                } else if(phase==Phase.CHOOSE) {
                    Ribbon(2)
                    Notice("따라 하기를 마쳤어요.",true)
                    Label(lesson.goal,22)
                    Action("연습 화면에서 혼자 하기"){go(pos.advance(last))}
                    if(lesson.id=="photo" || lesson.id=="movie") {
                        RealCamera(lesson.id=="movie") { finish("camera_result") }
                    }
                    Action("다시 따라 하기",main=false){go(Progress(Phase.GUIDE))}
                } else {
                    Medal()
                    Label("잘하셨어요!",28,Navy,true)
                    if (lesson.id=="smile") LessonExample(Example(Screen.SENT, Demo.STICKER), "인사를 보냈어요.")
                    if (lesson.id=="hello") RecordedScreen(Screen.HI, "안녕하세요!")
                    if (lesson.id=="group") RecordedScreen(Screen.MENU, "세 명의 대화방", false)
                    Notice(when {
                        evidence=="camera_result" -> "카메라에서 촬영을 마쳤어요."
                        lesson.id=="source" -> "올린 사람과 시기를 확인했어요."
                        else -> lesson.result
                    },true)
                    Action(if (fromChat) "채팅으로 돌아가기" else "수업 목록으로",click=exit)
                    Action("다시 배우기",main=false){hints=0;errors=0;actions=0;evidence="";go(Progress())}
                }
            }
            if(hit) Notice("맞아요!",true)
            else if(feedback.isNotBlank()) Notice(if(feedback==info) "한 번 더 해 보세요." else feedback,false)
            if(phase!=Phase.DONE) Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                if(phase!=Phase.TEACH || index>0) Action("이전으로",Modifier.weight(1f),false){back()}
                if(phase==Phase.TEACH) Action(if(index==last) "따라 하기 시작" else "다음 설명",Modifier.weight(1.6f)) { go(pos.advance(last)) }
                if(phase==Phase.FINAL) Action(if(help) "도움말 닫기" else "도움말",Modifier.weight(1f),false) {
                    if(!help) hints++
                    feedback=""
                    help=!help
                }
            }
        }
    }
}
