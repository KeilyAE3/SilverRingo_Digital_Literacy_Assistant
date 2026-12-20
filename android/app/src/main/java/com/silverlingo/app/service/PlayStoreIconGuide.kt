package com.silverlingo.app.service

/**
 * 기본 앱 전용 해석 (2층) — APP-06 Google Play 스토어
 * 명세 범위: 메인(앱 검색창·게임/앱 탭·카테고리), 검색 결과(앱 줄·광고 앱), 앱 상세(설치·열기·업데이트·제거·평점·앱 정보·결제),
 * 앱 관리(앱 및 기기 관리·모두 업데이트·관리 탭)
 * 돈이 나가는 버튼(가격·구매·구독)은 설명 대신 경고만 함 (재발 방지 D3)
 * 버튼 이름은 추정 → QA에서 실제 화면 글자로 보정
 */
object PlayStoreIconGuide {

    val PACKAGES = setOf("com.android.vending")

    const val MONEY_WARNING = "💳 [돈이 나가는 버튼]이에요. 누르면 결제가 될 수 있어요! 혼자 누르지 말고 가족과 먼저 상의하세요."

    private class Entry(val keys: List<String>, val message: String, val exact: Boolean = true)

    // "100만 회 이상 설치", "최근 업데이트"처럼 설명 글 속 단어에 잡히지 않도록 버튼 이름은 똑같을 때만 (재발 방지 A2·A10)
    private val ENTRIES = listOf(
        Entry(listOf("설치", "install"), "⬇ [설치] 버튼이에요. 누르면 이 앱을 휴대폰에 받아요. 무료 앱은 돈이 나가지 않아요."),
        Entry(listOf("열기", "open"), "▶ [열기] 버튼이에요. 이미 받아 둔 앱이라 누르면 바로 실행돼요."),
        Entry(listOf("업데이트", "update"), "🔄 [업데이트] 버튼이에요. 앱을 최신으로 고쳐 받아요. 돈은 들지 않아요."),
        Entry(listOf("제거", "uninstall"), "🗑 [제거] 버튼이에요. 이 앱을 휴대폰에서 지워요. 나중에 다시 받을 수 있어요."),
        Entry(listOf("모두 업데이트", "update all"), "🔄 [모두 업데이트] 버튼이에요. 업데이트할 앱을 한 번에 전부 최신으로 받아요."),
        Entry(listOf("게임", "games"), "🎮 [게임]이에요. 누르면 게임 앱만 모아서 보여줘요."),
        Entry(listOf("앱", "apps"), "📱 [앱]이에요. 누르면 게임이 아닌 앱만 모아서 보여줘요."),
        Entry(listOf("검색", "search"), "🔍 [검색] 탭이에요. 누르면 앱 이름을 적어서 찾는 화면이 나와요."),
        Entry(listOf("카테고리", "categories"), "🗂 [카테고리]예요. 사진·건강·금융처럼 종류별로 앱을 골라 볼 수 있어요."),
        Entry(listOf("인기 차트", "인기차트", "top charts"), "🏆 [인기 차트]예요. 사람들이 많이 받은 앱 순위를 보여줘요."),
        // 위쪽 고르기 탭(대화 87 QA): 이름은 실기기 글자, Windows PC·내 페이지 뜻은 사용자 확인(대화 88)
        Entry(listOf("추천", "for you"), "⭐ [추천]이에요. 나에게 맞을 만한 앱을 골라서 보여줘요."),
        Entry(listOf("신규", "new"), "🆕 [신규]예요. 새로 나온 앱·게임을 모아서 보여줘요."),
        Entry(listOf("프리미엄", "premium"), "💎 [프리미엄]이에요. 광고가 없거나 기능이 더 많은 앱·게임을 모은 곳이에요. 돈을 내야 하는 것이 많으니 받기 전에 가격을 꼭 확인하세요."),
        Entry(listOf("windows pc", "windows"), "💻 [Windows PC]예요. 컴퓨터의 구글 플레이 게임즈에서도 설치할 수 있는 게임을 모아 둔 곳이에요."),
        Entry(listOf("어린이", "kids"), "🧸 [어린이]예요. 아이에게 맞는 앱을 나이별로 모아 둔 곳이에요."),
        Entry(listOf("도서", "books"), "📚 [도서]예요. 전자책·오디오북을 고르는 곳이에요. 책은 돈을 내야 하는 것이 많아요."),
        Entry(listOf("내 페이지", "my page"), "👤 [내 페이지]예요. 내가 해 본 게임, 받을 수 있는 상품·혜택, 다시 플레이할 게임이 모여 있어요."),
        Entry(listOf("개요", "overview"), "📋 [개요] 탭이에요. 업데이트할 앱이 있는지, 저장 공간이 얼마나 남았는지 한눈에 보여줘요."),
        Entry(listOf("관리", "manage"), "🗂 [관리] 탭이에요. 휴대폰에 설치된 앱 목록을 보고 필요 없는 앱을 지울 수 있어요."),
        // 앱 및 기기 관리 [관리] 탭 칩(대화 98 실기기). 칩은 체크 칸 모양이라 이름이 없으면 [고르는 칸]으로 잘못 나왔음 (A25)
        Entry(listOf("이 기기", "this device"), "📱 [이 기기]예요. 누르면 이 기기·다른 기기 중 어느 기기에 설치된 앱을 볼지 고르는 목록이 나와요."),
        Entry(listOf("업데이트 있음", "updates available"), "🔔 [업데이트 있음]이에요. 누르면 업데이트할 앱만 골라 보여 줘요."),
        Entry(listOf("보관처리됨", "보관 처리됨", "archived"), "📦 [보관처리됨]이에요. 누르면 공간을 아끼려고 앱만 지우고 아이콘·데이터는 남겨 둔 앱이 나와요. 누르면 다시 받을 수 있어요."),
        // 아래는 앞부분만 같아도 맞춤
        Entry(listOf("앱 및 게임 검색", "google play 검색", "앱 검색", "search for apps", "search apps"),
            "🔍 [앱 검색창]이에요. 여기를 누르고 앱 이름(예: 카카오톡)을 적으면 찾아줘요.", exact = false),
        Entry(listOf("앱 및 기기 관리", "manage apps"), "📲 [앱 및 기기 관리]예요. 업데이트할 앱과 설치된 앱을 여기서 한꺼번에 관리해요.", exact = false),
        Entry(listOf("업데이트 있음", "업데이트 가능", "업데이트 사용 가능", "updates available"), "🔔 [업데이트할 앱 목록]이에요. 이미 설치한 앱 중에 최신으로 고쳐 받을 앱이 모여 있어요.", exact = false),
        Entry(listOf("평점 및 리뷰", "ratings and reviews"), "⭐ [평점 및 리뷰]예요. 앱에 매긴 별점(5점 만점)과 후기를 볼 수 있어요.", exact = false),
        Entry(listOf("이 앱 정보", "about this app"), "ℹ [앱 정보]예요. 이 앱이 무엇을 하는 앱인지 설명이 나와요.", exact = false),
        // 정렬 버튼: 지금 정렬 이름이 글자로 붙어 옴(최근 업데이트된 앱순·이름순…)
        Entry(listOf("최근 업데이트된 앱순", "최근 사용", "최근 추가", "이름순", "크기순", "정렬", "sort"), "↕ [정렬]이에요. 누르면 앱 목록을 최근 업데이트순·이름순·크기순 등으로 바꿔 볼 수 있어요.", exact = false),
        // [개요] 탭 줄 (대화 98 실기기)
        Entry(listOf("유해한 앱", "play 프로텍트", "play protect"), "🛡 [Play 프로텍트]예요. 구글이 휴대폰 앱 중에 나쁜 앱이 있는지 검사한 결과예요. 누르면 검사 화면이 나와요.", exact = false),
        Entry(listOf("모든 앱이 최신", "all apps up to date"), "✅ [모든 앱이 최신 버전]이에요. 지금은 업데이트할 앱이 없다는 뜻이에요.", exact = false),
        Entry(listOf("최근 업데이트 보기", "see recent updates"), "🕘 [최근 업데이트 보기]예요. 누르면 최근에 업데이트된 앱 목록이 나와요.", exact = false),
        Entry(listOf("앱을 기기로 동기화", "sync apps"), "🔄 [앱을 기기로 동기화]예요. 워치·다른 기기에 앱을 같이 설치하는 곳이에요. 보통은 쓸 일이 없어요.", exact = false),
        Entry(listOf("내 참여 내역"), "👍 [내 참여 내역]이에요. 누르면 내가 Play 스토어에서 누른 좋아요·남긴 댓글·게시물을 모아 보는 화면이 나와요.", exact = false),
        // 프로필 메뉴 창의 [Google 계정 관리]는 구글 계정 설정이 열림 → 아래 "google 계정"([내 계정 메뉴])보다 먼저 (대화 100)
        Entry(listOf("google 계정 관리", "manage your google account"), "🔑 [Google 계정 관리]예요. 누르면 구글 계정(이름·비밀번호·보안) 설정 화면이 나와요. 앱 관리는 아래 [앱 및 기기 관리]예요.", exact = false),
        Entry(listOf("계정 및 설정", "google 계정", "계정", "account"), "👤 [내 계정 메뉴]예요. 누르면 [앱 및 기기 관리]에서 업데이트·삭제를 할 수 있어요.", exact = false)
    )

