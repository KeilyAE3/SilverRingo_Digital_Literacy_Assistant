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
    if (Regex("영업시간|몇 시|몇시|몇 번|몇번|지금 문|문 연|버스|예약|접수|진료|약국.*열었").containsMatchIn(text)) return null
    if (Regex("병원(?:에|을)? *(?:가고 싶어|가고싶어|가야 해|가려고).*").matches(text)) return null
    Regex("""(?:근처|주변|가까운)? *(약국|화장실|병원|은행|정류장|우체국|주차장)(?:이|가|은|는)? *(?:가까운 데|가까운데|근처에|주변에|이 근처에)? *(?:없어|없나|없나요|있나|있나요|어딨어|어딨지|급한데 *어디 *있어)요?""")
        .matchEntire(text)?.let { return "근처 " + it.groupValues[1] }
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

private val learningWords = Regex("배우|배워|익히|연습|실습|공부|방법|사용법|하는 법|어떻게 쓰")
private val rejectWords = Regex("하지 *마|필요 *없|싫어|말고|안 *할래|하지 *않")
private val videoWant = Regex("""(?:유튜브에서 *)?(.{1,45}?(?:노래|음악|영상|동영상|강의|공연|담그는 거|만드는 거))(?:를|을)? *(?:좀 *)?(?:틀어 *줘|보고 *싶어|듣고 *싶어|보여 *줘|찾아 *줘|듣고 *싶다)요?""")
private val storeWant = Regex("""(?:휴대폰에 *|핸드폰에 *)?([가-힣a-zA-Z0-9 ]{1,25}?)(?:을|를|이|가)? *(?:없는데 *|자꾸 *)?(?:어떻게 *)?(?:깔아|깔고 *싶어|깔아 *줘|설치하고 *싶어|설치해 *줘|업데이트하래|업데이트 *하라고 *나와|업데이트해 *줘|업데이트하고 *싶어)요?""")

private fun naturalSearch(text: String): SearchRequest? {
    if (learningWords.containsMatchIn(text) || rejectWords.containsMatchIn(text)) return null
    videoWant.matchEntire(text)?.let {
        return SearchRequest(SearchTarget.VIDEO, it.groupValues[1].trim())
    }
    storeWant.matchEntire(text)?.let {
        val name = it.groupValues[1].trim().removeSuffix(" 앱")
        if (name in setOf("이거", "뭐", "그거", "어떻게", "앱", "폰", "휴대폰", "핸드폰", "시스템", "기기", "소프트웨어")) return null
        return SearchRequest(SearchTarget.STORE, if (name == "카톡") "카카오톡" else name)
    }
    return null
}

internal fun searchRequest(input: String): SearchRequest? {
    val text = input.trim().trimEnd('!', '.', '?', '。').trim()
    if (rejectWords.containsMatchIn(text)) return null
    if (Regex("영상.*(멈추|정지|다시 보|다시 틀)|광고.*구별|구독하는").containsMatchIn(text)) return null
    naturalSearch(text)?.let { return it }
    val copy = copyVerb.find(text)
    if (copy == null && learningWords.containsMatchIn(text) && !searchVerb.containsMatchIn(text)) return null
    val verb = copy ?: searchVerb.find(text) ?: return placeQuery(text)?.let { SearchRequest(SearchTarget.MAP, it) }
    val phrase = text.take(verb.range.first).trim()
    if (copy != null) return SearchRequest(SearchTarget.COPY, phrase)
    for ((target, prefix) in platforms) {
        val match = prefix.find(phrase) ?: continue
        val query = phrase.drop(match.value.length).trim()
        // A request to locate a control needs the screen guide, not an app search.
        if (target == SearchTarget.STORE &&
            Regex("(설치|업데이트|삭제|열기|구매|구독|검색) *(버튼|아이콘|탭|창)(을|를| 좀)?$").containsMatchIn(query)) return null
        if (query.isNotEmpty()) return SearchRequest(target, query)
    }
    return placeQuery(text)?.let { SearchRequest(SearchTarget.MAP, it) }
}

internal fun contextualSearch(question: String, previous: String?): SearchRequest? {
    searchRequest(question)?.let { return it }
    val short = question.replace(" ", "").trimEnd('?', '.', '!')
    if (previous != null && Regex("병원.*(가고|가야|가려)").containsMatchIn(previous) &&
        short in setOf("찾기", "가까운병원", "위치", "첫번째", "병원찾기", "찾고싶어")) {
        return SearchRequest(SearchTarget.MAP, "근처 병원")
    }
    if (previous != null && Regex("카카오톡|카톡").containsMatchIn(previous) &&
        short in setOf("업데이트", "업데이트하래", "업데이트하라고", "설치", "앱이없어", "없어")) {
        return SearchRequest(SearchTarget.STORE, "카카오톡")
    }
    if (previous == null || !Regex("""(?:거기|그곳|그거|그 근처|거기까지)?\s*(?:위치|길|지도|가는 길|어떻게 가|어디)(?:에서|로|를|가|야|지|요)?\s*(?:좀\s*)?(?:보여줘|알려줘|찾아줘|검색해줘)?[?.!]*""").matches(question)) return null
    if (Regex("접수|예약|전화번호|영업시간").containsMatchIn(previous)) return null
    val name = place.findAll(previous).lastOrNull() ?: return null
    val query = previous.take(name.range.last + 1).substringAfterLast("에서 ").trim()
    if (query.length !in 2..45 || notLocation.containsMatchIn(query)) return null
    return SearchRequest(SearchTarget.MAP, query)
}

// Only offer an editable preview. Model output never supplies a destination or search terms.
internal fun suggestedSearch(question: String, answer: String): SearchRequest? {
    if (Regex("필요 없|하지 마|싫어|말고|방법|사용법").containsMatchIn(question)) return null
    if (Regex("버스|영업시간|접수|예약|전화번호|지금 문|문 연|몇 시|몇시").containsMatchIn(question)) return null
    val match = place.findAll(question).lastOrNull() ?: return null
    if (!Regex("지도|길찾기|위치 검색").containsMatchIn(answer)) return null
    val query = question.take(match.range.last + 1).trim()
    if (query.length !in 2..45 || notLocation.containsMatchIn(query)) return null
    return SearchRequest(SearchTarget.MAP, query)
}
