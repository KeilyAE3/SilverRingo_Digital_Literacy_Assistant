# 실버링고 C파트 · 배움터 A와 기호 퀴즈

## 1.1.7과의 통합

- eedd8d8의 홈, 공용 메뉴와 화면 모드, 하단 탭을 유지한다. 배움터에서 최근 미완료 수업을 먼저 안내하며, 최근 수업을 끝냈으면 첫 미완료 주차로 이동한다. 개별 실습에는 별도의 학습 테마를 적용한다.
- 자동 적용 도구는 실제 team/main에서 임시 Git 인덱스를 만들고 세 방향 병합한다. 이후 main이 바뀌면 변경점이 겹치지 않아도 실제 브랜치에서 다시 빌드한다.

- 기준: team/main eedd8d8의 android/ 패치를 7ee444a에 복원했다. 저장소 전체 복제본이 아니므로 배포 시 실제 team/main에 C파트 변경분만 적용한다. 이전 team/jib(8bbeb9a)의 전체 이력은 병합하지 않는다.
- LearningEntry의 bottomBar 매개변수를 유지한다. MainActivity에서 전달한 배우기·홈·가이드 탭은 배움터 첫 화면에서만 표시한다. 주차, 수업, 기호 퀴즈, 키오스크는 각 화면의 이동 방식을 따른다. 채팅에서 키오스크로 바로 들어가는 initialTopic 경로도 유지한다.
- 기존 공용 테스트 IntegratedAppTest는 홈의 실제 문구와 일치시키고, 작은 화면에서도 키오스크까지 스크롤한다. UiDesignTest는 분리된 주차·제목 텍스트를 찾는다. SmartphoneLearningTest는 하단 탭 이동과 새 2주차 카메라 수업을 확인한다. 공용 운영 코드와 새 홈 그림, 팀 버전·권한·Gradle 설정은 수정하지 않는다.

## 기기에서 확인

- 팀 앱에서 학습 화면으로 들어간다. 진입점은 LearningEntry이며 Android 앱 ID와 버전은 바꾸지 않았다.
- 배우기 → 화면 기호 익히기. 기호 세 개씩 보기 → 배운 기호로 퀴즈 풀기, 또는 퀴즈 시작하기. 배움터 아래에서도 바로 퀴즈를 시작한다.
- 한 판 6문제. 섞어 풀 때는 기호→뜻, 뜻→기호, 상황→기호 각 2문제다. 보기 3개 중 하나를 누른다. 한 번에 맞히면 별, 오답 후 정답은 진행만 인정한다. 정답 뒤에는 직접 다음으로 넘긴다. 시간제한은 없다.
- 틀린 뒤 맞힌 기호는 판을 끝내면 복습 목록에 저장된다. 다시 한 번에 맞힌 뒤 판을 마치면 목록에서 빠진다. 복습 문제 수는 남은 기호 수만큼이다. 판 도중 퀴즈 목록으로 나가면 그 판의 점수와 오답은 반영하지 않는다.
- 스마트폰 교육: 전체 23개, 1~5주 구성 유지. 1주차는 설명 쪽 또는 실습 선택 화면, 2~5주차는 단계부터 이어 간다. 실제 연락처·문자 입력 내용이나 외부 앱 실행 상태는 이어하기용으로 디스크에 저장하지 않는다. 마지막 수업을 처음부터 보려면 이전으로 돌아가거나 완료 화면에서 다시 배우기를 누른다.

## 코드 범위

- android/app/src/main/java/kr/silverringo/learning/ 하위. LearningHub.kt는 기존 LearningEntry 진입점·결과 전달을 유지한다. LearningUi.kt는 공통 버튼, 카드, 진행 표시, 안내를 담당한다. 그림 리소스는 res/drawable-nodpi/learn_*다.
- IconCourse.kt의 signs 목록에 이름·모양·짧은 설명·상황·Material 아이콘을 정의한다. SignRound.kt는 출제·채점 규칙이다. 그룹 크기는 3이다. 기존 순서가 저장 키이므로 새 기호는 끝에 세 개씩 추가하고, 재정렬 시 저장 정보와 테스트도 변경한다.
- sr_learning에 기존 commonSigns.v1.그룹번호.done 유지. signs.best.mixed, signs.best.그룹번호, signs.review, recent.week, recent.lesson, 수업별 .resume 추가. 퀴즈 결과는 스마트폰 수업 완료 수에 합산하지 않는다.
- phone/PhoneCourseScreen.kt, PhonePracticeScreen.kt, PracticeCourse.kt, LessonExample.kt에서 안내, 이어하기, 실제 녹화 기반 강조 위치와 성공 피드백을 바꿨다. 사진과 움직임은 기존 자료를 사용한다.
- 팀 기준 eedd8d8의 Android 코드 대비 A·B·D 운영 코드, 공통 테마, 키오스크, 권한, 서버 설정은 변경하지 않았다. 공용 테스트 경로의 UiDesignTest와 LearningContrastTest는 주차 제목과 대비 기준을, SmartphoneLearningTest는 이동과 대기 처리를 수정했다. 기호·5주 과정의 단위 테스트와 화면 테스트를 추가했다.
- 새 진도 키는 휴대폰 안에서만 관리한다. 원본 녹화 파일이나 개인 전화번호를 추가하지 않았다. 가상 실습 번호와 실제 앱 전환 방식은 [실습 자료](LESSON_MEDIA.md), 기호 추가 절차는 [기호 퀴즈](ICON_PRACTICE_HANDOVER.md), 5주 과정은 [수업 목록](SMARTPHONE_FIVE_WEEKS.md)을 참고한다.

## 빌드

Android Studio에서 android 폴더를 연다. JDK 17과 Android SDK 35 기준. Windows에서 android 폴더로 이동한 뒤 다음 명령을 실행한다.

~~~powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest
~~~

## 검증 범위

- Android 1.1.7 (9), JDK 17 / SDK 35에서 앱·계측 테스트 APK 빌드 및 단위 테스트 49개 통과. Android 이외의 프로젝트 파일은 이전 기준본을 사용했다. 제공된 main 비교 로그에서 키오스크 웹 소스의 변경은 없었다.
- 별도 로컬 Robolectric API 35: 기호 학습·오답 복습, 2~5주 19개 수업 전체 경로, 장면 재생 및 키패드, 1주차 설정 실습, 카메라 수업, 하단 탭 노출과 홈 복귀를 확인했다.
- 가상 환경에서는 기본 화면 캡처가 시간 초과되어 같은 제목 영역을 Canvas로 렌더링해 색 기준을 확인했다. 가이드의 AndroidKeyStore가 지원되지 않아 가이드를 제외한 배움터 뒤로 가기만 추가로 검증했다. 실기기에서는 원래의 가이드 통합 테스트 및 화면 캡처, 실제 카메라·음성·진동과 WebView를 확인해야 한다.
