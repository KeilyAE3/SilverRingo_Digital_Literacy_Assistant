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

    // Local refinements only. A server-supplied lesson ID is never executed.
    private val weeks = kr.silverringo.learning.phone.phoneWeeks
    private val lessonRoutes = weeks.flatMap { week ->
        week.ids.mapIndexed { index, id ->
            val key = "week" + week.number + ":" + id
            key to ("수업 · " + week.lessons[index])
        }
    }.toMap() + mapOf("ddocdoc" to "똑닥 접수 안내", "payment" to "키오스크 결제 연습")

    fun destination(action: ChatAction): String? = routes[action.id]?.takeIf {
        action.type == "navigate" && action.target == it.first
    }?.second

    fun refinedDestination(action: ChatAction): String? =
        if (action.type == "local" && action.target in lessonRoutes && action.id == "local:" + action.target)
            action.target else destination(action)

    private fun refine(action: ChatAction, question: String, answer: String): ChatAction {
        val route = destination(action) ?: return action
        val week = weeks.firstOrNull { route == "week" + it.number }
        val q = question.replace(" ", "")
        val key = when {
            week != null -> {
                val named = week.lessons.indices.singleOrNull { answer.contains(week.lessons[it]) }
                val id = lessonFromQuestion(week.number, q) ?: named?.let { week.ids[it] } ?: return action
                route + ":" + id
            }
            route == "guide" && (Regex("똑닥|똑딱|접수").containsMatchIn(q) || ("똑닥" in answer && "접수" in answer && "가이드" !in q)) -> "ddocdoc"
            route == "learning" && Regex("결제|카드|영수증").containsMatchIn(q) -> "payment"
            else -> return action
        }
        return ChatAction("local:" + key, "local", key, lessonRoutes[key] ?: return action)
    }

    private fun lessonFromQuestion(week: Int, q: String): String? = when (week) {
        1 -> when {
            "연락처" in q || "번호저장" in q -> "contacts"
            "문자" in q -> "messages"
            "전화" in q || "통화" in q -> "calls"
            Regex("설정|밝기|소리|글자").containsMatchIn(q) -> "settings"
            else -> null
        }
        2 -> when {
            Regex("셀카|내얼굴|내모습").containsMatchIn(q) -> "selfie"
            Regex("동영상|영상촬영").containsMatchIn(q) -> "movie"
            Regex("찍은사진|다시보|사진확인").containsMatchIn(q) -> "review"
            Regex("사진.*(찍|촬영)").containsMatchIn(q) -> "photo"
            else -> null
        }
        3 -> when {
            "이모티콘" in q -> "smile"
            Regex("단체|단톡").containsMatchIn(q) -> "group"
            Regex("친구.*(추가|넣|등록)").containsMatchIn(q) -> "friend"
            Regex("안부|메시지|메세지").containsMatchIn(q) -> "hello"
            Regex("채팅방|대화방").containsMatchIn(q) -> "read"
            else -> null
        }
        4 -> when {
            "차단" in q -> "block"
            "초대" in q -> "invite_group"
            "프로필" in q || "프사" in q -> "profile"
            "파일" in q -> "file"
            "사진" in q -> "share_photo"
            else -> null
        }
        5 -> when {
            "출처" in q -> "source"
            "광고" in q -> "ad"
            Regex("좋아요|구독").containsMatchIn(q) -> "subscribe"
            Regex("멈|정지|재생").containsMatchIn(q) -> "play"
            "검색" in q || "찾" in q -> "search"
            else -> null
        }
        else -> null
    }

    fun suppress(question: String, answer: String): Boolean {
        val q = question.replace(" ", "")
        return answer.trimEnd().endsWith("?") || answer.trimEnd().endsWith("？") ||
            Regex("필요없|하지마|안할래|원하지않|그만할|싫어").containsMatchIn(q) ||
            Regex("지원하지 않|지원 여부를 알 수 없|개인정보는 보내지").containsMatchIn(answer)
    }

    fun forAnswer(question: String, reply: ChatReply): List<ChatAction> {
        if (suppress(question, reply.reply)) return emptyList()
        val q = question.replace(" ", "")
        val practice = Regex("배우|연습|익히|공부|실습").containsMatchIn(q)
        if (!practice && Regex("보내줘|걸어줘|틀어줘|찍어줘|예약해줘|방금찍은사진어디|주문취소|사진.{0,6}보내고싶어").containsMatchIn(q)) return emptyList()
        return candidates(question, reply).filterNot {
            when (it.id) {
                "guide_sound" -> Regex("통화중|상대방?목소리|영상소리|유튜브소리").containsMatchIn(q)
                "guide_timeout" -> "전원" in q || "재부팅" in q
                "open_screen_help" -> Regex("구독|결제|돈나가|지워줘").containsMatchIn(q) ||
                    (Regex("설치|업데이트").containsMatchIn(q) &&
                        (!Regex("뜻|의미|뭐|무엇|뭔|설명|짚어|어떤버튼").containsMatchIn(q) ||
                            Regex("(설치|업데이트)(를)?(해|하|좀|방법|어떻게)|어떻게(설치|업데이트)|어디|뭐(를)?눌").containsMatchIn(q)))
                else -> false
            }
        }.map { refine(it, question, reply.reply) }
    }

    private fun candidates(question: String, reply: ChatReply): List<ChatAction> {
        val existing = allowed(reply)
        if (reply.actions.isNotEmpty() && existing.isEmpty()) return emptyList()
        if (existing.isNotEmpty() || Regex("싫|필요 없|말고|하지 마|안 해").containsMatchIn(question)) return existing
        val cues = listOf(
            "open_screen_help" to "화면.*(짚어|하나씩)|버튼.*하나씩",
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
                Regex("눌러|선택해|열어 보|버튼으로").containsMatchIn(reply.reply)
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
