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
        Entry(listOf("게임", "games"), "🎮 [게임] 탭이에요. 게임 앱만 모아서 보여줘요."),
        Entry(listOf("앱", "apps"), "📱 [앱] 탭이에요. 게임이 아닌 앱을 종류별로 보여줘요."),
        Entry(listOf("검색", "search"), "🔍 [검색] 탭이에요. 누르면 앱 이름을 적어서 찾는 화면이 나와요."),
        Entry(listOf("카테고리", "categories"), "🗂 [카테고리]예요. 사진·건강·금융처럼 종류별로 앱을 골라 볼 수 있어요."),
        Entry(listOf("인기 차트", "top charts"), "🏆 [인기 차트]예요. 사람들이 많이 받은 앱 순위를 보여줘요."),
        Entry(listOf("관리", "manage"), "🗂 [관리] 탭이에요. 휴대폰에 설치된 앱 목록을 보고 필요 없는 앱을 지울 수 있어요."),
        // 아래는 앞부분만 같아도 맞춤
        Entry(listOf("앱 및 게임 검색", "google play 검색", "앱 검색", "search for apps", "search apps"),
            "🔍 [앱 검색창]이에요. 여기를 누르고 앱 이름(예: 카카오톡)을 적으면 찾아줘요.", exact = false),
        Entry(listOf("앱 및 기기 관리", "manage apps"), "📲 [앱 및 기기 관리]예요. 업데이트할 앱과 설치된 앱을 여기서 한꺼번에 관리해요.", exact = false),
        Entry(listOf("업데이트 가능", "업데이트 사용 가능", "updates available"), "🔔 [업데이트할 앱 목록]이에요. 최신으로 고쳐 받을 앱이 모여 있어요.", exact = false),
        Entry(listOf("평점 및 리뷰", "ratings and reviews"), "⭐ [평점 및 리뷰]예요. 다른 사람들이 준 별점(5점 만점)과 후기를 볼 수 있어요.", exact = false),
        Entry(listOf("이 앱 정보", "about this app"), "ℹ [앱 정보]예요. 이 앱이 무엇을 하는 앱인지 설명이 나와요.", exact = false),
        Entry(listOf("계정 및 설정", "google 계정", "계정", "account"), "👤 [내 계정 메뉴]예요. 누르면 [앱 및 기기 관리]에서 업데이트·삭제를 할 수 있어요.", exact = false)
    )

    private val PRICE = Regex("^(₩|￦|\\$)\\s?[0-9][0-9,.]*$|^[0-9][0-9,]*\\s?원$")
    private val MONEY_KEYS = listOf("구매", "구독", "결제", "buy", "subscribe", "purchase")
    private val RATING_KEYS = listOf("별표", "별점", "평점", "rated", "stars")
    private val AD_KEYS = listOf("광고", "sponsored", "ad ·", "ad·")

    fun match(label: String): String? {
        val lower = label.trim().replace(Regex("\\s+"), " ").lowercase()
        if (lower.isEmpty()) return null
        // 돈: 가격만 적힌 버튼(₩1,200) 또는 짧은 구매·구독 버튼
        if (PRICE.matches(lower) || (lower.length <= 12 && MONEY_KEYS.any { lower.contains(it) })) return MONEY_WARNING
        ENTRIES.firstOrNull { e -> e.keys.any { if (e.exact) lower == it else lower.startsWith(it) } }?.let { return it.message }
        // 검색 결과·추천 목록의 앱 줄: 이름·회사·별점이 한 덩어리 (글자 내용은 말풍선에 옮기지 않음)
        if (lower.length in 8..200 && RATING_KEYS.any { lower.contains(it) }) {
            return if (AD_KEYS.any { lower.contains(it) })
                "📢 [광고 앱]이에요. 돈을 내고 맨 위에 올린 앱이라, 찾던 앱이 맞는지 이름과 만든 회사를 꼭 확인하세요."
            else "📦 [앱 줄]이에요. 앱 이름·만든 회사·별점이 보여요. 누르면 자세한 설명과 [설치] 버튼이 나와요."
        }
        return null
    }
}
