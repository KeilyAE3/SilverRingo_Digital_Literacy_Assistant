package com.silverlingo.app.chat

import org.junit.Assert.*
import org.junit.Test

class NaturalRequestTest {
    @Test fun locationsWithoutMapKeyword() {
        mapOf("부산역 어디있는지 찾아줘" to "부산역", "근처 약국 검색해줘" to "근처 약국",
            "부산역이 어디 있어요?" to "부산역", "여기 근처 약국 있나요?" to "근처 약국",
            "부산역까지 가는 길 알려줘" to "부산역", "가까운 은행 좀 찾아줘" to "가까운 은행"
        ).forEach { (q, term) -> assertEquals(q, SearchRequest(SearchTarget.MAP, term), searchRequest(q)) }
        assertEquals("부산역", contextualSearch("거기 어떻게 가?", "부산역에 가려고 해")?.query)
        assertNull(contextualSearch("거기 어떻게 가?", "소리가 작아"))
        assertEquals("부산역", suggestedSearch("부산역 가려는데", "지도에서 찾아보세요")?.query)
        assertNull(suggestedSearch("은행 이체 방법", "지도에서 검색하세요"))
    }

    @Test fun ordinaryCalls() {
        for (q in listOf("딸하고 통화하고 싶어요", "딸한테 전화 좀 걸어줘", "딸한테 연락해 줘", "딸에게 전화 걸어 봐"))
            assertEquals(q, ContactRequest("딸", null), contactRequest(q))
    }

    @Test fun recoverMissingButtonOnlyForMatchingQuestion() {
        val reply = ChatReply("글자 크기 안내를 눌러 주세요.", emptyList(), emptyList(), "1")
        assertEquals("guide_font", ChatActions.forAnswer("글씨가 작아요", reply).single().id)
        assertTrue(ChatActions.forAnswer("사진 보내기", reply).isEmpty())
        assertTrue(ChatActions.forAnswer("글자 크기 안내 필요 없어요", reply).isEmpty())
    }

    @Test fun noAccidentalSearch() {
        for (q in listOf("은행 이체 방법 알려줘", "전화 버튼 어디 있어", "병원 접수 도와줘", "근처 약국 영업시간 알려줘", "부산역 시간표 찾아줘"))
            assertNull(q, searchRequest(q))
    }
}
