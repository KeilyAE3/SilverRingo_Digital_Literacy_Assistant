package kr.silverringo.learning.phone

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kr.silverringo.learning.phone.Screen.*

internal data class Example(val photo: Screen, val demo: Demo? = null, val detail: Screen? = null)

internal enum class Demo(vararg val frames: Screen) {
    CONTACT(ADD, NEWPHONE),
    WRITE(NAME, SAVE, SAVED),
    DIALER(DIAL, CALL),
    MODE(VIDEO, REC, STOP),
    HELLO(START, TYPE, TEXT, HI),
    SMILE(FACE, OPENFACE, PICK),
    STICKER(PICK, CONFIRM, BOW, CONFIRM, SENT, BOWSENT, SENT),
    GROUP(NEW, NORMAL, FIRST, SECOND, CHECK),
    INVITE(MENU, PLUSMEMBER, FIRST, CHECKONE),
    SHARE_PHOTO(PLUS, ATTACH, GALLERY, SHARE),
    DOCUMENT(PLUS, FILE),
    PROFILE(ME, EDIT, BADGE, ALBUM_PICK, GALLERY, DONE),
    SEARCH(HOME, BEGIN, PARTIAL, QUERY, KEY, RESULT),
    PLAYER(MOVIE, PAUSE, PLAY),
    CHANNEL(SUB, LIKE),
    CHAT(OPEN, READ)
}

internal fun Step.example(): Example? = when (scene) {
    Scene.CAMERA -> if (action == "동영상") Example(VIDEO, Demo.MODE) else Example(PHOTO)
    Scene.PHOTO -> Example(when (action) {
        "최근 사진" -> THUMB
        "카메라 전환" -> FLIP
        else -> CAM
    })
    Scene.FRONT -> Example(CAM)
    Scene.VIDEO -> Example(REC)
    Scene.RECORDING -> Example(STOP)
    Scene.CHATS -> if (action == "새 채팅") Example(NEW, Demo.GROUP) else Example(OPEN)
    Scene.FRIENDS -> if (action == "친구 추가") Example(FRIEND) else Example(ME, Demo.PROFILE)
    Scene.WRITE -> Example(TEXT, Demo.HELLO, HI)
    Scene.ROOM -> when (action) {
        "더하기" -> Example(PLUS)
        "이모티콘" -> Example(FACE, Demo.SMILE)
        else -> Example(READ, Demo.CHAT)
    }
    Scene.FACES -> Example(PICK, Demo.STICKER)
    Scene.FACE_CONFIRM -> Example(CONFIRM, Demo.STICKER, SENT)
    Scene.NORMAL -> Example(NORMAL)
    Scene.GROUP -> Example(FIRST)
    Scene.BOTH -> Example(SECOND)
    Scene.ALBUM -> Example(CHECK)
    Scene.GROUP_MENU -> Example(MENU, Demo.INVITE)
    Scene.GROUP_INVITE -> Example(PLUSMEMBER)
    Scene.ONE_CONFIRM -> Example(CHECKONE)
    Scene.PLUS -> if (action == "파일") Example(FILE, Demo.DOCUMENT) else Example(ATTACH, Demo.SHARE_PHOTO)
    Scene.PICTURES -> Example(GALLERY)
    Scene.SEND_PHOTO -> Example(SHARE)
    Scene.PROFILE -> Example(EDIT)
    Scene.EDIT -> Example(BADGE)
    Scene.PREVIEW -> Example(DONE)
    Scene.HOME -> Example(HOME, Demo.SEARCH)
    Scene.SEARCH -> Example(KEY, Demo.SEARCH)
    Scene.RESULTS -> Example(RESULT)
    Scene.REVEAL -> Example(MOVIE, Demo.PLAYER)
    Scene.PLAYING -> Example(PAUSE)
    Scene.PAUSED -> Example(PLAY)
    Scene.CHANNEL -> Example(SUB, Demo.CHANNEL)
    Scene.SUBSCRIBED -> Example(LIKE)
    Scene.DETAILS -> Example(INFO)
    Scene.SOURCE -> Example(MORE)
    Scene.AD -> Example(AD)
    Scene.PICK_ALBUM -> Example(ALBUM_PICK)
    else -> null
}

