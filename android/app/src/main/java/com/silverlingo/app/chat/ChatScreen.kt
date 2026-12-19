package com.silverlingo.app.chat

import androidx.activity.compose.BackHandler
import androidx.lifecycle.withResumed
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.silverlingo.app.BuildConfig
import com.silverlingo.app.ui.ChunsikMascot
import com.silverlingo.app.ui.theme.SkyContainer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ChatScreen(onExit: () -> Unit, initialMessage: String = "", serverUrl: String = BuildConfig.CHAT_BASE_URL,
               entry: Int = 0, onAction: (ChatAction) -> Unit = {}) {
    val serviceReady = serverUrl.isNotBlank()
    var input by rememberSaveable { mutableStateOf(initialMessage) }
    var messages by rememberSaveable { mutableStateOf(listOf<ChatMessage>()) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }
    var handledEntry by rememberSaveable { mutableIntStateOf(-1) }
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()
    val client = remember { ChatClient(allowHttp = BuildConfig.DEBUG) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val voice = remember(context) { ChatVoice(context.applicationContext) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, voice) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> voice.resume()
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> voice.pause()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            voice.dispose()
        }
    }
    BackHandler(onBack = onExit)
    BackHandler(enabled = voice.listening) { voice.cancel() }

    var shortcut by rememberSaveable { mutableStateOf<SearchRequest?>(null) }
    shortcut?.let { request ->
        SearchDialog(request, onDismiss = { shortcut = null }, onDone = {
            shortcut = null
            input = ""
        })
    }

    var contact by rememberSaveable { mutableStateOf<ContactRequest?>(null) }
    contact?.let { request ->
        ContactDialog(request, onDismiss = { contact = null }, onOpened = {
            input = ""
            contact = null
        })
    }

    fun send() {
        if (sending) return
        if (voice.listening) {
            voice.requestSend()
            return
        }
        voice.notice = ""
        if (!serviceReady) return
        val question = input.trim()
        if (question.isBlank() || question.length > 1000) {
            error = "질문은 1~1,000자로 적어 주세요."
            return
        }
        val previous = messages.lastOrNull { it.role == "user" }?.content
        val lastAnswer = messages.lastOrNull { it.role == "assistant" }?.content.orEmpty()
        val followUp = lastAnswer.trimEnd().endsWith("?")
        // Recipient and draft stay on the device, even when the wording is ambiguous.
        val person = Regex("""^(.{1,25}?)(?:에게|한테|께)\s*(.*)$""").matchEntire(question)
        val recipientText = person?.groupValues?.get(2) ?: question
        val explicitContact = contactRequest(question)
        val askHow = explicitContact == null && Regex("연습|배우|배워|방법|어떻게|보내는 법|거는 법|실습").containsMatchIn(recipientText)
        val attachment = Regex("사진|동영상|파일").containsMatchIn(recipientText) &&
            explicitContact?.body.isNullOrBlank()
        val messenger = Regex("카카오톡|카톡").containsMatchIn(question)
        val addressed = person != null && Regex("문자|메시지|메세지|전해|알려|연락|보내|전화|통화|사진|파일").containsMatchIn(recipientText)
        val refused = Regex("하지 *마|말고|안 *할래|보내지 *마|걸지 *마").containsMatchIn(question)
        if ((addressed || explicitContact != null) && !askHow &&
            (refused || messenger || attachment || explicitContact == null)) {
            val hint = when {
                refused -> "연락하지 않을게요."
                messenger && attachment -> "카카오톡에서 대화방을 열고 입력칸 옆의 더하기를 눌러 사진이나 파일을 선택하세요. 받는 분을 확인한 뒤 직접 보내세요."
                attachment -> "사진이나 파일을 대신 보낼 수는 없어요. 문자로 보내실 건가요, 카카오톡으로 보내실 건가요?"
                messenger -> "카카오톡 대화방에서 내용을 직접 입력하고 받는 분을 확인해 주세요."
                else -> "전화로 하실 건가요, 문자로 보내실 건가요?"
            }
            messages = messages + listOf(ChatMessage("user", if (attachment) "사진이나 파일 전송 문의" else "연락 방법 문의"), ChatMessage("assistant", hint))
            input = ""
            error = null
            if (voice.enabled) voice.read(hint)
            return
        }
        val localChoice = if (followUp && previous == "연락 방법 문의") when (question.replace(" ", "")) {
            "문자", "문자로", "문자요" -> ContactRequest("", "")
            "전화", "전화로", "전화요" -> ContactRequest("", null)
            else -> null
        } else null
        (localChoice ?: explicitContact?.takeUnless { askHow })?.let {
            voice.stopReading()
            error = null
            contact = it
            return
        }
        val contextQuestion = previous?.takeUnless {
            !followUp && Regex("카톡|카카오톡|병원.*(가고|가야|가려)").containsMatchIn(it) &&
                !Regex("거기|그곳|가는 길|어떻게 가").containsMatchIn(question)
        }
        val safeQuestion = if (addressed || explicitContact != null) {
            val app = if (messenger) "카카오톡 " else ""
            app + when {
                attachment -> "사진 보내는 법 배우기"
                Regex("전화|통화").containsMatchIn(recipientText) -> "전화 거는 법 배우기"
                else -> "메시지 보내는 법 배우기"
            }
        } else question
        contextualSearch(safeQuestion, contextQuestion)?.let {
            voice.stopReading()
            error = null
            shortcut = it
            return
        }
        val history = messages.takeLast(6).map { message ->
            ChatTurn(message.role, message.content.take(1000))
        }
        sending = true
        error = null
        scope.launch {
            try {
                val response = withContext(Dispatchers.IO) { client.send(serverUrl, safeQuestion, history) }
                messages = (messages + listOf(ChatMessage("user", safeQuestion), ChatMessage("assistant", response.reply, response)))
                input = ""
                if (voice.enabled) voice.read(response.reply)
            } catch (cancelled: CancellationException) { throw cancelled
            } catch (failure: ChatFailure) {
                error = if (failure.statusCode == 429 || failure.statusCode == 503) failure.message
                    else "지금은 답변을 받기 어려워요. 잠시 후 다시 시도해 주세요."
            } finally { sending = false }
        }
    }

    fun listen() {
        voice.start { text, submit ->
            input = appendSpeech(input, text)
            if (submit) send()
        }
    }
    var granted by remember { mutableStateOf(false) }
    val permission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { allowed ->
        if (allowed) granted = true
        else voice.notice = "마이크 권한이 필요해요. 글자로도 질문할 수 있어요."
    }
    LaunchedEffect(granted) {
        if (granted) {
            lifecycle.withResumed {
                granted = false
                voice.resume()
                listen()
            }
        }
    }
    LaunchedEffect(entry) {
        if (handledEntry != entry) {
            handledEntry = entry
            if (initialMessage.isNotBlank() && serviceReady) {
                input = initialMessage
                send()
            }
        }
    }
    LaunchedEffect(messages.size, error, sending) { scroll.animateScrollTo(scroll.maxValue) }

    val typing = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
    Column(Modifier.fillMaxSize().windowInsetsPadding(
        WindowInsets.systemBars.union(WindowInsets.displayCutout).union(WindowInsets.ime)
    )) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onExit) { Text("‹ 홈", fontSize = 19.sp) }
            Text("춘식이와 대화", Modifier.weight(1f), fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Text("자동 읽기", fontSize = 16.sp)
            Switch(checked = voice.enabled, onCheckedChange = { voice.toggle() }, modifier = Modifier.padding(horizontal = 8.dp))
        }
        HorizontalDivider()
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(scroll).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (messages.isEmpty() && !typing) {
                Column(Modifier.fillMaxWidth().padding(top = 28.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    ChunsikMascot(Modifier.size(118.dp))
                    Text("무엇이 불편하세요?", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text("휴대폰 사용이 어려울 때\n편하게 물어보세요.", fontSize = 20.sp, lineHeight = 30.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    Text("예시  “글씨가 너무 작아요”", fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (!serviceReady) Text("챗봇 서비스 준비 중", fontSize = 22.sp)
            messages.forEachIndexed { index, message ->
                if (message.role != "user") Row(verticalAlignment = Alignment.CenterVertically) {
                    ChunsikMascot(Modifier.size(38.dp))
                    Text(" 춘식이", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Card(modifier = Modifier.testTag("chat-message-$index")
                    .fillMaxWidth(if (message.role == "user") .86f else 1f)
                    .align(if (message.role == "user") Alignment.End else Alignment.Start),
                    shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = .3f)),
                    colors = CardDefaults.cardColors(containerColor = if (message.role == "user") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        contentColor = if (message.role == "user") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(message.content, fontSize = 20.sp, lineHeight = 30.sp)
                        message.response?.let { reply ->
                            TextButton(onClick = { voice.read(reply.reply) }, enabled = !voice.listening) {
                                Text("다시 듣기", fontSize = 18.sp)
                            }
                            var expanded by remember { mutableStateOf(false) }
                            if (reply.sources.isNotEmpty()) TextButton(onClick = { expanded = !expanded }) {
                                Text(if (expanded) "참고 자료 접기" else "참고 자료 보기")
                            }
                            if (expanded) Text("참고 자료: " + reply.sources.map { source ->
                                val category = when (source.category) { "learning" -> "학습 자료"; "assistant" -> "생활 가이드"; else -> "앱 안내" }
                                val status = when (source.status) { "implemented" -> "구현 자료"; "prototype" -> "시험 구현"; "placeholder" -> "준비 중"; "idea" -> "구상 단계"; else -> "참고 자료" }
                                "$category · $status"
                            }.distinct().joinToString(", "), fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            val prompt = messages.getOrNull(index - 1)?.content.orEmpty()
                            val actions = ChatActions.forAnswer(prompt, reply)
                            if (actions.isEmpty() && !ChatActions.suppress(prompt, reply.reply)) {
                                suggestedSearch(prompt, reply.reply)?.let { suggestion ->
                                    Button(onClick = { voice.stopReading(); shortcut = suggestion }, enabled = !sending,
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                                        Text(suggestion.target.title, fontSize = 19.sp)
                                    }
                                }
                            }
                            actions.forEach { action ->
                                Button(onClick = { onAction(action) }, enabled = !sending, colors = com.silverlingo.app.ui.theme.silverButtonColors(),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
                                    Text(action.label, fontSize = 20.sp, color = LocalContentColor.current)
                                }
                            }
                        }
                    }
                }
            }
            if (sending) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text("답변을 기다리고 있어요.", fontSize = 18.sp)
            }
            error?.let { text ->
                Surface(color = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(text, fontSize = 18.sp)
                        OutlinedButton(onClick = { send() }, enabled = !sending && input.isNotBlank(), modifier = Modifier.heightIn(min = 56.dp)) {
                            Text("다시 시도", fontSize = 18.sp)
                        }
                    }
                }
            }
        }
        HorizontalDivider()
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(appendSpeech(input, voice.partial), { input = it }, readOnly = voice.listening, label = { Text("질문 입력", fontSize = 18.sp) }, enabled = serviceReady && !sending,
                textStyle = LocalTextStyle.current.copy(fontSize = 20.sp), shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface, disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant, disabledBorderColor = MaterialTheme.colorScheme.outline),
                supportingText = if (input.length < 900) null else ({ Text("${input.length}/1,000자", fontSize = 16.sp) }), modifier = Modifier.weight(1f), maxLines = if (typing) 2 else 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send() }))
            OutlinedButton(onClick = { send() }, enabled = serviceReady && !sending && (voice.listening || (input.isNotBlank() && input.length <= 1000)),
                colors = ButtonDefaults.outlinedButtonColors(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 16.dp),
                modifier = Modifier.heightIn(min = 64.dp).widthIn(min = 80.dp)) { Text("보내기", fontSize = 20.sp, color = LocalContentColor.current) }
        }
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = {
                if (voice.listening) voice.cancel()
                else if (context.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) ==
                    android.content.pm.PackageManager.PERMISSION_GRANTED) listen()
                else permission.launch(android.Manifest.permission.RECORD_AUDIO)
            }, enabled = serviceReady && !sending, modifier = Modifier.weight(1f).heightIn(min = 54.dp)) {
                Text(if (voice.listening) "취소" else if (input.isBlank()) "🎤 말로 질문하기" else "🎤 이어 말하기", fontSize = 18.sp)
            }
            if (voice.listening || voice.finishing || voice.notice.isNotBlank()) Text(when {
                voice.finishing -> "말씀을 정리하고 있어요"
                voice.listening -> "듣고 있어요"
                else -> voice.notice
            }, Modifier.weight(1f).padding(start = 8.dp), fontSize = 16.sp)
        }

    }
}
