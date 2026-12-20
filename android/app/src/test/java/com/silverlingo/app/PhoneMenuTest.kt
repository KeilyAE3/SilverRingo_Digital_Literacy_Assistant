package com.silverlingo.app

import com.silverlingo.app.service.PhoneGuide
import org.junit.Assert.*
import org.junit.Test

/** 대화 98: 전화 앱 팝업·필터·칩 메뉴가 최근기록 줄이나 숫자판 버튼으로 잘못 설명되지 않는지 */
class PhoneMenuTest {
    private val dialer = PhoneGuide.DIALER_PACKAGE

    @Test fun filterOptionsAndChipsAreNotCallLogRows() {
        assertTrue(PhoneGuide.match("부재중 전화", dialer)!!.contains("골라 보여"))
        assertTrue(PhoneGuide.match("발신전화", dialer)!!.contains("골라 보여"))
        assertTrue(PhoneGuide.match("지난 7일", dialer)!!.contains("일주일"))
        // 실제 최근기록 줄(이름·시간이 붙은 긴 줄)은 그대로 줄 설명
        assertTrue(PhoneGuide.match("홍길동 부재중 전화 오후 3:00", dialer)!!.contains("다시 걸 수"))
    }

    @Test fun popupMenusUseExactNames() {
        assertTrue(PhoneGuide.match("설정 설정", dialer)!!.contains("설정 화면"))
        assertTrue(PhoneGuide.match("차단된 전화 숨기기 꺼짐", dialer)!!.contains("안 보여"))
        assertTrue(PhoneGuide.match("QR 코드 스캔", PhoneGuide.CONTACTS_PACKAGE)!!.contains("카메라"))
        assertTrue(PhoneGuide.match("연락처 설정", PhoneGuide.CONTACTS_PACKAGE)!!.contains("연락처 앱 설정"))
    }

    @Test fun deleteMenuVersusKeypadBackspace() {
        assertTrue(PhoneGuide.match("삭제", dialer)!!.contains("지울 기록"))
        assertTrue(PhoneGuide.match("삭제", dialer, iconOnly = true)!!.contains("숫자"))
    }

    @Test fun moneyButtonsOnlyWarn() {
        assertTrue(PhoneGuide.match("송금하기 Toss", PhoneGuide.CONTACTS_PACKAGE)!!.contains("가족과 먼저 상의"))
        assertTrue(PhoneGuide.match("선물하기 삼성 월렛", PhoneGuide.CONTACTS_PACKAGE)!!.contains("가족과 먼저 상의"))
    }
}
