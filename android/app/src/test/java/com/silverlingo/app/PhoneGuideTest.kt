package com.silverlingo.app

import com.silverlingo.app.service.PhoneGuide
import org.junit.Assert.*
import org.junit.Test

class PhoneGuideTest {
    @Test fun keypadGroupsDigitsWithTheirLetterLabels() {
        for (label in listOf("1", "2 ABC", "3 DEF", "*", "#")) {
            assertTrue(label, PhoneGuide.isKeypadDigit(label))
        }
        assertFalse(PhoneGuide.isKeypadDigit("최근기록"))
    }

    @Test fun phoneContextSeparatesKeypadAndInCallControls() {
        assertTrue(PhoneGuide.match("키패드", PhoneGuide.DIALER_PACKAGE)!!.contains("전화번호"))
        assertTrue(PhoneGuide.match("키패드", PhoneGuide.INCALL_PACKAGE)!!.contains("통화 중"))
        assertTrue(PhoneGuide.match("스피커", PhoneGuide.INCALL_PACKAGE)!!.contains("크게"))
        assertTrue(PhoneGuide.match("음소거", PhoneGuide.INCALL_PACKAGE)!!.contains("내 목소리"))
        assertTrue(PhoneGuide.match("부재중 전화", PhoneGuide.DIALER_PACKAGE)!!.contains("못 받은"))
        assertNull(PhoneGuide.match("수신 차단", PhoneGuide.DIALER_PACKAGE))
        assertNull(PhoneGuide.match("통화 기록 삭제", PhoneGuide.DIALER_PACKAGE))
    }
}
