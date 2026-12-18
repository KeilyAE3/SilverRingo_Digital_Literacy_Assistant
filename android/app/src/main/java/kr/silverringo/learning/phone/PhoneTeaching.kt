package kr.silverringo.learning.phone



internal data class TeachingCard(val title: String, val text: String, val image: Screen? = null, val demo: Demo? = null, val detail: Screen? = null)
internal fun teachingCards(lesson: PhoneLesson) = when (lesson) {
    PhoneLesson.SETTINGS -> listOf(
        TeachingCard("소리 조절하기", "옆면의 긴 버튼을 눌러요. 위쪽을 누르면 커지고 아래쪽을 누르면 작아져요."),
        TeachingCard("밝기 조절하기", "화면 오른쪽 위에서 아래로 내려요. 해 모양 막대를 움직여 보세요."),
        TeachingCard("글자 크기 고르기", "설정에서 ‘디스플레이’, ‘글자 크기와 스타일’을 눌러요. 지금 크기가 편하면 그대로 두세요."))
    PhoneLesson.CALLS -> listOf(
        TeachingCard("번호 누르기", "전화 앱에서 ‘키패드’를 누르고 전화번호를 입력해요.", Screen.DIAL, Demo.DIALER),
        TeachingCard("전화 걸기", "번호를 확인하고 초록색 수화기를 눌러요. 실제로 전화가 걸려요.", Screen.CALL),
        TeachingCard("전화 받기", "전화가 오면 누구인지 확인해요. 화면의 받기 표시를 따라 전화를 받아요."))
    PhoneLesson.CONTACTS -> listOf(
        TeachingCard("새 번호 저장하기", "번호를 누른 뒤 왼쪽 위 사람 옆의 +를 누르고 ‘새 연락처 추가’를 골라요.", Screen.ADD, Demo.CONTACT, Screen.NEWPHONE),
        TeachingCard("이름 적기", "‘이름 입력’에 ‘연습 친구’를 쓰고 오른쪽 위 ‘저장’을 눌러요.", Screen.NAME, Demo.WRITE, Screen.SAVE),
        TeachingCard("저장한 번호 찾기", "연락처에서 위쪽 돋보기를 누르고 ‘연습 친구’를 입력해요.", Screen.BOOK, detail = Screen.SAVED))
    PhoneLesson.MESSAGES -> listOf(
        TeachingCard("문자 읽기", "문자 앱에서 보낸 사람의 이름을 누르면 내용을 볼 수 있어요."),
        TeachingCard("문자 보내기", "새 문자를 열고 받는 번호와 내용을 적어요. 보내기를 누르면 실제로 전송돼요."),
        TeachingCard("답장 확인하기", "같은 사람과 나눈 대화를 다시 열어 보세요."))
}
