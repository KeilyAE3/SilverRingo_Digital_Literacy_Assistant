package kr.silverringo.learning.phone

import androidx.activity.compose.BackHandler
import kr.silverringo.learning.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Teaching -> guided exercise -> separate final assessment, with distinct completion evidence. */
@Composable
fun PhonePracticeScreen(lesson: PhoneLesson,onExit: () -> Unit,fromChat: Boolean = false,onCompleted: (PhoneState) -> Unit) {
    val prefs=LocalContext.current.getSharedPreferences("sr_learning",0)
    val resume="smartphone.week1.${lesson.id}.resume"
    val cards=teachingCards(lesson)
    var phase by rememberSaveable(lesson.id) { mutableStateOf(prefs.getString(resume,null)
        ?.takeIf { it=="guidedIntro" || it=="finalIntro" } ?: "teach") }
    var page by rememberSaveable(lesson.id) { mutableIntStateOf(prefs.getInt("$resume.page",0).coerceIn(cards.indices)) }
    var reported by rememberSaveable(lesson.id) { mutableStateOf(false) }
    var outcome by rememberSaveable(lesson.id,stateSaver=phoneSaver) { mutableStateOf(PhoneState(lesson)) }
    var guidedHints by rememberSaveable(lesson.id) { mutableIntStateOf(0) }
    val callback by rememberUpdatedState(onCompleted)
    val speak=rememberPhoneSpeaker()
    LaunchedEffect(phase,page) {
        // Never reopen an external app or persist typed messages on resume.
        val checkpoint=when(phase) {
            "guided","guidedDevice" -> "guidedIntro"
            "finalSim","finalDevice" -> "finalIntro"
            else -> phase
        }
        if(phase=="result") prefs.edit().remove(resume).remove("$resume.page").apply()
        else prefs.edit().putString(resume,checkpoint).putInt("$resume.page",page).apply()
    }
    val back: () -> Unit = {
        when(phase) {
            "teach" -> if(page>0) page-- else onExit()
            "guided", "guidedDevice" -> phase="guidedIntro"
            "finalSim", "finalDevice" -> phase="finalIntro"
            "finalIntro" -> phase="guidedIntro"
            "guidedIntro" -> phase="teach"
            else -> onExit()
        }
    }
    BackHandler(onBack=back)
    LaunchedEffect(phase) { if(phase=="result" && !reported) { callback(outcome);reported=true } }
    fun finish(s: PhoneState) { outcome=s.copy(hints=s.hints+guidedHints);phase="result" }
    if(phase=="guided") {
        GuidedSimulationScreen(lesson,onExit={phase="guidedIntro"},onCompleted={guidedHints=it.hints;phase="finalIntro"},guided=true);return
    }
    if(phase=="finalSim") {
        GuidedSimulationScreen(lesson,onExit={phase="finalIntro"},onCompleted={finish(it.copy(evidence="simulation_final"))},guided=false);return
    }
    if(phase=="guidedDevice" || (phase=="finalDevice" && lesson==PhoneLesson.SETTINGS)) {
        DeviceSettingsPractice(guided=phase=="guidedDevice",onFinished={ evidence ->
            if(phase=="guidedDevice") phase="finalIntro" else finish(PhoneState(lesson,stage=lesson.guides.size,guided=false,evidence=evidence))
        },onBack=back);return
    }
    if(phase=="finalDevice") {
        ExternalAppPractice(lesson,onFinished={evidence -> finish(PhoneState(lesson,stage=lesson.guides.size,guided=false,evidence=evidence))},onBack=back);return
    }
    val scroll=rememberScrollState()
    LaunchedEffect(phase,page) { scroll.scrollTo(0) }
    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(18.dp,10.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        Top(if (fromChat) "채팅" else "수업 목록",onExit) {
            speak(when(phase) {
                "teach" -> cards[page].title+". "+cards[page].text
                "result" -> "교육과 최종 실습을 완료했어요!"
                else -> lesson.task
            })
        }
        Label(lesson.title,26,Navy,true)
        if(phase!="result") Ribbon(when(phase) { "teach" -> 0; "guidedIntro" -> 1; else -> 2 })
        when(phase) {
            "teach" -> {
                val card=cards[page]
                Label("${page+1} / ${cards.size}   먼저 살펴보세요",18,Muted,true)
                Tile(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                        Label(card.title,24,Navy,true)
                        Label(card.text,21)
                        card.image?.let { LessonExample(Example(it,card.demo,card.detail),card.title) }
                    }
                }
                Action(if(page<cards.lastIndex) "다음 설명" else "배웠어요 · 따라 연습으로") {
                    if(page<cards.lastIndex) page++ else phase="guidedIntro"
                }
            }
            "guidedIntro" -> {
                Label("안내를 보며 따라 해 보세요.",23,Navy,true)
                if(lesson==PhoneLesson.SETTINGS) Action("내 휴대폰 버튼으로 연습") { phase="guidedDevice" }
                Action("가상 화면에서 따라 연습",main=lesson!=PhoneLesson.SETTINGS) { phase="guided" }
                if(lesson!=PhoneLesson.SETTINGS) Label("연습 화면에서는 실제로 전송하거나 저장하지 않아요.",18,Muted)
            }
            "finalIntro" -> {
                Notice("따라 연습을 마쳤어요!",true)
                Label("이번에는 혼자 해 보세요.",22,Navy,true)
                Action("가상 화면에서 최종 실습") { phase="finalSim" }
                Action(if(lesson==PhoneLesson.SETTINGS) "내 휴대폰에서 최종 실습" else "실제 기본 앱에서 최종 실습",main=false) { phase="finalDevice" }
                if(lesson==PhoneLesson.CALLS || lesson==PhoneLesson.MESSAGES)
                    Label("실제 전화나 문자는 상대방과 약속한 뒤 연습하세요.",18,Muted)
            }
            "result" -> {
                Medal()
                Notice("교육과 최종 실습을 완료했어요!",true)
                Action(if (fromChat) "채팅으로 돌아가기" else "1주차 학습 목록",click=onExit)
                Action("처음부터 다시 배우기",main=false) { page=0;phase="teach";reported=false;guidedHints=0;outcome=PhoneState(lesson) }
            }
        }
        if(phase!="result" && (phase!="teach" || page>0)) Action("이전으로",main=false,click=back)
    }
}
