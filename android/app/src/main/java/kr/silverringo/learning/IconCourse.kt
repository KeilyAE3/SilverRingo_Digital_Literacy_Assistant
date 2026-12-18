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
import androidx.activity.compose.BackHandler
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.saveable.Saver
import kotlin.random.Random
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween

private data class Sign(val name:String,val shape:String,val tip:String,val example:String,val image:ImageVector)
private val signs = listOf(
    Sign("메뉴","가로줄 세 개","가로줄 세 개는 보통 메뉴예요. 여러 기능을 한눈에 볼 때 눌러요.","어떤 기능들이 있는지 목록을 보고 싶어요.",Icons.Filled.Menu),
    Sign("검색","돋보기","돋보기는 원하는 것을 찾는다는 뜻이에요.","지도에서 병원 이름을 찾아보고 싶어요.",Icons.Filled.Search),
    Sign("설정","톱니바퀴","톱니바퀴는 설정이에요. 앱을 쓰는 방식을 바꿀 때 찾아요.","글자 크기를 바꾸려면 어떤 기호부터 찾아볼까요?",Icons.Filled.Settings),
    Sign("소리","스피커 옆에 굽은 선","스피커 옆의 굽은 선은 소리를 뜻해요.","영상 소리가 작아요. 소리와 관련된 기호를 골라 보세요.",Icons.Filled.VolumeUp),
    Sign("재생","오른쪽을 향한 삼각형","삼각형은 음악이나 영상을 시작한다는 뜻이에요.","멈춰 있는 노래를 듣고 싶어요.",Icons.Filled.PlayArrow),
    Sign("일시 정지","세로줄 두 개","세로줄 두 개는 잠시 멈춘다는 뜻이에요.","보고 있는 영상을 잠깐 멈추고 싶어요.",Icons.Filled.Pause),
    Sign("첫 화면","집","집은 첫 화면으로 돌아가는 버튼이에요.","처음 보던 화면으로 돌아갈래요.",Icons.Default.Home),
    Sign("새로고침","둥글게 도는 화살표","지금 보는 내용을 새로 불러와요.","새 글이 올라왔는지 다시 확인할래요.",Icons.Default.Refresh),
    Sign("공유","선으로 이어진 점 세 개","사진이나 글을 다른 사람에게 보낼 수 있어요.","가족에게 사진을 보내고 싶어요.",Icons.Default.Share),
    Sign("좋아요","하트","마음에 든다는 표시를 할 때 눌러요.","친구가 쓴 글에 마음을 전할래요.",Icons.Default.Favorite),
    Sign("삭제","휴지통","필요 없는 것을 지울 때 눌러요.","잘못 찍은 사진을 지우고 싶어요.",Icons.Default.Delete),
    Sign("수정","연필","쓴 내용을 고칠 때 눌러요.","잘못 쓴 이름을 고치고 싶어요.",Icons.Default.Edit),
    Sign("사진 찍기","사진기","사진을 찍을 때 눌러요.","예쁜 꽃을 사진으로 남길래요.",Icons.Default.CameraAlt),
    Sign("음성 입력","마이크","내 목소리로 입력할 때 눌러요.","글자를 치는 대신 말로 입력할래요.",Icons.Default.Mic),
    Sign("알림","종","새 소식을 확인할 때 눌러요.","새로 온 소식을 확인할래요.",Icons.Default.Notifications)
)
private enum class Page { LIST, STUDY, PLAY, RESULT }
private val scoreSaver=Saver<RoundScore,IntArray>(
    save={ intArrayOf(it.index,it.stars,it.streak,it.longest,it.picked,if(it.solved) 1 else 0,*it.missed.toIntArray()) },
    restore={ RoundScore(it[0],it[1],it[2],it[3],it[4],it[5]==1,it.drop(6)) }
)

