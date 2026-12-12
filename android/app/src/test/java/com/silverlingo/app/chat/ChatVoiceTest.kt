package com.silverlingo.app.chat

import org.junit.Assert.assertEquals
import org.junit.Test

class ChatVoiceTest {
    @Test fun partialSpeechReplacesPreviewAndCancelRestoresTypedText() {
        val original = "글씨가 작아서 "
        assertEquals("글씨가 작아서 잘", appendSpeech(original, "잘"))
        assertEquals("글씨가 작아서 잘 안 보여", appendSpeech(original, "잘 안 보여"))
        assertEquals(original, appendSpeech(original, ""))
        assertEquals("화면이 어두워", appendSpeech("", "화면이 어두워"))
    }
}
