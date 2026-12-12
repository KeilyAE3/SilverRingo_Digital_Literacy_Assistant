package com.silverlingo.app.chat

/** Local ID/target allow-list; server URLs and labels never authorize navigation. */
object ChatActions {
    private val routes = mapOf(
        "open_kiosk_course" to Triple("learning.kiosk", "learning", "키오스크 배우기 열기"),
        "open_guide_home" to Triple("guides.home", "guide", "생활 가이드 열기")
    ) + com.silverlingo.app.service.SettingsGuide.values().associate {
        "guide_${it.key}" to Triple("settings.${it.key}", it.key, "${it.title} 안내")
    }

    fun destination(action: ChatAction): String? = routes[action.id]?.takeIf {
        action.type == "navigate" && action.target == it.first
    }?.second

    fun allowed(reply: ChatReply): List<ChatAction> = reply.actions
        .filter { destination(it) != null }
        .distinctBy { destination(it) }
        .take(2)
        .map { it.copy(label = routes.getValue(it.id).third) }
}