@Composable
internal fun IconCourse(startNow:Boolean=false,initialSeed:Int?=null,fromChat:Boolean=false,exit:()->Unit) {
    val prefs=LocalContext.current.getSharedPreferences("sr_learning",0)
    val speak=rememberPhoneSpeaker()
    var page by rememberSaveable { mutableStateOf(if(startNow) Page.PLAY else Page.LIST) }
    var group by rememberSaveable { mutableIntStateOf(MIXED) }
    var study by rememberSaveable { mutableIntStateOf(0) }
    var seed by rememberSaveable { mutableIntStateOf(initialSeed ?: Random.nextInt()) }
    var score by rememberSaveable(stateSaver=scoreSaver) { mutableStateOf(RoundScore()) }
    var review by rememberSaveable { mutableStateOf(intArrayOf()) }
    var pending by rememberSaveable { mutableStateOf(prefs.getString("signs.review","").orEmpty()
        .split(",").mapNotNull { it.toIntOrNull() }.filter { it in signs.indices }.distinct().toIntArray()) }
    val deck=remember(group,seed,review) { signDeck(group,signs.size,seed,review.toList()) }
    fun play(type:Int) {
        if(type==REVIEW) review=pending
        group=type
        seed=Random.nextInt()
        score=RoundScore()
        page=Page.PLAY
    }
    fun back() {
        when {
            page==Page.LIST -> exit()
            page==Page.STUDY && study>0 -> study--
            else -> page=Page.LIST
        }
    }
    BackHandler { back() }
    fun finish() {
        val editor=prefs.edit()
        if(group>=0) editor.putBoolean("commonSigns.v1.$group.done",true)
        if(group!=REVIEW) {
            val key=if(group==MIXED) "signs.best.mixed" else "signs.best.$group"
            editor.putInt(key,maxOf(score.stars,prefs.getInt(key,0)))
        }
        pending=((pending.toList()-deck.map { it.answer }.toSet())+score.missed).distinct().toIntArray()
        editor.putString("signs.review",pending.joinToString(",")).apply()
        page=Page.RESULT
    }
    key(page,study,score.index,seed) {
        val scroll=rememberScrollState()
        LaunchedEffect(score.picked) {
            if(page==Page.PLAY && score.picked>=0) { withFrameNanos { }; scroll.animateScrollTo(scroll.maxValue) }
        }
        Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(18.dp,12.dp),
            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(13.dp)) {
            when(page) {
                Page.LIST -> {
                    Top(if (fromChat) "채팅" else "배움터",exit) { speak("화면 기호 익히기. 바로 퀴즈를 풀거나, 세 개씩 먼저 배워 보세요.") }
                    Label("화면 기호 익히기",28,Navy,true,Modifier.fillMaxWidth())
                    Feature("한 판에 6문제","기호 맞히기","최고 기록  별 ${prefs.getInt("signs.best.mixed",0)}개","퀴즈 시작하기"){play(MIXED)}
                    if(pending.isNotEmpty()) Action("헷갈린 기호 ${pending.size}개 다시 풀기",main=false){ play(REVIEW) }
                    Label("세 개씩 배워요",23,Navy,true,Modifier.fillMaxWidth())
                    signs.chunked(SET_SIZE).forEachIndexed { i,set ->
                        Tile(Modifier.fillMaxWidth(),onTap={group=i;study=0;page=Page.STUDY}) {
                            Column(Modifier.padding(14.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                                Row(horizontalArrangement=Arrangement.spacedBy(19.dp)) {
                                    set.forEach { Icon(it.image,null,Modifier.size(44.dp),tint=Navy) }
                                }
                                Label(set.joinToString(" · "){it.name},20,Navy,true)
                                if(prefs.getBoolean("commonSigns.v1.$i.done",false)) Label("완료 · 다시 배우기",17,Green,true)
                            }
                        }
                    }
                }
                Page.STUDY -> {
                    val sign=signs[group*SET_SIZE+study]
                    Top("퀴즈 목록",{page=Page.LIST}) { speak(sign.shape+". "+sign.name+". "+sign.tip) }
                    Label("기호 배우기   ${study+1} / $SET_SIZE",21,Navy,true)
                    Tile(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(22.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                            Icon(sign.image,sign.shape,Modifier.size(118.dp),tint=Navy)
                            Label(sign.name,30,Navy,true)
                            Label(sign.shape,20,Muted)
                            Spacer(Modifier.height(16.dp))
                            Label(sign.tip,22)
                        }
                    }
                    Action(if(study+1==SET_SIZE) "배운 기호로 퀴즈 풀기" else "다음 기호") {
                        if(study+1==SET_SIZE) play(group) else study++
                    }
                    if(study>0) Action("이전 기호",main=false){study--}
                }
                Page.PLAY -> {
                    val q=deck[score.index]
                    val target=signs[q.answer]
                    val names=q.kind==QuestionKind.MEANING
                    val prompt=when(q.kind) {
                        QuestionKind.MEANING -> "이 기호는 무슨 뜻일까요?"
                        QuestionKind.SYMBOL -> "‘${target.name}’ 기호를 찾아보세요."
                        QuestionKind.SITUATION -> target.example
                    }
                    val feedback=when {
                        score.solved -> "정답이에요! "+target.tip
                        score.picked<0 -> ""
                        names -> "다시 골라 보세요. "+target.tip
                        else -> "고른 기호는 ‘${signs[score.picked].name}’예요. 다시 골라 보세요."
                    }
                    Top("퀴즈 목록",{back()}) {
                        val options=q.choices.mapIndexed { i,n -> "${i+1}번, "+if(names) signs[n].name else signs[n].shape }
                        speak(if(score.solved) feedback else feedback+" "+(if(names) target.shape+". " else "")+prompt+" "+options.joinToString(". "))
                    }
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                        Label("${score.index+1} / ${deck.size} 문제",19,Navy,true,Modifier.weight(1f))
                        if(score.streak>=2) Label("${score.streak}연속!",19,Green,true)
                    }
                    Meter(score.index+if(score.solved) 1 else 0,deck.size)
                    Stars(score,deck.size)
                    if(q.kind==QuestionKind.SITUATION) {
                        Label("어떤 기호를 누를까요?",19,Muted,true)
                    }
                    Label(prompt,24,Navy,true,Modifier.semantics { heading() })
                    if(names) Icon(target.image,target.shape,Modifier.size(100.dp),tint=Navy)
                    q.choices.forEachIndexed { i,n ->
                        val chosen=score.picked==n
                        val ink=when { !chosen -> Navy;score.solved -> Color(0xff116949);else -> Color(0xff884000) }
                        val bg=when { !chosen -> androidx.compose.material3.MaterialTheme.colorScheme.surface;score.solved -> Color(0xffdaf6e8);else -> Color(0xffffedd8) }
                        Tile(Modifier.fillMaxWidth().testTag("choice:$n").semantics { selected=chosen },bg,
                            if(chosen) ink else Line,onTap=if(score.solved) null else ({ score=score.answer(q,n) })) {
                            Row(Modifier.fillMaxWidth().heightIn(min=65.dp).padding(10.dp,6.dp),
                                verticalAlignment=Alignment.CenterVertically) {
                                Box(Modifier.size(36.dp).background(Lilac,CircleShape),contentAlignment=Alignment.Center) {
                                    Label("${i+1}",19,Navy,true)
                                }
                                Box(Modifier.weight(1f),contentAlignment=Alignment.Center) {
                                    if(names) Label(signs[n].name,23,ink,true)
                                    else Icon(signs[n].image,signs[n].shape,Modifier.size(54.dp),tint=ink)
                                }
                                if(chosen) Icon(if(score.solved) Icons.Default.CheckCircle else Icons.Default.Replay,
                                    if(score.solved) "정답" else "다시 선택",Modifier.size(36.dp),tint=ink)
                                else Spacer(Modifier.width(36.dp))
                            }
                        }
                    }
                    if(feedback.isNotEmpty()) Notice(feedback,score.solved)
                    if(score.solved) Action(if(score.index==deck.lastIndex) "결과 보기" else "다음 문제") {
                        if(score.index==deck.lastIndex) finish() else score=score.next()
                    }
                }
                Page.RESULT -> {
                    val result="${deck.size}문제를 모두 풀었어요!"
                    Top("퀴즈 목록",{back()}) { speak("$result 별 ${score.stars}개. 가장 많이 연속으로 맞힌 건 ${score.longest}문제예요.") }
                    Medal()
                    Label(result,25,Navy,true)
                    Label("한 번에 맞힌 문제  ${score.stars}개",21,Green,true)
                    Label("최고 연속 정답  ${score.longest}개",19)
                    if(pending.isNotEmpty()) Action("헷갈린 기호 ${pending.size}개 다시 풀기"){play(REVIEW)}
                    Action("한 판 더",main=pending.isEmpty()){play(if(group==REVIEW) MIXED else group)}
                    Action("배움터로",main=false,click=exit)
                }
            }
        }
    }
}

@Composable
private fun Stars(score:RoundScore,total:Int) {
    val bounce=remember { Animatable(1f) }
    LaunchedEffect(score.stars) {
        if(score.solved && score.streak>0) {
            bounce.animateTo(1.5f,tween(160))
            bounce.animateTo(1f,tween(220))
        }
    }
    Row(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Color(0xff263e60),Color(0xff365f91))),
        RoundedCornerShape(20.dp)).padding(12.dp),verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        com.silverlingo.app.ui.ChunsikMascot(Modifier.size(66.dp))
        Column(Modifier.weight(1f)) {
            Label(if(score.stars==0) "한 번에 맞히면 별 하나!" else "모은 별  ${score.stars}개",18,Bright,true)
            Row(Modifier.fillMaxWidth().padding(top=4.dp),horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                if(total<=6) repeat(total) { i ->
                    val earned=i<score.stars
                    Icon(if(earned) Icons.Default.Star else Icons.Default.StarBorder,null,
                        Modifier.weight(1f,fill=false).size(34.dp).graphicsLayer {
                            if(i==score.stars-1 && earned) { scaleX=bounce.value;scaleY=bounce.value }
                        },tint=if(earned) Bright else Color.White)
                }
            }
        }
    }
}
