package com.silverlingo.app.service

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo

/**
 * 기본 앱 전용 해석 (2층) — APP-02 메시지 (삼성 갤럭시 기본 "메시지" 앱)
 * 명세 범위: 목록(대화방·안 읽은 표시·새 문자 쓰기), 작성(받는 사람 칸·연락처 고르기·문자 쓰는 칸), 대화(문자 쓰는 칸·보내기·첨부)
 * 개인정보: 문자 내용·이름은 판별에만 쓰고 말풍선에 절대 옮기지 않음. 목록 안(대화방·말풍선)은 줄 모양으로만 판별
 */
object MessageIconGuide {

    val PACKAGES = setOf("com.samsung.android.messaging")

    private class Entry(val keys: List<String>, val message: String, val maxLength: Int = 30, val exact: Boolean = false)

    // 목록 밖 버튼 (위에서부터 먼저 맞는 항목). 삼성 버튼 이름은 추정 → QA에서 실제 이름으로 보정
    private val BUTTONS = listOf(
        Entry(listOf("새 메시지", "메시지 작성", "새 대화", "대화 시작", "compose", "new message", "start chat"),
            "✏ [새 문자 쓰기] 버튼이에요. 누르면 받는 사람을 고르고 새 문자를 쓸 수 있어요."),
        // 말풍선 속 "보내기" 같은 글자에 잡히지 않도록 짧은 이름만 (재발 방지 A2)
        Entry(listOf("보내기", "전송", "send"), "➤ [보내기] 버튼이에요. 문자를 다 쓴 다음 누르면 상대에게 보내져요.", maxLength = 10),
        Entry(listOf("첨부", "attach"), "＋ [첨부] 버튼이에요. 누르면 사진·파일처럼 문자에 같이 넣을 것을 고르는 목록이 나와요."),
        Entry(listOf("갤러리", "이미지", "사진", "gallery", "image"), "🖼 [사진 넣기] 버튼이에요. 누르면 휴대폰에 있는 사진 목록이 나와요. 사진을 고르면 문자에 들어가요.", maxLength = 12),
        Entry(listOf("카메라", "camera"), "📷 [사진 찍어 보내기] 버튼이에요. 누르면 카메라가 켜져요. 찍은 사진이 문자에 들어가요.", maxLength = 12),
        Entry(listOf("대화", "conversations"), "💬 [대화] 탭이에요. 주고받은 문자 목록이 나와요.", exact = true)
    )

