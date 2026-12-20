package com.silverlingo.app

import com.silverlingo.app.service.PlayStoreIconGuide
import org.junit.Assert.*
import org.junit.Test

class PlayStoreIconGuideTest {
    @Test fun appButtonsMatchOnlyWhenTheNameIsExact() {
        assertTrue(PlayStoreIconGuide.match("설치")!!.contains("받아요"))
        assertTrue(PlayStoreIconGuide.match("열기")!!.contains("실행"))
        assertTrue(PlayStoreIconGuide.match("업데이트")!!.contains("최신"))
        assertTrue(PlayStoreIconGuide.match("모두 업데이트")!!.contains("한 번에"))
        // 설명 글 속 단어는 버튼이 아님
        assertNull(PlayStoreIconGuide.match("100만 회 이상 설치"))
        assertNull(PlayStoreIconGuide.match("최근 업데이트"))
        assertNull(PlayStoreIconGuide.match("설치됨"))
    }

    @Test fun moneyButtonsOnlyWarn() {
        for (label in listOf("₩1,200", "1,200원", "구매", "1-탭 구매", "구독")) {
            assertEquals(label, PlayStoreIconGuide.MONEY_WARNING, PlayStoreIconGuide.match(label))
        }
        assertNotEquals(PlayStoreIconGuide.MONEY_WARNING, PlayStoreIconGuide.match("앱 내 구매 상품이 있는 무료 게임 별표 4.5개"))
    }

    @Test fun searchTabAndSearchBoxDiffer() {
        assertTrue(PlayStoreIconGuide.match("검색")!!.contains("탭"))
        assertTrue(PlayStoreIconGuide.match("앱 및 게임 검색")!!.contains("검색창"))
    }

    @Test fun appRowsAndAdsAreSeparated() {
        assertTrue(PlayStoreIconGuide.match("카카오톡 Kakao Corp. 별표 4.3개")!!.contains("[앱 줄]"))
        assertTrue(PlayStoreIconGuide.match("광고 · 어떤 게임 별표 4.1개")!!.contains("[광고 앱]"))
    }

    @Test fun updateListOnlyForShortManageRows() {
        assertTrue(PlayStoreIconGuide.match("업데이트 있음 업데이트 6개 대기 중")!!.contains("[업데이트할 앱 목록]"))
        // 게임 소식 카드: 설치 안 된 앱인데 "업데이트"가 들어 있음 (대화 85 QA)
        assertNull(PlayStoreIconGuide.match("업데이트 사용 가능 어벤져스: 둠스데이 테마 업데이트! MARVEL 퓨처파이트 Netmarble 4.1"))
    }

    @Test fun installedAppRowsInManageTab() {
        assertTrue(PlayStoreIconGuide.match("카카오페이지 KakaoPage 711MB · 오전 1:12에 업데이트됨")!!.contains("[설치된 앱 줄]"))
        assertTrue(PlayStoreIconGuide.match("게임")!!.contains("게임 앱만"))
    }

    @Test fun sponsoredMoreButtonIsAdMenu() {
        assertTrue(PlayStoreIconGuide.adMenu("추가 옵션", "스폰서 · 추천")!!.contains("[광고 메뉴]"))
        assertTrue(PlayStoreIconGuide.adMenu("광고 정보", "")!!.contains("[광고 메뉴]"))
        assertNull(PlayStoreIconGuide.adMenu("추가 옵션", "인기 차트"))
    }

    @Test fun topChipsAndTabsWithDuplicatedOrStateLabels() {
        listOf("프리미엄", "Windows PC", "신규", "도서", "내 페이지", "어린이", "추천").forEach { assertNotNull(it, PlayStoreIconGuide.match(it)) }
        assertTrue(PlayStoreIconGuide.match("게임 게임")!!.contains("[게임]"))
        assertTrue(PlayStoreIconGuide.match("게임, 탭")!!.contains("[게임]"))
        assertTrue(PlayStoreIconGuide.match("도서 탭")!!.contains("[도서]"))
        assertNull(PlayStoreIconGuide.match("게임 테마 업데이트!"))
        assertNull(PlayStoreIconGuide.match("설치됨"))
    }