@Composable
internal fun LessonExample(example: Example, description: String) = key(example) {
    var frame by remember { mutableIntStateOf(-1) }
    val frames = example.demo?.frames
    val playing = frame >= 0 && frames != null
    LaunchedEffect(playing) {
        if (playing) {
            for (index in frames.indices) {
                frame = index
                delay(1400)
            }
            frame = -1
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (frames != null) {
            OutlinedButton(onClick = { frame = if (playing) -1 else 0 },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text(if (playing) "멈추기" else "움직임 보기", color = Ink, fontSize = 20.sp)
            }
        }
        if (playing) {
            RecordedScreen(frames[frame], "$description (${frame+1}/${frames.size})")
        } else {
            RecordedScreen(example.photo, description)
            example.detail?.let { RecordedScreen(it, null) }
        }
    }
}

// Keep the touch target and the outline in the same coordinate system.
// The outer surface catches misses; a finger may land just outside a small icon.
@Composable
internal fun RecordedScreen(
    shot: Screen, description: String?, highlight: Boolean = true,
    action: String? = null, tap: ((String) -> Unit)? = null
) {
    val miss = if (tap != null) Modifier.clickable { tap("다른 곳") } else Modifier
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(shot.width.toFloat()/shot.height).then(miss)) {
        Image(painterResource(shot.photo), description, Modifier.matchParentSize(), contentScale = ContentScale.FillBounds)
        if (shot.right > shot.left) {
            val x = maxWidth * shot.left / shot.width
            val y = maxHeight * shot.top / shot.height
            val w = maxWidth * (shot.right-shot.left) / shot.width
            val h = maxHeight * (shot.bottom-shot.top) / shot.height
            if (highlight) {
                val shape = RoundedCornerShape(7.dp)
                Box(Modifier.offset(x,y).size(w,h).border(4.dp, Ink, shape)
                    .padding(1.dp).border(2.dp, Gold, shape))
            }
            if(highlight && tap==null && description!=null && maxWidth>=42.dp && maxHeight>=42.dp) {
                val hx=(x+w/2-21.dp).coerceIn(0.dp,maxWidth-42.dp)
                val above=y>=42.dp || y>maxHeight-y-h
                val hy=(if(above) y-39.dp else y+h-3.dp).coerceIn(0.dp,maxHeight-42.dp)
                Image(painterResource(com.silverlingo.app.R.drawable.learn_hand),null,Modifier.offset(hx,hy).size(42.dp).rotate(if(above) 0f else 180f))
            }
            if (tap != null && action != null) {
                val tw = w.coerceAtLeast(56.dp).coerceAtMost(maxWidth)
                val th = h.coerceAtLeast(56.dp).coerceAtMost(maxHeight)
                val tx = (x+(w-tw)/2).coerceIn(0.dp,maxWidth-tw)
                val ty = (y+(h-th)/2).coerceIn(0.dp,maxHeight-th)
                Box(Modifier.offset(tx,ty).size(tw,th).testTag("practice:$action")
                    .semantics { contentDescription = action }
                    .clickable(role=Role.Button) { tap(action) },contentAlignment=androidx.compose.ui.Alignment.Center) {
                    if(LocalHit.current && action!="광고 상품") {
                        Box(Modifier.size(42.dp).background(kr.silverringo.learning.Green,androidx.compose.foundation.shape.CircleShape),
                            contentAlignment=androidx.compose.ui.Alignment.Center) {
                            Text("✓",color=androidx.compose.ui.graphics.Color.White,fontSize=24.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PracticeFrame.Recorded(shot: Screen) {
    if (step.input.isNotEmpty()) {
        field(if (scene == Scene.WRITE) "메시지" else "검색어")
    }
    if (scene == Scene.AD) {
        RecordedScreen(shot, "스폰서 광고", false, "광고 상품", tap)
        button("건너뛰기", color = Ink, ink = androidx.compose.ui.graphics.Color.White)
    } else {
        RecordedScreen(shot, null, highlight, step.action, tap)
    }
}
