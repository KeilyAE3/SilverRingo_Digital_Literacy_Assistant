package com.silverlingo.app.chat

// null body means dial. An empty body opens an editable SMS draft.
internal data class ContactRequest(val name: String, val body: String?) : java.io.Serializable

private val callEnding = Regex("""(?:전화|통화)\s*(?:를\s*)?(?:좀\s*)?(?:걸어|해|연결해|부탁해|하고\s*싶어(?:요)?|걸고\s*싶어(?:요)?|연결|걸어봐)\s*(?:줘|주세요|줄래|줄래요|줘요)?$""")
private val smsEnding = Regex("""(?:문자(?:\s*메시지)?|메시지|메세지|SMS)\s*(?:를\s*)?(?:보내|해|전송해|작성해|써)\s*(?:줘|주세요|줄래|줄래요|줘요)?$""", RegexOption.IGNORE_CASE)
private val recipient = Regex("""^(.+?)\s*(?:한테|에게|께)\s*(.*)$""", RegexOption.DOT_MATCHES_ALL)
private val quotes = charArrayOf('"', '“', '”', '‘', '’', '\'')

internal fun contactRequest(input: String): ContactRequest? {
    val text = input.trim().trimEnd('?', '!', '.', '。').trim()
    if (Regex("하지 *마|말고|필요 *없|안 *할래").containsMatchIn(text)) return null
    val natural = Regex("""^(.+?)(?:한테|에게|께|랑|하고|와|과)\s*(?:좀\s*)?(?:전화|통화|연락)(?:를)?\s*(?:좀\s*)?(?:하고\s*싶어(?:요)?|하려고|해야겠어|걸어\s*봐|해\s*봐|해\s*줘|해\s*주세요|걸어\s*줘|연결해\s*줘)$""")
    natural.matchEntire(text)?.let { return ContactRequest(it.groupValues[1].trim(), null) }
    val sms = smsEnding.find(text)
    val call = callEnding.find(text)
    val end = sms ?: call
    if (end == null) {
        // Also accept “엄마한테 문자 보내줘 오늘 늦어요”.
        val parts = recipient.matchEntire(text)?.groupValues ?: return null
        val prefix = Regex("""^문자\s*보내\s*(?:줘요|줘|주세요)[\s:,.]+(.+)""").matchEntire(parts[2])
            ?: return null
        return ContactRequest(parts[1].trim(), prefix.groupValues[1].trim().trim(*quotes))
    }
    val before = text.take(end.range.first).trim()
    val parts = recipient.matchEntire(before)?.groupValues
    val name = (parts?.get(1) ?: before).trim().removeSuffix(" 좀").trim()
    if (call != null) return ContactRequest(name, null)
    val body = parts?.get(2).orEmpty().trim()
        .replace(Regex("""(?:라는 내용으로|이라고|라고|(?<=다)고)$"""), "").trim().trim(*quotes)
    return ContactRequest(name, body)
}
