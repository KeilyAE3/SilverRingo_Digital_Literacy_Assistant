package com.silverlingo.app.service

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

/**
 * 범용 모드: 어떤 앱·휴대폰 화면이든 흔한 공통 아이콘(☰ ← ⋮ 🔍 ✕ ⚙ 등)의 뜻을 쉬운 말로 풀어줌
 * 버튼의 숨은 설명(contentDescription)으로만 판별하며, 앱별 고유 기능은 해석하지 않음
 */
object UniversalGuide {

    private class CommonIcon(val keys: List<String>, val message: String)

    private const val SEARCH_MESSAGE = "🔍 [찾기] 버튼이에요. 누르고 찾고 싶은 것을 적으면 돼요."

    // 위에서부터 먼저 맞는 항목을 씀 ("옵션 더보기"·"알림 설정"처럼 두 뜻이 겹치는 설명 때문에 순서가 중요)
    private val ICONS = listOf(
        CommonIcon(listOf("추가", "새로 만들기"), "＋ [추가] 버튼이에요. 새로 만들거나 더 넣을 때 눌러요."),
        // ＋ 모양에도 "더보기" 설명을 붙이는 앱이 있어 모양(⋮)은 말하지 않음
        CommonIcon(listOf("more options", "더보기", "기타 옵션", "옵션 더 보기"), "[더보기] 버튼이에요. 누르면 숨어 있는 메뉴가 더 나와요."),
        CommonIcon(listOf("navigation drawer", "open navigation", "메뉴 열기", "메뉴", "menu"), "☰ [메뉴] 버튼이에요. 줄 세 개를 누르면 여러 기능 목록이 나와요."),
        CommonIcon(listOf("navigate up", "뒤로", "back", "이전 화면"), "← [뒤로] 버튼이에요. 누르면 바로 전 화면으로 돌아가요."),
        CommonIcon(listOf("close", "닫기"), "✕ [닫기] 버튼이에요. 누르면 지금 창이 닫혀요."),
        CommonIcon(listOf("settings", "설정"), "⚙ [설정] 버튼이에요. 글자 크기나 소리 같은 것을 바꾸는 곳이에요."),
        CommonIcon(listOf("voice search", "음성 검색"), "🎤 [말로 찾기] 버튼이에요. 누르고 찾고 싶은 것을 말하면 돼요."),
        CommonIcon(listOf("search", "검색"), SEARCH_MESSAGE),
        CommonIcon(listOf("share", "공유"), "[공유] 버튼이에요. 지금 보는 것을 다른 사람에게 보낼 때 눌러요."),
        CommonIcon(listOf("overview", "recent apps", "최근 앱", "최근 실행"), "||| [최근 앱] 버튼이에요. 방금 쓰던 앱 목록이 나와요."),
        CommonIcon(listOf("home", "홈"), "○ [홈] 버튼이에요. 누르면 처음 바탕화면으로 가요."),
        CommonIcon(listOf("notification", "알림"), "🔔 [알림] 버튼이에요. 새로 온 소식을 볼 수 있어요."),
        // 알림창의 빠른 설정 버튼
        CommonIcon(listOf("wi-fi", "wifi", "와이파이"), "[와이파이] 버튼이에요. 인터넷 연결을 켜고 끌 수 있어요."),
        CommonIcon(listOf("bluetooth", "블루투스"), "[블루투스] 버튼이에요. 무선 이어폰 같은 기기와 연결할 때 켜요."),
        CommonIcon(listOf("flashlight", "torch", "손전등", "플래시"), "[손전등] 버튼이에요. 누르면 휴대폰 뒤쪽 불빛이 켜지고 꺼져요."),
        CommonIcon(listOf("airplane", "비행기"), "[비행기 탑승 모드] 버튼이에요. 켜면 전화와 인터넷이 끊기니 조심하세요."),
        CommonIcon(listOf("auto-rotate", "rotate", "화면 회전", "자동 회전"), "[화면 회전] 버튼이에요. 휴대폰을 눕히면 화면도 같이 돌아가게 해요."),
        CommonIcon(listOf("sound", "소리", "진동", "무음"), "[소리] 버튼이에요. 누를 때마다 소리·진동·무음으로 바뀌어요.")
    )

