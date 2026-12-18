package com.silverlingo.app.chat

/** Local ID/target allow-list; server URLs and labels never authorize navigation. */
object ChatActions {
    private val routes = mapOf(
        "open_screen_help" to Triple("guides.screen", "screenHelp", "다른 앱 화면 설명받기"),
        "open_phone_basics" to Triple("learning.basics", "week1", "스마트폰 기초 실습"),
        "open_camera_course" to Triple("learning.camera", "week2", "카메라 실습"),
        "open_chat_basics" to Triple("learning.chat", "week3", "카카오톡 기초 실습"),
        "open_chat_advanced" to Triple("learning.sharing", "week4", "카카오톡 활용 실습"),
        "open_video_course" to Triple("learning.video", "week5", "유튜브 실습"),
        "open_sign_course" to Triple("learning.icons", "icons", "화면 기호 익히기"),
        "open_sign_quiz" to Triple("learning.quiz", "quick", "화면 기호 퀴즈"),
        "open_kiosk_course" to Triple("learning.kiosk", "learning", "키오스크 배우기 열기"),
        "open_guide_home" to Triple("guides.home", "guide", "생활 가이드 열기")
    ) + com.silverlingo.app.service.SettingsGuide.values().associate {
        "guide_${it.key}" to Triple("settings.${it.key}", it.key, "${it.title} 안내")
    }

    fun destination(action: ChatAction): String? = routes[action.id]?.takeIf {
        action.type == "navigate" && action.target == it.first
    }?.second

    fun forAnswer(question: String, reply: ChatReply): List<ChatAction> {
        val existing = allowed(reply)
        if (existing.isNotEmpty() || Regex("싫|필요 없|말고|하지 마|안 해").containsMatchIn(question)) return existing
        val cues = listOf(
            "open_screen_help" to "버튼|표시|아이콘|화면 설명|무슨 뜻",
            "open_sign_course" to "기호|아이콘",
            "open_sign_quiz" to "문제|퀴즈",
            "open_camera_course" to "사진|카메라|셀카|촬영",
            "open_chat_basics" to "카톡|카카오톡",
            "open_chat_advanced" to "카톡|카카오톡",
            "open_video_course" to "유튜브",
            "open_phone_basics" to "전화|문자|스마트폰",
            "guide_font" to "글씨|글자|폰트", "guide_size" to "아이콘|화면 크기",
            "guide_brightness" to "어두|어둡|눈부|밝기", "guide_timeout" to "꺼져|꺼짐",
            "guide_sound" to "벨소리|전화 소리|무음", "guide_wifi" to "와이파이|무선 인터넷",
            "guide_bluetooth" to "블루투스|무선 이어폰", "open_kiosk_course" to "키오스크|무인 주문",
            "open_guide_home" to "똑닥|병원 접수"
        )
        val id = cues.singleOrNull { (id, pattern) ->
            val label = routes.getValue(id).third.removeSuffix(" 안내").removeSuffix(" 열기")
            Regex(pattern).containsMatchIn(question) && reply.reply.contains(label) &&
                Regex("안내|열기|눌러|도와드|실습|설명받기|익히기|퀴즈").containsMatchIn(reply.reply)
        }?.first ?: return emptyList()
        val route = routes.getValue(id)
        return listOf(ChatAction(id, "navigate", route.first, route.third))
    }

    fun allowed(reply: ChatReply): List<ChatAction> = reply.actions
        .filter { destination(it) != null }
        .distinctBy { destination(it) }
        .take(2)
        .map { it.copy(label = routes.getValue(it.id).third) }
}
