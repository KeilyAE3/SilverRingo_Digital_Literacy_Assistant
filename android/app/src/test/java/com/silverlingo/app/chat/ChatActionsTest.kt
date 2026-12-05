package com.silverlingo.app.chat

import org.junit.Assert.*
import org.junit.Test

class ChatActionsTest {
    private val kiosk = ChatAction("open_kiosk_course", "navigate", "learning.kiosk", "untrusted label")
    private val guide = ChatAction("open_guide_home", "navigate", "guides.home", "untrusted label")

    @Test fun validActionsDoNotRequireRetrievedSources() {
        val reply = ChatReply("안내", emptyList(), listOf(kiosk), "id")

        assertEquals(listOf("learning"), ChatActions.allowed(reply).map { ChatActions.destination(it) })
        assertEquals("키오스크 배우기 열기", ChatActions.allowed(reply).single().label)
    }

    @Test fun onlyLocalIdTypeAndExactTargetCanNavigate() {
        val invalidActions = listOf(
            kiosk.copy(id = "unknown"),
            kiosk.copy(type = "execute"),
            kiosk.copy(target = "https://example.invalid"),
            kiosk.copy(target = "guides.home"),
        )

        invalidActions.forEach { action ->
            assertNull(ChatActions.destination(action))
            assertTrue(ChatActions.allowed(ChatReply("안내", emptyList(), listOf(action), "id")).isEmpty())
        }
    }

    @Test fun duplicateActionsAreRemovedAndSuggestionsAreCapped() {
        val reply = ChatReply("안내", emptyList(), listOf(kiosk, kiosk, guide, guide), "id")
        val actions = ChatActions.allowed(reply)

        assertEquals(2, actions.size)
        assertEquals(listOf("learning", "guide"), actions.map { ChatActions.destination(it) })
        assertEquals(listOf("키오스크 배우기 열기", "병원 접수 도우미 열기"), actions.map { it.label })
    }
}