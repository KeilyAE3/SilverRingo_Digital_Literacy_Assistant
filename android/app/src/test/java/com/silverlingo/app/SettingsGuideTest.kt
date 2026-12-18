package com.silverlingo.app

import com.silverlingo.app.service.SettingsGuide
import com.silverlingo.app.chat.ChatAction
import com.silverlingo.app.chat.ChatActions
import org.junit.Test
import org.junit.Assert.*

class SettingsGuideTest {
    @Test fun connectionGuidanceRequiresEvidence() {
        val guide = com.silverlingo.app.service.ConnectionTaskGuide
        assertTrue(guide.titleMatches(SettingsGuide.WIFI, "Wi‑Fi"))
        assertFalse(guide.titleMatches(SettingsGuide.WIFI, "Wi-Fi 공유"))
        assertNull(guide.instruction(true, true, null))
        assertTrue(guide.instruction(false, false, "등록된 기기")!!.contains("켜 주세요"))
        assertTrue(guide.instruction(true, true, "사용 가능한 네트워크")!!.contains("직접 입력"))
        assertTrue(guide.instruction(false, true, "사용 가능한 기기")!!.contains("내 기기"))
    }

    @Test fun restrictSettingsRoutesAndMenus() {
        val labels = listOf("글자 크기와 스타일", "화면 크게/작게", "밝기", "음량", "Wi-Fi", "블루투스", "화면 자동 꺼짐 시간")
        SettingsGuide.values().forEachIndexed { i, guide ->
            assertEquals(listOf(guide), SettingsGuide.values().filter { it.matches(labels[i]) })
            val action = ChatAction("guide_${guide.key}", "navigate", "settings.${guide.key}", "")
            assertEquals(guide.key, ChatActions.destination(action))
            assertNull(ChatActions.destination(action.copy(target = "settings.security")))
        }
        assertFalse(SettingsGuide.BRIGHT.matches("밝기 최적화"))
    }
}