    // 접근성 서비스를 감지하면 앱이 강제 종료될 수 있는 보안 앱 (shortcut: 대표 앱만 등록, 발견될 때마다 추가)
    private val SECURE_PACKAGES = setOf(
        "kr.go.minwon.m",              // 정부24
        "viva.republica.toss",         // 토스
        "com.kakaobank.channel",       // 카카오뱅크
        "com.kbstar.kbbank",           // KB스타뱅킹
        "com.shinhan.sbanking",        // 신한 SOL뱅크
        "com.wooribank.smart.npib",    // 우리WON뱅킹
        "com.kebhana.hanapush",        // 하나원큐
        "nh.smart.banking"             // NH스마트뱅킹
    )

    const val MAX_ITEMS = 15  // 대화 96: 10 → 15 (2층 전용 사전으로 항목이 늘어 아래 탭·[설치]가 잘리던 문제)

    fun isSecureApp(pkg: String): Boolean =
        pkg in SECURE_PACKAGES || pkg.contains("bank", ignoreCase = true)

    private val BADGE_KEYS = listOf("알림", "읽지 않은", "새 메시지", "notification", "unread")

    /** [isInputBox]: 옆으로 긴 입력칸 (구글 검색창처럼 버튼이 아닌 검색"창") */
    fun matchIcon(label: String, isInputBox: Boolean = false): String? {
        // 사진 설명·게시글 제목처럼 긴 설명은 아이콘이 아님 ("검색 결과 사진" 등이 [찾기]로 잡히는 것 방지)
        if (label.length > 40) return null
        val lower = label.lowercase()
        // 앱 아이콘 오른쪽 위 숫자 배지 (예: "카카오톡, 새 알림 3개") — [알림] 버튼으로 잘못 설명되던 것
        if (lower.any { it.isDigit() } && BADGE_KEYS.any { lower.contains(it) }) {
            val app = label.substringBefore(',', "").trim()
            val who = if (app.isNotEmpty()) "[$app] 그림" else "이 그림"
            return "$who 오른쪽 위의 숫자는 아직 확인하지 않은 새 소식 개수예요. 누르면 볼 수 있어요."
        }
        val message = ICONS.firstOrNull { icon -> icon.keys.any { lower.contains(it) } }?.message
        if (isInputBox && message == SEARCH_MESSAGE) {
            return if (lower.contains("google") || lower.contains("구글")) GOOGLE_BOX_MESSAGE
            else "🔍 [검색창]이에요. 여기를 누르고 궁금한 것을 적으면 찾아줘요."
        }
        return message
    }

    // 어르신은 "구글"이라는 글자보다 알록달록한 G 그림으로 기억하심 (링이 G 그림까지 함께 둘러쌈)
    private const val GOOGLE_BOX_MESSAGE =
        "왼쪽에 알록달록한 [G] 그림이 있는 이 긴 칸이 [구글 검색창]이에요. 여기를 누르고 궁금한 것을 적으면 인터넷에서 찾아줘요."

    // 바탕화면 구글 위젯은 숨은 설명 없이 구글 앱의 꼬리표(view id)만 붙어 있는 경우가 있어 꼬리표로도 판별
    private fun isGoogleSearchBar(node: AccessibilityNodeInfo): Boolean {
        val ids = buildString {
            append(node.viewIdResourceName ?: "")
            for (i in 0 until node.childCount) append(' ').append(node.getChild(i)?.viewIdResourceName ?: "")
        }
        return ids.contains("googlequicksearchbox") && ids.contains("search")
    }

    /**
     * 지금 사람 눈에 보이는 창들의 루트 노드 (윗창부터)
     * 알림창처럼 화면 대부분을 덮는 창이 있으면 그 아래 앱은 가려져 있으므로 그 창까지만 봄
     */
    fun visibleRoots(windows: List<AccessibilityWindowInfo>, ownPackage: String, screenHeight: Int): List<AccessibilityNodeInfo> {
        val roots = mutableListOf<AccessibilityNodeInfo>()
        val bounds = Rect()
        for (window in windows) {
            if (window.type == AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY ||
                window.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD) continue
            val root = window.root ?: continue
            // 춘식이가 띄운 플로팅 창은 제외 (춘식이 앱 화면 자체는 TYPE_APPLICATION이라 해석 대상)
            if (window.type == AccessibilityWindowInfo.TYPE_SYSTEM && root.packageName == ownPackage) continue
            roots += root
            window.getBoundsInScreen(bounds)
            if (bounds.height() > screenHeight * 0.6f) break
        }
        return roots
    }

