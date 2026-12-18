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

private val nearby = Regex("""(?:근처|가까운|이 근방|주변|이 동네|가까이|근방)""")
private val place = Regex("""(?:약국|병원|의원|보건소|마트|시장|은행|우체국|정류장|터미널|화장실|편의점|카페|식당|맛집|주차장|주유소|공원|공항|[가-힣]+역|주민센터|복지관|경로당)""")
private val locationEnd = Regex("""\s*(?:어디(?:에)?\s*(?:있(?:는지|어|어요|나|나요|을까|니|지)|야|예요|인가요|쯤)?|위치|가는\s*길|가는\s*법|길\s*안내|길\s*좀|어떻게\s*가(?:요|지|니)?|가고\s*싶(?:어|어요)|가려면)\s*(?:좀\s*)?(?:알려|찾아|보여|검색해|안내해)?\s*(?:줘요?|주세요|줄래요?)?$""")
private val notLocation = Regex("""(?:설정|버튼|아이콘|앱|사진|비밀번호|연락처|전화번호|키오스크|글자|메뉴|파일|기능|리모컨|블루투스|와이파이|휴대폰|스마트폰|핸드폰)""")

internal fun placeQuery(input: String): String? {
    val text = input.trim().trimEnd('?', '!', '.', '。').trim()
        .replace(Regex("""^(?:저기요?|저기|그럼|혹시|여기|이 근처에서|나 지금)\s+"""), "")
    if (notLocation.containsMatchIn(text) || text.contains("지 말") || text.contains("말고")) return null
    val location = locationEnd.find(text)
    val raw = text.take(location?.range?.first ?: text.length)
        .replace(searchVerb, "").replace(Regex("""\s*(?:좀|있나|있나요|있어|있어요|알려줘|알려 주세요)$"""), "")
        .trim().replace(Regex("""(?:으로|까지|은|는|을|를|이|가|에)$"""), "").trim()
    if (raw.length !in 2..65 || raw in listOf("어디", "그거", "근처", "거기", "여기", "어떻게")) return null
    val known = place.containsMatchIn(raw)
    if (location != null && (known || text.contains("길") || text.contains("위치") || text.contains("어디있는지"))) return raw
    if (known && (nearby.containsMatchIn(raw) || searchVerb.containsMatchIn(text)) &&
        !Regex("""접수|예약|영업시간|번호|진료|결제|시간표|예매|계좌|이체|취소|배우|문자""").containsMatchIn(text)) return raw
    return null
}

internal fun searchRequest(input: String): SearchRequest? {
    val text = input.trim().trimEnd('!', '.', '?', '。').trim()
    val copy = copyVerb.find(text)
    val verb = copy ?: searchVerb.find(text) ?: return placeQuery(text)?.let { SearchRequest(SearchTarget.MAP, it) }
    val phrase = text.take(verb.range.first).trim()
    if (copy != null) return SearchRequest(SearchTarget.COPY, phrase)
    for ((target, prefix) in platforms) {
        val match = prefix.find(phrase) ?: continue
        val query = phrase.drop(match.value.length).trim()
        if (query.isNotEmpty()) return SearchRequest(target, query)
    }
    return placeQuery(text)?.let { SearchRequest(SearchTarget.MAP, it) }
}

internal fun contextualSearch(question: String, previous: String?): SearchRequest? {
    searchRequest(question)?.let { return it }
    if (previous == null || !Regex("""(?:거기|그곳|그거|그 근처|거기까지)?\s*(?:위치|길|지도|가는 길|어떻게 가|어디)(?:에서|로|를|가|야|지|요)?\s*(?:좀\s*)?(?:보여줘|알려줘|찾아줘|검색해줘)?[?.!]*""").matches(question)) return null
    val name = place.findAll(previous).lastOrNull() ?: return null
    val query = previous.take(name.range.last + 1).substringAfterLast("에서 ").trim()
    if (query.length !in 2..45 || notLocation.containsMatchIn(query)) return null
    return SearchRequest(SearchTarget.MAP, query)
}

// Only offer an editable preview. Model output never supplies a destination or search terms.
internal fun suggestedSearch(question: String, answer: String): SearchRequest? {
    if (Regex("필요 없|하지 마|싫어|말고|방법|사용법").containsMatchIn(question)) return null
    val match = place.findAll(question).lastOrNull() ?: return null
    if (!Regex("지도|길찾기|위치 검색").containsMatchIn(answer)) return null
    val query = question.take(match.range.last + 1).trim()
    if (query.length !in 2..45 || notLocation.containsMatchIn(query)) return null
    return SearchRequest(SearchTarget.MAP, query)
}