    // ⋮ 팝업 메뉴·메시지 설정 화면 (대화 97). 이름은 추정 → QA에서 실제 이름으로 보정
    // 정확히 같거나, 설정 줄처럼 "이름 + 요약"으로 시작할 때만 (재발 방지 A2·A16)
    private val MENUS = listOf(
        Entry(listOf("편집", "선택", "edit", "select"), "✅ [편집]이에요. 누르면 대화방마다 고르는 칸이 생겨서, 여러 개를 골라 지우거나 고정할 수 있어요."),
        Entry(listOf("휴지통", "trash", "recycle bin"), "🗑 [휴지통]이에요. 누르면 지운 문자 목록이 나와요. 여기서 다시 살릴 수 있어요."),
        Entry(listOf("설정", "settings"), "⚙ [설정]이에요. 누르면 메시지 알림·차단 같은 설정 화면이 나와요."),
        Entry(listOf("모두 읽음으로 표시", "읽음으로 표시", "모두 읽음", "mark all as read", "mark as read"), "👁 [읽음으로 표시]예요. 누르면 안 읽은 숫자 표시가 사라져요. 문자는 지워지지 않아요."),
        Entry(listOf("검색", "search"), "🔍 [검색]이에요. 누르면 찾을 말을 적는 칸이 나와요."),
        Entry(listOf("삭제", "대화 삭제", "delete"), "🗑 [삭제]예요. 누르면 정말 지울지 한 번 더 묻는 창이 나와요."),
        // "차단 번호 및 메시지"가 앞부분 일치로 [차단]에 먼저 걸리지 않도록 긴 이름을 위에
        Entry(listOf("차단 번호 및 메시지", "번호 및 스팸 차단", "스팸 차단", "차단 번호", "차단된 번호", "block numbers", "blocked numbers"),
            "⛔ [차단 번호]예요. 누르면 막아 둔 번호 목록이 나와요. 여기서 번호를 빼면 다시 문자를 받을 수 있어요."),
        Entry(listOf("차단", "번호 차단", "차단하기", "block", "block number"), "⛔ [차단]이에요. 누르면 이 번호를 막을지 묻는 창이 나와요. 막으면 이 번호의 문자가 더 이상 오지 않아요."),
        Entry(listOf("알림 끄기", "알림 해제", "mute"), "🔕 [알림 끄기]예요. 누르면 이 대화방에 문자가 와도 소리가 나지 않아요."),
        Entry(listOf("고정", "맨 위에 고정", "상단에 고정", "pin", "pin to top"), "📌 [맨 위에 고정]이에요. 누르면 이 대화방이 목록 맨 위에 계속 보여요."),
        Entry(listOf("대화 상대 정보", "상대방 정보", "연락처 보기", "대화방 정보", "view contact", "details"), "👤 [대화 상대 정보]예요. 누르면 이 사람의 전화번호와 주고받은 사진·파일을 볼 수 있어요."),
        Entry(listOf("알림", "notifications"), "🔔 [알림]이에요. 누르면 문자가 올 때 소리·진동·화면 표시를 바꾸는 화면이 나와요."),
        Entry(listOf("채팅 설정", "대화 설정", "chat settings"), "💬 [채팅 설정]이에요. 누르면 문자를 주고받는 방식에 대한 설정 화면이 나와요. 보통은 바꾸지 않아도 돼요."),
        Entry(listOf("더 많은 설정", "추가 설정", "more settings"), "⚙ [더 많은 설정]이에요. 누르면 자주 쓰지 않는 세부 설정이 나와요. 보통은 바꾸지 않아도 돼요."),
        Entry(listOf("메시지 정보", "메시지 앱 정보", "about messages"), "ℹ [메시지 정보]예요. 누르면 앱 버전이 나와요. 보통은 볼 일이 없어요.")
    )

    // 대화방 줄에는 보낸 시간이 있음 — 시간 없는 목록 줄(팝업 메뉴·설정 줄)을 [대화방]으로 설명하던 문제 (대화 97)
    private val TIME = Regex("오전|오후|어제|[0-9]{1,2}:[0-9]{2}|[0-9]{1,2}월 ?[0-9]{1,2}일|[0-9]{4}[.-] ?[0-9]{1,2}|yesterday|\\b(am|pm)\\b")

    /** 메뉴 이름이면 그 설명 (설정 줄은 "알림 켜짐"처럼 요약이 붙어 앞부분 일치, 60자 이하) */
    fun menuName(label: String): String? {
        val lower = label.trim().replace(Regex("\\s+"), " ").lowercase()
        if (lower.isEmpty() || lower.length > 60) return null
        return MENUS.firstOrNull { e -> e.keys.any { lower == it || lower.startsWith("$it ") } }?.message
    }

    /** 목록 줄이 대화방처럼 보이는지 (시간 또는 안 읽은 표시). 글자 내용은 말풍선에 옮기지 않음 */
    fun looksLikeRoom(label: String): Boolean {
        val lower = label.lowercase()
        return TIME.containsMatchIn(lower) || (lower.any { it.isDigit() } && UNREAD_KEYS.any { lower.contains(it) })
    }

    private const val CONTACT_PICK = "👤 [연락처에서 고르기] 버튼이에요. 저장된 이름 목록에서 받는 사람을 고를 수 있어요."
    private const val CONTACT_TAB = "👤 [연락처] 탭이에요. 저장된 사람 목록이 나와요. 이름을 누르면 그 사람에게 문자를 보낼 수 있어요."
    private const val RECIPIENT_BOX = "📝 [받는 사람 칸]이에요. 여기를 누르고 이름이나 전화번호를 적으면 돼요."
    private const val MESSAGE_BOX = "📝 [문자 쓰는 칸]이에요. 여기를 누르면 자판이 나와요. 보낼 말을 적은 뒤 [보내기]를 누르세요."
    private const val ROOM = "💬 [대화방]이에요. 누르면 이 사람과 주고받은 문자를 모두 볼 수 있어요."
    private const val UNREAD_ROOM = "🔴 [안 읽은 문자가 있는 대화방]이에요. 옆의 숫자는 아직 읽지 않은 문자 개수예요. 누르면 읽을 수 있어요."

