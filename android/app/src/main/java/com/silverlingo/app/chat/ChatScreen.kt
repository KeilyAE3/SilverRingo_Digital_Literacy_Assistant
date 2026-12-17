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
import com.silverlingo.app.ui.RingoMascot
import com.silverlingo.app.ui.theme.SkyContainer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ChatScreen(onExit: () -> Unit, initialMessage: String = "", serverUrl: String = BuildConfig.CHAT_BASE_URL,
               onAction: (ChatAction) -> Unit = {}) {
    val serviceReady = serverUrl.isNotBlank()
    var input by rememberSaveable { mutableStateOf(initialMessage) }
    var messages by rememberSaveable { mutableStateOf(listOf<ChatMessage>()) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }
    var initialHandled by rememberSaveable { mutableStateOf(false) }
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
        contactRequest(question)?.let {
            voice.stopReading()
            error = null
            contact = it
            return
        }
        searchRequest(question)?.let {
            voice.stopReading()
            error = null
            shortcut = it
            return
        }
        val history = messages.map { message ->
            ChatTurn(message.role, message.content.take(1000))
        }.takeLast(6)
        sending = true
        error = null
        scope.launch {
            try {
                val response = withContext(Dispatchers.IO) { client.send(serverUrl, question, history) }
                messages = (messages + listOf(ChatMessage("user", question), ChatMessage("assistant", response.reply, response))).takeLast(12)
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
    LaunchedEffect(Unit) {
        if (!initialHandled) {
            initialHandled = true
            if (initialMessage.isNotBlank() && serviceReady) send()
        }
    }
    LaunchedEffect(messages.size, error, sending) { scroll.animateScrollTo(scroll.maxValue) }

    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onExit, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
                Text("홈으로 돌아가기", fontSize = 18.sp)
            }
            TextButton(onClick = voice::toggle, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) {
                Text(if (voice.enabled) "자동 읽기 켜짐" else "자동 읽기 꺼짐", fontSize = 18.sp)
            }
        }
        Column(Modifier.weight(1f).verticalScroll(scroll).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RingoMascot(Modifier.size(56.dp))
                Column(Modifier.weight(1f)) {
                    Text("AI 도우미", style = MaterialTheme.typography.headlineMedium)
                    Text("앱 사용법과 학습 내용을 물어보세요.", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (!serviceReady) Text("챗봇 서비스 준비 중", fontSize = 22.sp)
            messages.forEachIndexed { index, message ->
                Card(modifier = Modifier.testTag("chat-message-$index")
                    .fillMaxWidth(if (message.role == "user") .92f else 1f)
                    .align(if (message.role == "user") Alignment.End else Alignment.Start),
                    shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = .3f)),
                    colors = CardDefaults.cardColors(containerColor = if (message.role == "user") SkyContainer else MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(if (message.role == "user") "내 질문" else "도우미 답변", fontSize = 18.sp,
                            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(message.content, fontSize = 20.sp, lineHeight = 30.sp)
                        message.response?.let { reply ->
                            TextButton(onClick = { voice.read(reply.reply) }, enabled = !voice.listening) {
                                Text("다시 듣기", fontSize = 18.sp)
                            }
                            if (reply.sources.isNotEmpty()) HorizontalDivider()
                            if (reply.sources.isNotEmpty()) Text("참고 자료: " + reply.sources.map { source ->
                                val category = when (source.category) { "learning" -> "학습 자료"; "assistant" -> "생활 가이드"; else -> "앱 안내" }
                                val status = when (source.status) { "implemented" -> "구현 자료"; "prototype" -> "시험 구현"; "placeholder" -> "준비 중"; "idea" -> "구상 단계"; else -> "참고 자료" }
                                "$category · $status"
                            }.distinct().joinToString(", "), fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            ChatActions.allowed(reply).forEach { action ->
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
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = {
                if (voice.listening) voice.cancel()
                else if (context.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) ==
                    android.content.pm.PackageManager.PERMISSION_GRANTED) listen()
                else permission.launch(android.Manifest.permission.RECORD_AUDIO)
            }, enabled = serviceReady && !sending, modifier = Modifier.heightIn(min = 52.dp)) {
                Text(if (voice.listening) "취소" else if (input.isBlank()) "🎤 말하기" else "🎤 이어 말하기", fontSize = 18.sp)
            }
            Text(when {
                voice.finishing -> "말씀을 정리하고 있어요"
                voice.listening -> "듣고 있어요"
                else -> voice.notice
            }, Modifier.weight(1f).padding(start = 8.dp), fontSize = 16.sp)
        }
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(appendSpeech(input, voice.partial), { input = it }, readOnly = voice.listening, label = { Text("질문 입력", fontSize = 18.sp) }, enabled = serviceReady && !sending,
                textStyle = LocalTextStyle.current.copy(fontSize = 20.sp), shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface, disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant, disabledBorderColor = MaterialTheme.colorScheme.outline),
                supportingText = { Text("${appendSpeech(input, voice.partial).length}/1,000자", fontSize = 16.sp) }, modifier = Modifier.weight(1f), maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send() }))
            Button(onClick = { send() }, enabled = serviceReady && !sending && (voice.listening || (input.isNotBlank() && input.length <= 1000)),
                colors = com.silverlingo.app.ui.theme.silverButtonColors(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 16.dp),
                modifier = Modifier.heightIn(min = 64.dp).widthIn(min = 80.dp)) { Text("보내기", fontSize = 20.sp, color = LocalContentColor.current) }
        }
    }
}