    private val PRICE = Regex("^(₩|￦|\\$)\\s?[0-9][0-9,.]*$|^[0-9][0-9,]*\\s?원$")
    private val MONEY_KEYS = listOf("구매", "구독", "결제", "buy", "subscribe", "purchase")
    private val RATING_KEYS = listOf("별표", "별점", "평점", "rated", "stars")
    private val AD_KEYS = listOf("광고", "스폰서", "sponsored", "ad ·", "ad·")
    private val SIZE = Regex("[0-9][0-9.,]*\\s?(mb|gb|kb)")
    // 앞부분 일치 메뉴는 짧은 메뉴 줄에서만 (게임 소식 카드 "○○ 테마 업데이트!"처럼 긴 카드가 [업데이트할 앱 목록]으로 잡히던 문제, 대화 85)
    private const val MENU_MAX = 30
    private val STORAGE = Regex("[0-9.,]+\\s?(gb|mb|tb)\\s?/\\s?[0-9.,]+\\s?(gb|mb|tb).*(사용|used)")
    private val INSTALLED = listOf("업데이트됨", "설치됨", "updated", "installed")

    const val CHECK_MESSAGE = "☑ [고르는 칸]이에요. 지우거나 업데이트할 앱을 고를 때 눌러요. 고른 뒤 위에 나오는 버튼을 누르면 돼요."

