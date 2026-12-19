package com.silverlingo.app.chat

import org.junit.Assert.*
import org.junit.Test
import java.io.*

class ChatActionsTest {
    @Test fun screenHelpExplainsLabelsButDoesNotPerformUpdates() {
        val action = ChatAction("open_screen_help", "navigate", "guides.screen", "label")
        val reply = ChatReply("보이는 항목의 뜻을 설명해요.", emptyList(), listOf(action), "id")
        for (q in listOf("업데이트 가능이라고 뜨는데 무슨 뜻이야?", "설치 버튼은 뭐야?", "여기 네모칸은 왜 있는 거야?")) {
            assertEquals("다른 앱 화면 설명받기", ChatActions.forAnswer(q, reply).single().label)
        }
        for (q in listOf("카카오톡 업데이트 해줘", "설치 버튼 어디 있어?", "업데이트하려면 뭘 눌러?")) {
            assertTrue(ChatActions.forAnswer(q, reply).isEmpty())
        }
    }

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
        assertEquals(listOf("키오스크 배우기 열기", "생활 가이드 열기"), actions.map { it.label })
    }
    private val sources = listOf(ChatSource("course:kiosk:level:5", "learning", "prototype"),
        ChatSource("guide:ddocdoc", "assistant", "prototype"))

    @Test fun onlyKnownIdTypeAndTargetCanNavigateRegardlessOfSources() {
        val reply = ChatReply("안내", sources, listOf(kiosk, guide), "id")
        assertEquals(listOf("learning", "guide"), ChatActions.allowed(reply).map { ChatActions.destination(it) })
        for (action in listOf(kiosk.copy(id = "unknown"), kiosk.copy(type = "execute"),
            kiosk.copy(target = "https://example.invalid"), kiosk.copy(target = "guides.home"))) {
            assertNull(ChatActions.destination(action))
            assertTrue(ChatActions.allowed(reply.copy(actions = listOf(action))).isEmpty())
        }
        for (evidence in listOf(emptyList(), sources.map { it.copy(status = "placeholder") }, listOf(sources[1]))) {
            assertEquals(listOf("learning", "guide"),
                ChatActions.allowed(reply.copy(sources = evidence)).map { ChatActions.destination(it) })
        }
    }

    @Test fun duplicatesAreRemovedAndOnlyLocalLabelsAreUsed() {
        val allowed = ChatActions.allowed(ChatReply("안내", sources, listOf(kiosk, kiosk, guide, guide), "id"))
        assertEquals(2, allowed.size)
        assertEquals("키오스크 배우기 열기", allowed[0].label)
        assertEquals("생활 가이드 열기", allowed[1].label)
    }

    @Test fun savedConversationKeepsMetadataOnItsOriginalAnswer() {
        val conversation = arrayListOf(ChatMessage("user", "결제 연습"),
            ChatMessage("assistant", "학습 답변", ChatReply("학습 답변", emptyList(), listOf(kiosk), "1")),
            ChatMessage("user", "와이파이"), ChatMessage("assistant", "일반 답변", ChatReply("일반 답변", emptyList(), emptyList(), "2")))
        val bytes = ByteArrayOutputStream()
        ObjectOutputStream(bytes).use { it.writeObject(conversation) }
        val restored = ObjectInputStream(ByteArrayInputStream(bytes.toByteArray())).use { it.readObject() as List<*> }
        assertEquals(listOf(kiosk), (restored[1] as ChatMessage).response!!.actions)
        assertEquals("learning", ChatActions.destination(ChatActions.allowed((restored[1] as ChatMessage).response!!).single()))
        assertTrue((restored[3] as ChatMessage).response!!.actions.isEmpty())
    }
}
