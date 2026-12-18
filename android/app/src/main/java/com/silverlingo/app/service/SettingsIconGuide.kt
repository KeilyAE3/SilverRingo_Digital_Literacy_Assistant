package com.silverlingo.app.service

/**
 * 기본 앱 전용 해석 (2층) — APP-05 설정 (삼성 갤럭시 One UI)
 * 명세 범위만: 메인(검색·하위 메뉴), 연결, 소리 및 진동, 디스플레이, 일반(키보드·날짜 및 시간)
 * 설정 메뉴는 "제목 + 작은 요약 글자"로 되어 있어, 요약 속 단어("Wi-Fi · 블루투스")에 잡히지 않도록
 * 메뉴 글자가 그 이름으로 **시작할 때만** 맞춘다 (재발 방지 A2·A10)
 */
object SettingsIconGuide {

    val PACKAGES = setOf("com.android.settings")

    private class Entry(
        val keys: List<String>,
        val message: String,
        val exact: Boolean = false,          // 메뉴 이름이 키와 똑같을 때만 ("진동 세기"와 "진동" 구분)
        val exclude: List<String> = emptyList()
    )

    private val ENTRIES = listOf(
        // 메인 화면
        Entry(listOf("검색", "search"), "🔍 [설정 검색]이에요. \"글자 크기\"처럼 바꾸고 싶은 것을 적으면 그 메뉴로 바로 가요."),
        Entry(listOf("연결", "connections"), "📶 [연결]이에요. 와이파이·블루투스·모바일 데이터·비행기 탑승 모드를 켜고 끄는 곳이에요.",
            exclude = listOf("연결된 기기", "연결 공유", "connected devices")),
        Entry(listOf("소리 및 진동", "sounds and vibration"), "🔔 [소리 및 진동]이에요. 벨소리 크기를 키우거나, 진동·무음으로 바꾸는 곳이에요."),
        Entry(listOf("디스플레이", "display"), "☀ [디스플레이]예요. 화면 밝기와 글자 크기를 바꾸는 곳이에요."),
        Entry(listOf("일반", "general management"), "⌨ [일반]이에요. 키보드(글자 입력 방식)와 날짜·시간을 바꾸는 곳이에요."),
        // 연결
        Entry(listOf("wi-fi", "wifi", "와이파이"), "📶 [와이파이]예요. 집이나 가게의 무선 인터넷에 연결해요. 와이파이로 쓰면 데이터 요금이 거의 안 나가요."),
        Entry(listOf("블루투스", "bluetooth"), "🎧 [블루투스]예요. 무선 이어폰이나 스피커를 휴대폰과 연결할 때 켜요."),
        Entry(listOf("비행기 탑승 모드", "비행기 모드", "airplane mode", "flight mode"), "✈ [비행기 탑승 모드]예요. 켜면 전화·문자·인터넷이 모두 끊겨요. 전화가 안 되면 이게 켜져 있는지 보세요."),
        Entry(listOf("데이터 사용", "모바일 데이터", "mobile data", "data usage"), "📱 [모바일 데이터]예요. 와이파이가 없는 밖에서 인터넷을 쓰게 해 줘요. 끄면 밖에서 인터넷이 안 돼요."),
        // 소리 및 진동
        Entry(listOf("소리", "진동", "무음", "sound", "vibrate", "mute"), "🔔 [소리 모드]예요. 소리는 벨이 울리고, 진동은 떨리기만 하고, 무음은 아무 알림도 없어요.", exact = true),
        Entry(listOf("음량", "volume"), "🔊 [음량]이에요. 벨소리·미디어(영상·음악)·알림 소리 크기를 따로따로 조절해요."),
        // 디스플레이
        Entry(listOf("밝기", "brightness"), "☀ [밝기]예요. 화면이 어두우면 막대를 오른쪽으로 밀어 밝게 해요."),
        Entry(listOf("글자 크기", "font size"), "🔠 [글자 크기와 스타일]이에요. 누르고 막대를 오른쪽으로 밀면 휴대폰 글씨가 전부 커져요."),
        // 글자 크기와 스타일 안쪽: 글꼴은 "크기"가 아니라 "모양"이라 따로 설명 (대화 80)
        Entry(listOf("글꼴", "font style"), "🅰 [글꼴]이에요. 글씨 모양(서체)을 바꾸는 곳이에요. 글씨 크기는 그대로예요."),
        Entry(listOf("글자 굵게", "굵은 글꼴", "bold font"), "𝐁 [글자 굵게]예요. 켜면 휴대폰 글씨가 두꺼워져서 더 잘 보여요."),
        // 일반
        Entry(listOf("키보드", "삼성 키보드", "keyboard"), "⌨ [키보드]예요. 천지인·쿼티처럼 글자를 입력하는 방식을 바꾸는 곳이에요."),
        Entry(listOf("날짜 및 시간", "날짜와 시간", "date and time"), "🕒 [날짜 및 시간]이에요. 시계가 틀리면 여기서 맞춰요. 보통 \"자동\"을 켜 두면 돼요.")
    )

    // 조절 막대(밝기·음량)는 "누르는" 버튼이 아니라 "미는" 막대라 따로 설명
    private val SLIDERS = listOf(
        // 글자 크기 화면의 미리보기 문장 속 "알림" 같은 단어보다 먼저 맞도록 맨 앞
        "글자 크기" to "글자", "font size" to "글자",
        "벨소리" to "벨소리", "ringtone" to "벨소리",
        "미디어" to "미디어(영상·음악)", "media" to "미디어(영상·음악)",
        "알림" to "알림", "notification" to "알림",
        "시스템" to "시스템", "system" to "시스템",
        "밝기" to "밝기", "brightness" to "밝기"
    )

    fun match(label: String): String? {
        val lower = label.trim().lowercase()
        return ENTRIES.firstOrNull { e ->
            e.keys.any { key -> if (e.exact) lower == key else lower.startsWith(key) } &&
                e.exclude.none { lower.startsWith(it) }
        }?.message
    }

    fun sliderMessage(label: String): String {
        val lower = label.lowercase()
        val name = SLIDERS.firstOrNull { lower.contains(it.first) }?.second
        val what = if (name != null) "[$name] 크기를 조절하는 막대" else "[조절 막대]"
        return "━●━ ${what}예요. 동그라미를 누른 채 오른쪽으로 밀면 커지고, 왼쪽으로 밀면 작아져요."
    }
}