    fun hasPasswordField(node: AccessibilityNodeInfo?): Boolean {
        if (node == null) return false
        if (node.isPassword && node.isVisibleToUser) return true
        for (i in 0 until node.childCount) {
            if (hasPasswordField(node.getChild(i))) return true
        }
        return false
    }

    /** 공통 아이콘으로 판별된 버튼들을 위→아래, 왼→오른 순서로 (최대 MAX_ITEMS개) */
    fun collectTargets(roots: List<AccessibilityNodeInfo>): List<Pair<AccessibilityNodeInfo, String>> {
        val found = mutableListOf<Triple<AccessibilityNodeInfo, Rect, String>>()
        val digits = mutableListOf<Pair<AccessibilityNodeInfo, Rect>>()
        roots.forEach { collect(it, found, digits) }
        if (digits.isNotEmpty()) {
            val (pad, padRect) = keypadContainer(digits)
            found += Triple(pad, padRect, PhoneGuide.KEYPAD_MESSAGE)
        }
        return found
            .distinctBy { it.second }
            .distinctBy { it.third }  // 최근기록의 부재중 줄이 여러 개여도 한 번만 설명
            .sortedWith(compareBy({ it.second.top / 24 }, { it.second.left }))  // 같은 줄(24px 이내)은 왼쪽부터
            .take(MAX_ITEMS)
            .map { it.first to it.third }
    }

    private fun collect(
        node: AccessibilityNodeInfo?,
        out: MutableList<Triple<AccessibilityNodeInfo, Rect, String>>,
        digits: MutableList<Pair<AccessibilityNodeInfo, Rect>>
    ) {
        if (node == null || !node.isVisibleToUser) return
        val pkg = node.packageName?.toString() ?: ""
        val isSettings = pkg in SettingsIconGuide.PACKAGES
        // 조절 막대(밝기·음량)는 누르는 버튼이 아니라서 isClickable이 아님
        val isSlider = isSettings && (node.rangeInfo != null || node.className?.contains("SeekBar") == true)
        val isMessage = pkg in MessageIconGuide.PACKAGES
        val isPlay = pkg in PlayStoreIconGuide.PACKAGES
        // 메시지의 문자 쓰는 칸은 누르기 표시가 없을 수 있어 입력칸도 수집
        if (node.isClickable || isSlider || (isMessage && node.isEditable)) {
            val rect = Rect().also { node.getBoundsInScreen(it) }
            if (rect.width() > 10 && rect.height() > 10 && rect.top >= 0 && mostlyVisible(node, rect)) {
                // Play 스토어 기기 탭 줄: 칸 이름이 무엇으로 오든 줄 전체를 한 번만 짚음 (대화 92)
                if (isPlay) deviceRow(node)?.let { row ->
                    out += Triple(row, Rect().also { row.getBoundsInScreen(it) }, PlayStoreIconGuide.DEVICE_ROW_MESSAGE)
                    return
                }
                val message = when {
                    isSlider -> SettingsIconGuide.sliderMessage(deepLabel(node, 1) + " " + deepLabel(node.parent, 2))
                    // 설정 메뉴는 "제목 + 요약" 글자가 안쪽 여러 칸에 있어 모아서 판별
                    isSettings -> SettingsIconGuide.match(deepLabel(node, 4))
                    isMessage -> MessageIconGuide.match(node, rect, deepLabel(node, 2))
                    isPlay -> if (node.isCheckable) PlayStoreIconGuide.checkable(deepLabel(node, 3))
                        else PlayStoreIconGuide.match(deepLabel(node, 3))
                            ?: PlayStoreIconGuide.adMenu(node.contentDescription?.toString() ?: "", deepLabel(node.parent, 2))
                            ?: PlayStoreIconGuide.expandToggle(node.contentDescription?.toString() ?: "", deepLabel(node.parent, 3))
                    else -> phoneMessage(node, rect, digits)
                } ?: run {
                    val isInputBox = node.isEditable || rect.width() > rect.height() * 4
                    // 설정의 "알림"·"홈 화면" 같은 메뉴 글자가 범용 [알림]·[홈] 버튼으로 잡히지 않도록, 설정에서는 아이콘 설명만 범용 사전에 넘김
                    // 메시지 목록 안(대화방·말풍선)의 글자는 개인 내용 → "홈", "검색" 같은 단어가 있어도 범용 설명 안 함
                    val label = when {
                        isMessage && MessageIconGuide.inList(node) -> ""
                        isSettings || isMessage || isPlay -> node.contentDescription?.toString() ?: ""
                        else -> buttonLabel(node)
                    }
                    if (isInputBox && isGoogleSearchBar(node)) GOOGLE_BOX_MESSAGE else matchIcon(label, isInputBox)
                }
                if (message == DIGIT_TAKEN) return
                if (message != null) {
                    out += Triple(node, rect, message)
                    return
                }
            }
        }
        for (i in 0 until node.childCount) collect(node.getChild(i), out, digits)
    }

