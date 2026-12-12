package com.silverlingo.app.chat

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.*
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.*
import java.util.Locale

internal fun appendSpeech(draft: String, speech: String) =
    if (speech.isBlank()) draft else listOf(draft.trimEnd(), speech.trim()).filter { it.isNotEmpty() }.joinToString(" ")

internal class ChatVoice(private val context: Context) {
    private val prefs = context.getSharedPreferences("chat_voice", Context.MODE_PRIVATE)
    var enabled by mutableStateOf(prefs.getBoolean("auto", true))
        private set
    var notice by mutableStateOf("")
    var partial by mutableStateOf("")
    var finishing by mutableStateOf(false)
    private var recognizer by mutableStateOf<SpeechRecognizer?>(null)
    val listening get() = recognizer != null
    private var autoSend = false
    private var engine: TextToSpeech? = null
    private var ready = false
    private var pending: String? = null
    private var active = false

    fun resume() { active = true }

    fun toggle() {
        enabled = !enabled
        prefs.edit().putBoolean("auto", enabled).apply()
        if (!enabled) stopReading()
    }

    private fun stopReading() {
        pending = null
        engine?.stop()
    }

    fun read(text: String) {
        if (!active || listening) return
        if (ready) {
            if (engine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "chat") == TextToSpeech.ERROR)
                notice = "답변을 읽지 못했어요. 다시 듣기를 눌러 주세요."
            return
        }
        pending = text
        if (engine != null) return
        engine = TextToSpeech(context) { status ->
            val tts = engine ?: return@TextToSpeech
            ready = status == TextToSpeech.SUCCESS && tts.setLanguage(Locale.KOREAN) >= 0
            if (ready) {
                tts.setSpeechRate(0.88f)
                val next = pending
                pending = null
                if (next != null) read(next)
            } else {
                notice = "한국어 음성 읽기를 사용할 수 없어요."
                closeReader()
            }
        }
    }

    private fun closeReader() {
        stopReading()
        engine?.shutdown()
        engine = null
        ready = false
    }

    fun pause() {
        active = false
        cancel()
        stopReading()
    }

    fun dispose() {
        pause()
        closeReader()
    }

    fun cancel() {
        val old = recognizer
        recognizer = null
        partial = ""
        finishing = false
        autoSend = false
        old?.cancel()
        old?.destroy()
    }

    fun requestSend() {
        if (!listening || autoSend) return
        autoSend = true
        if (!finishing) {
            finishing = true
            recognizer?.stopListening()
        }
    }

    fun start(result: (String, Boolean) -> Unit) {
        if (!active || listening) return
        stopReading()
        notice = ""
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            notice = "음성 입력을 사용할 수 없어요. 글자로 입력해 주세요."
            return
        }
        val request = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ko-KR")
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        runCatching {
            val session = SpeechRecognizer.createSpeechRecognizer(context)
            recognizer = session
            session.setRecognitionListener(object : RecognitionListener {
                private fun words(data: Bundle?) =
                    data?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()

                override fun onPartialResults(data: Bundle?) {
                    if (recognizer === session) partial = words(data)
                }
                override fun onResults(data: Bundle?) {
                    if (recognizer !== session) return
                    val text = words(data)
                    val send = autoSend
                    cancel()
                    if (text.isBlank()) notice = "잘 듣지 못했어요. 다시 말씀해 주세요."
                    else result(text, send)
                }
                override fun onEndOfSpeech() {
                    if (recognizer === session) finishing = true
                }
                override fun onError(error: Int) {
                    if (recognizer !== session) return
                    cancel()
                    notice = "음성을 인식하지 못했어요. 다시 말씀하거나 글자로 입력해 주세요."
                }
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            session.startListening(request)
        }.onFailure {
            cancel()
            notice = "마이크를 시작하지 못했어요. 글자로 입력해 주세요."
        }
    }
}