    @Test fun detailRatingSummaryAndDeviceChips() {
        assertTrue(PlayStoreIconGuide.match("4.5 별표 리뷰 12만개")!!.contains("[별점과 리뷰 수]"))
        assertTrue(PlayStoreIconGuide.match("카카오톡 Kakao Corp. 별표 4.5개 중 4.5개를 받았습니다. 설치됨")!!.contains("[앱 줄]"))
        assertTrue(PlayStoreIconGuide.isDeviceRow("휴대전화 태블릿 XR 데스크톱"))
        assertTrue(PlayStoreIconGuide.isDeviceRow("Phone Tablet Chromebook"))
        assertFalse(PlayStoreIconGuide.isDeviceRow("휴대전화"))
        assertTrue(PlayStoreIconGuide.checkable("어린이")!!.contains("[어린이]"))
        assertEquals(PlayStoreIconGuide.CHECK_MESSAGE, PlayStoreIconGuide.checkable("카카오페이지"))
    }

    @Test fun reviewCardsAreNotCheckBoxesOrAppRows() {
        val card = "홍길동 별표 5개 중 4개를 받았습니다. 2025년 11월 3일 글씨가 커서 좋아요 52명이 이 리뷰가 유용하다고 평가함"
        assertTrue(PlayStoreIconGuide.checkable(card)!!.contains("[리뷰]"))
        assertTrue(PlayStoreIconGuide.match(card)!!.contains("[리뷰]"))
        assertEquals(PlayStoreIconGuide.CHECK_MESSAGE, PlayStoreIconGuide.checkable(""))
    }

    @Test fun manageTabChipsAndOverviewRows() {
        // 대화 98: 칩이 [고르는 칸]으로 나오던 문제
        assertTrue(PlayStoreIconGuide.checkable("이 기기")!!.contains("[이 기기]"))
        assertTrue(PlayStoreIconGuide.checkable("업데이트 있음")!!.contains("골라 보여"))
        assertTrue(PlayStoreIconGuide.checkable("보관처리됨")!!.contains("[보관처리됨]"))
        assertTrue(PlayStoreIconGuide.match("최근 업데이트된 앱순")!!.contains("[정렬]"))
        assertTrue(PlayStoreIconGuide.match("유해한 앱 없음 Play 프로텍트가 어제 검사함")!!.contains("프로텍트"))
        assertTrue(PlayStoreIconGuide.match("46GB/117GB 사용 중")!!.contains("[저장 공간]"))
        assertTrue(PlayStoreIconGuide.match("내 참여 내역")!!.contains("댓글"))
        // 설치된 앱 줄은 그대로, 그 줄의 ⌄만 펼치기
        val row = "똑닥 - 병원 예약/접수, 실시간 대기순서 252MB • 2시간 전에 업데이트됨"
        assertTrue(PlayStoreIconGuide.match(row)!!.contains("[설치된 앱 줄]"))
        assertTrue(PlayStoreIconGuide.expandToggle("", row)!!.contains("[펼치기]"))
        assertNull(PlayStoreIconGuide.expandToggle("Google Meet", row))
        assertNull(PlayStoreIconGuide.expandToggle("", "스폰서 · 추천"))
        // 대화 100: 프로필 메뉴 창
        assertTrue(PlayStoreIconGuide.match("앱 및 기기 관리")!!.contains("[앱 및 기기 관리]"))
        assertTrue(PlayStoreIconGuide.match("앱 및 기기 관리 앱 및 기기 관리")!!.contains("[앱 및 기기 관리]"))
        assertTrue(PlayStoreIconGuide.match("Google 계정 관리")!!.contains("[Google 계정 관리]"))
        assertTrue(PlayStoreIconGuide.match("결제 및 정기 결제")!!.contains("돈"))
    }
}
