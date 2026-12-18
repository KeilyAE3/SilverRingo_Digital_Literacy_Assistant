package com.silverlingo.app

import com.silverlingo.app.service.UniversalGuide
import org.junit.Assert.*
import org.junit.Test

class UniversalGuideTest {
    @Test fun googleSearchFieldAndBadgesHaveDistinctExplanations() {
        assertTrue(UniversalGuide.matchIcon("Google search", true)!!.contains("[G]"))
        assertTrue(UniversalGuide.matchIcon("검색", true)!!.contains("검색창"))
        assertTrue(UniversalGuide.matchIcon("카카오톡, 새 알림 3개")!!.contains("새 소식 개수"))
        assertNull(UniversalGuide.matchIcon("검색 결과 ".repeat(10)))
        assertTrue(UniversalGuide.isSecureApp("com.kakaobank.channel"))
        assertFalse(UniversalGuide.isSecureApp("com.android.settings"))
    }
}
