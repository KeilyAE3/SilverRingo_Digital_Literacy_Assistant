package com.silverlingo.app.service

/**
 * 기본 앱 전용 해석 (2층) — APP-01 전화 (삼성 갤럭시 One UI 기본 앱)
 * 범용 모드와 같은 방식(로봇 탭 → 하나씩)으로 동작하되, 전화 앱 안에서는 같은 버튼도 전화 맥락에 맞게 설명
 * 여기서 못 알아본 버튼은 범용 아이콘 사전(UniversalGuide)으로 넘어감
 */
object PhoneGuide {

    const val DIALER_PACKAGE = "com.samsung.android.dialer"
    const val INCALL_PACKAGE = "com.samsung.android.incallui"
    const val CONTACTS_PACKAGE = "com.samsung.android.app.contacts"
    val PACKAGES = setOf(DIALER_PACKAGE, INCALL_PACKAGE, CONTACTS_PACKAGE)

    const val KEYPAD_MESSAGE = "🔢 [숫자판]이에요. 숫자를 하나씩 눌러 전화번호를 적어요. 다 누르면 아래 초록색 전화기를 누르세요."

    private class Entry(val keys: List<String>, val message: String, val maxLength: Int = 80, val exclude: List<String> = emptyList())

    // "수신 차단", "발신자 표시", "통화 기록 삭제" 같은 메뉴가 통화 종류·지우기로 잡히지 않도록 (재발 방지 A2)
    private val MENU_WORDS = listOf("차단", "설정", "표시", "목록", "기록 삭제")

    // 받는 중·통화 중 화면 (통화 중에도 "키패드"가 있어 전화 앱 탭과 뜻이 다름)
    private val INCALL = listOf(
        Entry(listOf("메시지", "message"), "💬 [메시지로 거절]이에요. 지금 못 받는다는 문자를 보내면서 전화를 끊어요."),
        Entry(listOf("수락", "받기", "answer"), "📞 [전화 받기] 초록색 전화기예요. 손가락으로 누른 채 옆으로 쭉 밀면 전화를 받아요."),
        Entry(listOf("거절", "decline", "reject"), "📵 [전화 거절] 빨간색 전화기예요. 누른 채 옆으로 쭉 밀면 받지 않고 끊어요."),
        Entry(listOf("통화 종료", "종료", "end call"), "📵 [통화 끊기] 빨간 버튼이에요. 누르면 통화가 끝나요."),
        Entry(listOf("스피커", "speaker"), "🔊 [스피커]예요. 누르면 휴대폰을 귀에 대지 않아도 소리가 크게 들려요."),
        Entry(listOf("음소거", "mute"), "🔇 [음소거]예요. 누르면 내 목소리가 상대방에게 안 들려요. 다시 누르면 풀려요."),
        Entry(listOf("키패드", "keypad"), "🔢 [숫자판]이에요. 통화 중 \"1번을 누르세요\" 같은 안내가 나오면 여기를 눌러 숫자를 눌러요.")
    )

    // 전화 앱(키패드·최근기록·연락처) 화면. 위에서부터 먼저 맞는 항목을 씀
    private val DIALER = listOf(
        // 최근기록의 통화 필터("통화 필터", "모든 통화")가 [전화 걸기]로 잡히던 문제 → 가장 먼저 판별 (재발 방지 A10)
        Entry(listOf("필터", "filter", "모든 통화", "통화 종류"), "🔽 [통화 기록 골라 보기]예요. 누르면 못 받은 전화만 보거나 전체 기록을 볼 수 있어요. 전화를 거는 버튼이 아니에요.", 30),
        // 최근기록 줄: 이름·번호·시간이 함께 붙어 길어서 글자 수 제한을 넉넉히 둠
        Entry(listOf("부재중", "missed"), "📕 [부재중 전화]예요. 빨간 표시는 내가 못 받은 전화예요. 이 줄을 누르면 다시 걸 수 있어요.", 120, MENU_WORDS),
        Entry(listOf("발신", "outgoing"), "📗 [건 전화]예요. 내가 걸었던 기록이에요. 이 줄을 누르면 다시 걸 수 있어요.", 120, MENU_WORDS),
        Entry(listOf("수신", "incoming"), "📘 [받은 전화]예요. 내가 받았던 기록이에요. 이 줄을 누르면 다시 걸 수 있어요.", 120, MENU_WORDS),
        Entry(listOf("연락처 추가", "새 연락처", "연락처에 추가", "add contact", "create contact"), "➕ [연락처 추가]예요. 전화번호를 이름과 함께 저장해 두면 다음부터 이름만 찾아서 걸 수 있어요."),
        Entry(listOf("최근기록", "최근 기록", "recents"), "🕘 [최근기록]이에요. 걸고 받은 전화 목록이에요. 못 받은 전화도 여기서 볼 수 있어요.", 20),
        Entry(listOf("키패드", "keypad"), "🔢 [키패드]예요. 전화번호를 직접 눌러서 거는 화면이에요.", 20),
        Entry(listOf("연락처", "contacts"), "👤 [연락처]예요. 저장해 둔 사람 이름 목록이에요. 이름을 누르면 전화를 걸 수 있어요.", 20),
        Entry(listOf("즐겨찾기", "favorites"), "⭐ [즐겨찾기]예요. 자주 거는 사람을 모아 두는 곳이에요.", 20),
        Entry(listOf("영상통화", "영상 통화", "video call"), "📹 [영상통화]예요. 얼굴을 보면서 통화해요. 그냥 전화는 초록색 전화기를 누르세요.", 20),
        // "통화"는 필터·기록·설정 등 여러 버튼에 섞여 나오므로 아주 짧은 이름("통화", "전화 걸기", "음성 통화")일 때만 걸기 버튼으로 봄
        Entry(listOf("전화 걸기", "통화", "call"), "📞 [전화 걸기] 초록색 전화기예요. 번호를 다 누른 뒤 이걸 누르면 전화가 걸려요.", 8, MENU_WORDS + listOf("필터", "기록", "보기", "모든")),
        Entry(listOf("지우기", "삭제", "backspace", "delete"), "⌫ [지우기]예요. 잘못 누른 숫자를 하나씩 지워요. 꾹 누르고 있으면 전부 지워져요.", 20, MENU_WORDS),
        Entry(listOf("검색", "search"), "🔍 [찾기]예요. 저장해 둔 사람을 이름이나 번호로 찾아요.", 20)
    )

    // 숫자판 버튼은 "1", "2 ABC", "*", "#" 처럼 생김 → 12개를 하나씩 설명하지 않고 숫자판 전체를 한 번에
    private val DIGIT = Regex("^[0-9*#＊＃](\\s.*)?$")

    fun isKeypadDigit(label: String): Boolean = DIGIT.matches(label.trim())

    fun match(label: String, pkg: String): String? {
        val lower = label.lowercase()
        val entries = if (pkg == INCALL_PACKAGE) INCALL else DIALER
        return entries.firstOrNull { e ->
            lower.length <= e.maxLength && e.keys.any { lower.contains(it) } && e.exclude.none { lower.contains(it) }
        }?.message
    }
}
