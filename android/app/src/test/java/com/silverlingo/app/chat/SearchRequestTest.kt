package com.silverlingo.app.chat

import org.junit.Assert.*
import org.junit.Test

class SearchRequestTest {
    @Test fun routesSpokenCommands() {
        assertEquals(SearchRequest(SearchTarget.MAP, "부산역"), searchRequest("지도에서 부산역 찾아 줘"))
        assertEquals(SearchRequest(SearchTarget.VIDEO, "임영웅 노래"), searchRequest("유튜브에서 임영웅 노래 검색해줘"))
        assertEquals(SearchRequest(SearchTarget.STORE, "카카오톡"), searchRequest("플레이 스토어에서 카카오톡 찾아주세요."))
        assertEquals(SearchRequest(SearchTarget.COPY, "부산역 2번 출구"), searchRequest("부산역 2번 출구 클립보드에 복사해 줘"))
    }

    @Test fun keepSearchTermsInsideFixedDestination() {
        val link = searchRequest("유튜브에서 C++ & #1 검색해줘")!!.link()
        assertEquals("https://www.youtube.com/results?search_query=C%2B%2B%20%26%20%231", link)
    }

    @Test fun leaveQuestionsAndContactsAlone() {
        assertNull(searchRequest("지도에서 검색하는 방법 알려줘"))
        assertNull(searchRequest("유튜브에서 검색해줘"))
        assertNull(searchRequest("엄마한테 지도에서 부산역 찾아줘라고 문자 보내줘"))
        assertNull(searchRequest("카카오톡 찾아줘"))
    }
}
