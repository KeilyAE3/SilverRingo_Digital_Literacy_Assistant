package com.silverlingo.app

import com.silverlingo.app.service.MessageIconGuide
import org.junit.Assert.*
import org.junit.Test

class MessageMenuTest {
    @Test fun popupAndSettingsMenusAreExplainedByName() {
        assertTrue(MessageIconGuide.menuName("휴지통")!!.contains("[휴지통]"))
        assertTrue(MessageIconGuide.menuName("알림 켜짐")!!.contains("[알림]"))
        assertTrue(MessageIconGuide.menuName("알림 끄기")!!.contains("[알림 끄기]"))
        assertTrue(MessageIconGuide.menuName("차단 번호 및 메시지")!!.contains("[차단 번호]"))
        assertTrue(MessageIconGuide.menuName("차단")!!.contains("[차단]"))
        // 문장 속 단어·긴 줄은 메뉴로 보지 않음
        assertNull(MessageIconGuide.menuName("엄마 휴지통 좀 사 와 오후 3:12"))
        assertNull(MessageIconGuide.menuName("삭제했어요"))
    }

    @Test fun onlyRowsWithTimeOrUnreadLookLikeRooms() {
        assertTrue(MessageIconGuide.looksLikeRoom("홍길동 내일 봐요 오후 3:12"))
        assertTrue(MessageIconGuide.looksLikeRoom("김철수 사진 어제"))
        assertTrue(MessageIconGuide.looksLikeRoom("이영희 읽지 않은 메시지 2개"))
        assertFalse(MessageIconGuide.looksLikeRoom("채팅방 배경"))
        assertFalse(MessageIconGuide.looksLikeRoom("스팸 문자 보관함"))
    }
}
