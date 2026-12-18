package com.silverlingo.app.chat

import org.junit.Assert.*
import org.junit.Test

class ContactRequestTest {
    @Test fun callsRequireRecipientSelection() {
        assertEquals(ContactRequest("엄마", null), contactRequest("엄마한테 전화해 줘"))
        assertEquals(ContactRequest("김 영희", null), contactRequest("김 영희에게 전화를 걸어 주세요."))
    }

    @Test fun keepDraftAndRemoveSpeechMarkers() {
        assertEquals(ContactRequest("아들", "오늘 늦는다"), contactRequest("아들한테 오늘 늦는다고 문자 보내줘"))
        assertEquals(ContactRequest("엄마", "우유 사고"), contactRequest("엄마에게 ‘우유 사고’라고 문자 보내 줘"))
        assertEquals(ContactRequest("딸", "잘 도착했어"), contactRequest("딸한테 문자 보내줘 잘 도착했어"))
        assertEquals(ContactRequest("친구", ""), contactRequest("친구한테 문자 보내줘"))
    }

    @Test fun keepGuidanceInChat() {
        assertNull(contactRequest("문자 보내는 법 알려줘"))
        assertNull(contactRequest("전화 소리가 안 나요"))
        assertNull(contactRequest("전화 걸지 마"))
    }
}
