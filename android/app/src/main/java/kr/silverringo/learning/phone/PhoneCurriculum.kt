package kr.silverringo.learning.phone

data class PhoneWeek(val number: Int, val title: String, val lessons: List<String>, val ids: List<String>)

val phoneWeeks = listOf("스마트폰 기본 기능 익히기", "카메라 앱 사용법", "카카오톡 기본 사용법",
    "카카오톡 심화", "유튜브").mapIndexed { index,title ->
    val week = index+1
    val lessons = practiceCatalog.filter { it.week==week }
    if(week==1) PhoneWeek(week,title,PhoneLesson.entries.map {it.title},PhoneLesson.entries.map {it.id})
    else PhoneWeek(week,title,lessons.map {it.title},lessons.map {it.id})
}

enum class PhoneLesson(val id: String, val title: String, val concept: String, val task: String, val guides: List<String>) {
    SETTINGS("settings", "밝기·소리·글자 크기", "설정에서 화면 밝기와 소리 크기를 바꿀 수 있어요. 음량 버튼과 설정 화면의 위치부터 배우고 실제 기기에서 연습해요. 글자 크기는 유지해도 됩니다.", "밝기를 70%, 소리 크기를 40%로 맞춰 보세요.", listOf("설정 앱을 열어 주세요.", "화면 밝기를 70%로 맞추고 확인하세요.", "소리 크기를 40%로 맞추고 확인하세요.")),
    CALLS("calls", "전화 걸고 받기", "번호를 입력한 뒤 통화 버튼을 누릅니다. 통화가 끝나면 종료하고, 걸려 온 전화는 받기를 누릅니다.", "연습 번호 ${PRACTICE_DISPLAY}으로 전화를 걸고, 이어서 걸려 오는 전화를 받아 보세요.", listOf("전화 앱을 열어 주세요.", "${PRACTICE_DISPLAY}을 입력하고 전화 걸기를 누르세요.", "통화 종료 버튼을 눌러 주세요.", "걸려 온 전화의 받기 버튼을 눌러 주세요.", "통화 종료 버튼을 눌러 주세요.")),
    CONTACTS("contacts", "연락처 저장하고 찾기", "이름과 전화번호를 연락처에 저장해 두면 이름으로 다시 찾을 수 있어요.", "‘연습 친구’를 ${PRACTICE_DISPLAY}으로 저장한 뒤 이름으로 찾아 열어 보세요.", listOf("아래에서 연락처를 눌러요.", "위쪽에서 사람 옆의 +를 눌러요.", "이름에 연습 친구, 번호에 ${PRACTICE_DISPLAY}을 입력하고 저장하세요.", "검색창에 연습 친구를 입력하세요.", "검색된 연습 친구를 눌러 연락처를 확인하세요.")),
    MESSAGES("messages", "문자 보내고 받기", "받는 사람과 내용을 확인한 뒤 전송합니다. 받은 문자는 대화방을 열어서 읽습니다.", "받은 문자를 읽고, 연습 친구에게 ‘안녕하세요’를 보낸 뒤 답장을 확인하세요.", listOf("문자 앱을 열어 주세요.", "연습 친구의 받은 문자를 열어 읽어 주세요.", "새 문자 쓰기를 눌러 주세요.", "받는 번호 ${PRACTICE_DISPLAY}, 내용 안녕하세요를 입력하고 보내세요.", "도착한 답장 알림을 눌러 내용을 확인하세요.", "답장을 읽은 뒤 읽음 확인을 눌러 주세요."));
    companion object { fun fromId(id: String) = entries.first { it.id == id } }
}