    private val UNREAD_KEYS = listOf("읽지 않은", "안 읽은", "unread")

    /** 메시지 앱 버튼 설명. 못 알아보면 null → 범용 사전으로 (단, 목록 안은 [inList]로 범용에도 안 넘김) */
    fun match(node: AccessibilityNodeInfo, rect: Rect, deepLabel: String): String? {
        // ⋮ 팝업·설정 화면은 목록 줄이라 대화방 판별보다 먼저. 대화 화면(입력칸 있음)의 말풍선 글자에는 안 씀
        if (!node.isEditable && !hasEditable(node)) menuName(deepLabel)?.let { return it }
        listAncestor(node)?.let { return roomMessage(node, it, rect, deepLabel) }
        // 입력칸은 사용자가 적은 글자(text)가 아니라 안내 글자(hint·설명)로만 판별 (재발 방지 A3)
        if (node.isEditable) {
            val hint = "${node.hintText ?: ""} ${node.contentDescription ?: ""}".lowercase()
            return when {
                listOf("검색", "search").any { hint.contains(it) } -> null  // 범용 [검색창]
                listOf("받는 사람", "수신자", "이름 또는", "번호 입력", "recipient").any { hint.contains(it) } -> RECIPIENT_BOX
                else -> MESSAGE_BOX
            }
        }
        val lower = deepLabel.trim().lowercase()
        if (lower.isEmpty()) return null
        if (listOf("연락처", "contacts").any { lower.startsWith(it) } && lower.length <= 15) {
            // 같은 "연락처"라도 입력칸 있는 작성 화면에서는 고르기 버튼, 목록 화면에서는 아래 탭
            return if (hasEditable(node)) CONTACT_PICK else CONTACT_TAB
        }
        return BUTTONS.firstOrNull { e ->
            lower.length <= e.maxLength && e.keys.any { if (e.exact) lower == it else lower.contains(it) }
        }?.message
    }

    // 대화방 줄은 이름·문자 내용이 섞여 있어 글자 대신 "목록 안의 화면 너비 줄"이라는 모양으로 판별
    private fun roomMessage(node: AccessibilityNodeInfo, list: AccessibilityNodeInfo, rect: Rect, deepLabel: String): String? {
        val listRect = Rect().also { list.getBoundsInScreen(it) }
        // 대화 화면의 말풍선 목록에는 대화방 설명을 붙이지 않음 (입력칸이 있으면 대화/작성 화면)
        if (rect.width() < listRect.width() * 0.8f || hasEditable(node) || !looksLikeRoom(deepLabel)) return null
        val lower = deepLabel.lowercase()
        val unread = lower.any { it.isDigit() } && UNREAD_KEYS.any { lower.contains(it) }
        return if (unread) UNREAD_ROOM else ROOM
    }

    /** 목록(대화방·말풍선) 안의 칸인지 — 이 안의 글자는 개인 내용이라 범용 사전에도 넘기지 않음 */
    fun inList(node: AccessibilityNodeInfo): Boolean = listAncestor(node) != null

    private fun listAncestor(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var current = node.parent
        repeat(3) {
            val parent = current ?: return null
            val name = parent.className?.toString() ?: ""
            if (name.contains("RecyclerView") || name.contains("ListView")) return parent
            current = parent.parent
        }
        return null
    }

    private fun hasEditable(node: AccessibilityNodeInfo): Boolean {
        fun find(n: AccessibilityNodeInfo?, depth: Int): Boolean {
            if (n == null || depth > 30) return false
            if (n.isEditable && n.isVisibleToUser) return true
            return (0 until n.childCount).any { find(n.getChild(it), depth + 1) }
        }
        return find(node.window?.root, 0)
    }
}
