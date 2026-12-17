package com.silverlingo.app.chat

import java.net.URLEncoder

internal enum class SearchTarget(val title: String, val url: String, val app: String) {
    MAP("지도 검색", "https://www.google.com/maps/search/?api=1&query=", "com.google.android.apps.maps"),
    VIDEO("유튜브 검색", "https://www.youtube.com/results?search_query=", "com.google.android.youtube"),
    STORE("플레이스토어 검색", "https://play.google.com/store/search?c=apps&q=", "com.android.vending"),
    COPY("글자 복사", "", "")
}

internal data class SearchRequest(val target: SearchTarget, val query: String) : java.io.Serializable {
    fun link(): String {
        require(target != SearchTarget.COPY)
        return target.url + URLEncoder.encode(query, "UTF-8").replace("+", "%20")
    }
}

private val platforms = mapOf(
    SearchTarget.MAP to Regex("""^(?:구글\s*)?지도(?:에서|로|에)?\s*"""),
    SearchTarget.VIDEO to Regex("""^(?:유튜브|youtube)(?:에서|로|에)?\s*""", RegexOption.IGNORE_CASE),
    SearchTarget.STORE to Regex("""^(?:구글\s*)?플레이\s*스토어(?:에서|로|에)?\s*""")
)
private val searchVerb = Regex("""\s*(?:검색\s*해|찾아|보여)\s*(?:줘요?|주세요|줄래요?)$""")
private val copyVerb = Regex("""\s*(?:클립보드에\s*)?복사\s*해\s*(?:줘요?|주세요|줄래요?)$""")

internal fun searchRequest(input: String): SearchRequest? {
    val text = input.trim().trimEnd('!', '.', '?', '。').trim()
    val copy = copyVerb.find(text)
    val verb = copy ?: searchVerb.find(text) ?: return null
    val phrase = text.take(verb.range.first).trim()
    if (copy != null) return SearchRequest(SearchTarget.COPY, phrase)
    for ((target, prefix) in platforms) {
        val match = prefix.find(phrase) ?: continue
        val query = phrase.drop(match.value.length).trim()
        if (query.isNotEmpty()) return SearchRequest(target, query)
    }
    return null
}