    fun match(label: String): String? {
        val lower = label.trim().replace(Regex("\\s+"), " ").lowercase()
        if (lower.isEmpty()) return null
        // 돈: 가격만 적힌 버튼(₩1,200) 또는 짧은 구매·구독 버튼
        if (PRICE.matches(lower) || (lower.length <= 12 && MONEY_KEYS.any { lower.contains(it) })) return MONEY_WARNING
        val names = names(lower)
        ENTRIES.firstOrNull { e -> e.keys.any { if (e.exact) it in names else lower.length <= MENU_MAX && lower.startsWith(it) } }?.let { return it.message }
        // 앱 및 기기 관리의 설치된 앱 줄: "카카오페이지 711MB · 오전 1:12에 업데이트됨"
        if (lower.length <= 120 && isInstalledRow(lower)) {
            return "📦 [설치된 앱 줄]이에요. 앱 이름·차지하는 용량(MB·GB)·업데이트한 날짜가 보여요. 오른쪽 칸을 고르면 지울 수 있어요."
        }
        // [개요] 탭 저장 공간 "46GB/117GB 사용 중"
        if (lower.length <= 40 && STORAGE.containsMatchIn(lower)) {
            return "💾 [저장 공간]이에요. 휴대폰 저장 공간을 얼마나 썼는지 보여 줘요. 꽉 차면 안 쓰는 앱을 [관리] 탭에서 지우면 돼요."
        }
        review(lower)?.let { return it }
        // 앱 상세의 별점·리뷰 수 칸("4.5 별표, 리뷰 12만개")은 짧고 "리뷰"가 있음 → 앱 줄 아님 (대화 89)
        if (lower.length <= 40 && listOf("리뷰", "review").any { lower.contains(it) }) {
            return "⭐ [별점과 리뷰 수]예요. 이 앱을 써 본 사람들이 매긴 별점(5점 만점)과 후기 개수예요."
        }
        // 검색 결과·추천 목록의 앱 줄: 이름·회사·별점이 한 덩어리 (글자 내용은 말풍선에 옮기지 않음)
        if (lower.length in 8..200 && RATING_KEYS.any { lower.contains(it) }) {
            return if (AD_KEYS.any { lower.contains(it) })
                "📢 [광고 앱]이에요. 돈을 내고 맨 위에 올린 앱이라, 찾던 앱이 맞는지 이름과 만든 회사를 꼭 확인하세요."
            else "📦 [앱 줄]이에요. 앱 이름·만든 회사·별점이 보여요. 누르면 자세한 설명과 [설치] 버튼이 나와요."
        }
        return null
    }

    // [설치] 아래 기기 탭 줄(휴대전화·태블릿·XR·데스크톱…)은 칸마다 말고 줄 하나로 한 번만 (대화 92)
    const val DEVICE_ROW_MESSAGE = "📱 [기기 고르기 줄]이에요. 휴대전화·태블릿처럼 어떤 기기로 쓴 사람의 리뷰를 볼지 고르는 곳이에요. 보통은 그대로 두면 돼요."
    private val DEVICE_KEYS = listOf("휴대전화", "태블릿", "xr", "데스크톱", "크롬북", "chromebook", "워치", "watch", "tv", "자동차", "phone", "tablet", "desktop")