    private const val DIGIT_TAKEN = "digit"

    // 칸 바로 위 2단계 안에서 기기 이름이 여럿 적힌 짧은 줄을 찾음
    private fun deviceRow(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var parent = node.parent
        repeat(2) {
            val row = parent ?: return null
            if (PlayStoreIconGuide.isDeviceRow(deepLabel(row, 3))) return row
            parent = row.parent
        }
        return null
    }

    // 스크롤 끝에 반쯤 걸친 버튼은 어르신 눈에 안 보이는데 설명되던 문제 (대화 85): 창 안에 60% 이상 보일 때만
    private fun mostlyVisible(node: AccessibilityNodeInfo, rect: Rect): Boolean {
        val window = node.window ?: return true
        val shown = Rect().also { window.getBoundsInScreen(it) }
        if (!shown.intersect(rect)) return false
        return shown.height() >= rect.height() * 0.6f && shown.width() >= rect.width() * 0.6f
    }

    // 2층(전화): 전화 앱이면 전화 사전 먼저 (숫자 버튼은 모아 두었다가 숫자판 하나로)
    private fun phoneMessage(node: AccessibilityNodeInfo, rect: Rect, digits: MutableList<Pair<AccessibilityNodeInfo, Rect>>): String? {
        val pkg = node.packageName?.toString() ?: return null
        if (pkg !in PhoneGuide.PACKAGES) return null
        // 최근기록 줄은 이름·번호·"부재중" 글자가 안쪽 여러 칸에 흩어져 있어 안쪽 글자를 모두 모아 판별
        val label = deepLabel(node, 3).trim()
        if (PhoneGuide.isKeypadDigit(label)) {
            digits += node to rect
            return DIGIT_TAKEN
        }
        return PhoneGuide.match(label, pkg, iconOnly = node.childCount == 0 && node.text.isNullOrBlank())
    }

    private fun deepLabel(node: AccessibilityNodeInfo?, depth: Int): String {
        if (node == null) return ""
        val own = node.contentDescription?.takeIf { it.isNotBlank() } ?: node.text ?: ""
        if (depth == 0) return own.toString()
        return buildString {
            append(own)
            for (i in 0 until node.childCount) append(' ').append(deepLabel(node.getChild(i), depth - 1))
        }.replace(Regex("\\s+"), " ")
    }

    // 숫자 버튼 전부를 감싸는 가장 가까운 부모 (링이 숫자판 전체를 둘러싸도록)
    private fun keypadContainer(digits: List<Pair<AccessibilityNodeInfo, Rect>>): Pair<AccessibilityNodeInfo, Rect> {
        val all = Rect(digits[0].second).apply { digits.forEach { union(it.second) } }
        var current = digits[0].first
        val bounds = Rect()
        repeat(6) {
            val parent = current.parent ?: return digits[0]
            parent.getBoundsInScreen(bounds)
            if (bounds.contains(all)) return parent to Rect(bounds)
            current = parent
        }
        return digits[0]
    }

    // 아이콘 버튼은 보통 자기 자신이나 바로 안쪽 이미지에 설명이 붙음. 긴 글자 버튼("설정한 알림 보기" 등)은 공통 아이콘이 아니므로 제외
    private fun buttonLabel(node: AccessibilityNodeInfo): String {
        node.contentDescription?.takeIf { it.isNotBlank() }?.let { return it.toString() }
        for (i in 0 until node.childCount) {
            node.getChild(i)?.contentDescription?.takeIf { it.isNotBlank() }?.let { return it.toString() }
        }
        return node.text?.takeIf { it.length <= 6 }?.toString() ?: ""
    }
}