    /** 칸들을 감싼 줄의 글자에 기기 이름이 2개 이상이고 짧으면(칸 이름만 있는 줄) 기기 탭 줄 */
    fun isDeviceRow(rowLabel: String): Boolean {
        val lower = rowLabel.lowercase()
        return lower.length <= 80 && DEVICE_KEYS.count { lower.contains(it) } >= 2
    }

    private val REVIEW_DATE = Regex("[0-9]{4}년 ?[0-9]{1,2}월|[0-9]{4}\\. ?[0-9]{1,2}\\. ?[0-9]{1,2}")

    // 리뷰 카드: 별점 + 쓴 날짜가 한 덩어리 → 앱 줄·고르는 칸 아님 (대화 90). 글 내용은 말풍선에 옮기지 않음
    private fun review(lower: String): String? =
        if (REVIEW_DATE.containsMatchIn(lower) && (RATING_KEYS.any { lower.contains(it) } || lower.contains("유용")))
            "💬 [리뷰]예요. 이 앱을 써 본 사람이 남긴 별점과 후기예요. 읽어 보기만 하면 되고 누를 필요는 없어요."
        else null

    /** 체크 칸 모양 버튼: 위쪽 고르기 탭·리뷰 기기 칩·리뷰 카드를 먼저 보고, 짧은 이름 모를 칸만 [고르는 칸] (대화 89, 90) */
    fun checkable(label: String): String? {
        val lower = label.trim().replace(Regex("\\s+"), " ").lowercase()
        val names = names(lower)
        ENTRIES.firstOrNull { e -> e.exact && e.keys.any { it in names } }?.let { return it.message }
        review(lower)?.let { return it }
        return if (lower.length <= MENU_MAX) CHECK_MESSAGE else match(label)
    }

    // 탭은 설명+글자가 겹치거나("게임 게임") 뒤에 상태가 붙어("게임, 탭") 정확히 같지 않음 (대화 87). 짧은 줄에서만 정리
    private fun names(lower: String): List<String> {
        if (lower.length > MENU_MAX) return listOf(lower)
        val words = lower.split(" ")
        val half = words.size / 2
        val once = if (words.size % 2 == 0 && words.subList(0, half) == words.subList(half, words.size))
            words.subList(0, half).joinToString(" ") else lower
        return listOf(lower, once, once.substringBefore(",").trim().removeSuffix(" 탭"))
    }

    /**
     * ⋮ 같은 숨은 메뉴 버튼이 "스폰서·광고" 줄에 있으면 광고 메뉴 (범용 [더보기] 설명은 틀림, 대화 85)
     * [description]: 버튼의 숨은 설명, [rowLabel]: 버튼이 있는 줄의 글자
     */
    private fun isInstalledRow(lower: String) = lower.length <= 120 && SIZE.containsMatchIn(lower) && INSTALLED.any { lower.contains(it) }

    /** [관리] 탭 설치된 앱 줄의 ⌄: 이름 없는 화살표가 그 줄 안에 있으면 "새로운 기능" 펼치기 (대화 98 실기기). 앱 아이콘(앱 이름)은 제외 */
    fun expandToggle(description: String, rowLabel: String): String? {
        val desc = description.trim().lowercase()
        val isToggle = desc.isEmpty() || listOf("펼치기", "접기", "확장", "expand", "collapse", "자세히", "더보기", "새로운 기능").any { desc.contains(it) }
        if (!isToggle || !isInstalledRow(rowLabel.trim().replace(Regex("\\s+"), " ").lowercase())) return null
        return "⌄ [펼치기]예요. 누르면 이 앱이 이번 업데이트에서 바뀐 점(새로운 기능)이 아래에 펼쳐져요. 다시 누르면 접혀요."
    }

    fun adMenu(description: String, rowLabel: String): String? {
        val desc = description.lowercase()
        val row = rowLabel.lowercase()
        val isMenu = listOf("옵션", "더보기", "more", "광고", "ad ").any { desc.contains(it) }
        if (!isMenu || !(desc.contains("광고") || AD_KEYS.any { row.contains(it) })) return null
        return "⋮ [광고 메뉴]예요. 이 광고가 왜 보이는지 알려주고, 광고 설정을 바꾸는 곳이에요. 앱을 받는 버튼이 아니에요."
    }
}
