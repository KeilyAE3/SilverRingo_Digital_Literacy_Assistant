# 최신 기능 통합 검수판 — 1.1.2 / code 4

## 범위와 기준

시작 로컬 main은 d09873f이며 작업 폴더는 깨끗했다. fetch 후 origin/main도 같았다. 학습 origin/jib 8bbeb9a5fe30580ffa336adb024c0504c5c5d2e5와 가이드 origin/Juno 56aa8b73158836f506cb65c42cf76401bd05f7e4를 실제 소스로 비교해 필요한 기능만 선택 반영했다. 원격 브랜치를 통째로 병합하지 않았으며 로컬 main에서 미커밋 변경으로 남겼다. Commit/Push/VM 배포·접속·서비스 재시작은 하지 않았다.

전체 UI 통일·홈 디자인·스마일/마스코트 교체는 다음 작업이다. share_file 원본은 수정하지 않았다. 학습 담당자가 추가한 학습 영역의 디자인·대비 개선만 그대로 포함했다.

## 가져온 기능

| 담당 | 변경 |
|---|---|
| jib 스마트폰 교육 | 교육 허브와 6주차 목록. 실제 구현은 1주차 설정/전화/연락처/문자 4개이며 2~6주차 실습은 준비 중. 교육 → 따라 연습 → 최종 실습 구분, TTS, 가상 실습과 지원 기기 앱 연결, 결과 근거와 진도 저장 |
| jib 키오스크 | 코스 버전 4의 5레벨. 매장/포장 → 메뉴 → 옵션/담기 → 결제/포인트/영수증 → 혼자 주문. 새 이미지·자산·엔진·콘텐츠·브라우저 흐름 포함. 실제 주문/결제는 하지 않음 |
| jib 가독성 | LearningTheme로 부모의 검정 텍스트 상속을 끊고 남색 버튼에 흰 글씨 표시. 학습 화면에만 적용 |
| Juno v3.0.8 | 홈의 후기·예약 카드가 검색 단계를 가로채지 않도록 검색창이 있으면 1·2단계를 먼저 안내. 후기 타이머 초기화. 기존 인증/PASS 차단·스크롤 추적·접근성·오버레이 보존 |

실제 기기 설정 연습은 미디어 음량 올림/내림과 글자 크기 선택 확인을 사용한다. 밝기 교육은 남아 있지만 실제 밝기 변경은 필수 판정이 아니다. 외부 전화/문자/연락처 앱 실습은 사용자 조작/확인을 요구하며 자동 통화·문자 전송으로 처리하지 않는다. 테스트에서는 실제 발신/전송을 하지 않았다.

## 통합 시 추가로 맞춘 부분

기존 LearningEntry(onExit,onResult)는 유지하고 initialTopic 선택값만 추가했다. 홈에서는 새 허브를, 채팅의 키오스크 바로가기에서는 키오스크 목록을 직접 연다. 채팅에서 들어간 학습을 나가면 기존 대화로 복귀한다. MainActivity의 챗봇·가이드 연결과 SaveableStateHolder는 보존했다.

새 키오스크 진도는 sr_learning의 kiosk4_done_N/kiosk4_last_result_N, 웹은 silver-ringo-kiosk-course4에 저장한다. 이전 done_N/last_result_N과 silver-ringo-c-v3는 삭제하거나 새 코스로 자동 이관하지 않는다. 기존 코스와 새 단계의 의미가 다르기 때문이다. 스마트폰은 smartphone.week1.<lessonId>.done/.result를 사용해 키오스크와 분리한다.

네이티브 완료 판정은 실행 레벨·학습/시험 모드뿐 아니라 topicId=kiosk, courseVersion=4, 1~5 레벨을 확인해 다른 코스나 옛 결과로 새 진도가 열리지 않도록 했다. 스마트폰 최종 결과는 topicId=smartphone, courseVersion=3, lessonId와 completionEvidence로 구분한다. 따라 연습만으로는 완료가 저장되지 않음을 검사했다.

학습 브랜치가 사용한 JVM 렌더링용 새 라이브러리는 추가하지 않았다. 기존 Android 기기 테스트 도구로 실제 버튼 픽셀 대비 검사를 옮겼다. JDK/Kotlin/Compose/Gradle/SDK와 기존 의존성을 유지했다. 앱 버전만 1.1.2/code 4로 올렸다.

## 로컬 챗봇 자료와 운영 서버 차이

키오스크 결제가 기존 5단계에서 새 4단계로 옮겨졌으므로 로컬 learning_courses.json을 실제 콘텐츠·가이드 9개와 5레벨에 맞췄다. app_info.json에는 새 학습 허브와 스마트폰 구현/준비 상태를 설명했다. KnowledgeStore 검증과 관련 출처 테스트도 맞췄다. 새 스마트폰 전용 챗봇 액션은 임의로 추가하지 않았다.

**DHub 서버는 여전히 앞선 배포의 6레벨 지식이다.** 이 APK는 기존 DHub HTTPS로 접속하므로 실제 챗봇의 학습 단계 설명은 아직 예전 기준일 수 있다. 이번 작업에서는 Gemini 실호출·VM 변경을 하지 않았다.

별도 서버 반영 시 함께 적용할 파일은 다음 3개다.

- SilverRingo_Chat-bot/knowledge/learning_courses.json
- SilverRingo_Chat-bot/knowledge/app_info.json
- SilverRingo_Chat-bot/src/silver_ringo_d/knowledge_store.py

로더와 JSON은 함께 검증·배포해야 한다. VM 기존 파일 백업과 차이 비교를 먼저 하고 api.py의 요청 제한, 비공개 환경, systemd를 보존한다. 반영은 별도 승인 작업이다. Android 기능은 로컬 자산·Compose로 동작하므로 이 서버 자료 갱신 없이도 새 학습 자체는 사용할 수 있다.

## 주요 파일

| 위치 | 반영 |
|---|---|
| android/.../learning/LearningHub.kt, LearningEntry.kt, LearningTheme.kt | 허브·키오스크 목록·학습 영역 테마, 채팅 직접 진입 보완 |
| android/.../learning/phone/*.kt | 스마트폰 1주차 교육·실습·판정·결과 |
| android/.../MainActivity.kt | 채팅 바로가기 직접 진입, 기존 콜백과 복귀 유지 |
| android/.../service/SilverAccessibilityService.kt | Juno 최신 서비스와 동일한 소스 |
| silver-ringo-c/web 및 assets/lotte | 최신 5레벨 엔진·데이터·화면·이미지 10개와 출처 |
| LearningResult.kt 및 테스트 | 새 코스 결과 승인 범위 |
| SmartphoneLearningTest, LearningContrastTest, 기존 통합/채팅 테스트 | 스마트폰 최종 완료·진도 분리·색상·WebView·화면 왕복 |
| silver-ringo-c/tests, Tester/tests | 최신 코스 18개 검사, 기존 저장/종료/작은 화면 검사 보완, RAG 일치 검사 |
| .gitignore | Kotlin 빌드 캐시 제외 |

기존 HomeScreen·챗봇 화면/HTTP·DHub URL·Manifest·권한·요청 제한 코드는 변경하지 않았다. ChatNavigationTest에서는 테스트 서버 정상 종료 예외가 다른 검사 실패를 가리지 않도록 처리했다. 처음 기기 없음/테스트 서버 종료 예외로 검사 실패 후 해당 환경·fixture를 정리하고 전체를 다시 통과했다.

## 검증

- Android Debug 빌드·서명 성공. APK 안의 코스 버전 4, 5레벨과 이미지 10개 확인.
- Kotlin 21/21 통과: 기존 HTTP/액션·결과 판정 + 스마트폰 엔진 8개·완료 근거 4개.
- API37 에뮬레이터 9/9 통과: 기존 6개 + 스마트폰 실습/미래 주차 2개 + 실제 흰 글씨 렌더링 1개. WebView 완료·진도 복원과 채팅→키오스크/가이드→채팅 복귀도 유지.
- JS 엔진 18/18 통과. Chrome 420px/1440px 전 5레벨, 이미지 로딩·혼자 학습 강조 없음·브리지 결과, 320px/큰 글자, 종료 브리지·진도 복원/이전 키 보존·저장 불가 연습도 통과.
- Team Sync workflow 21/21 통과. local 37개 중 35개 통과, 기존 의도적 실패 예제 2개만 남음. 기존 검사를 비활성화하지 않았다.
- lint 오류 0, 기존 경고 51. 로그는 .local/features-v3-final-android.log, features-v3-browser.log, features-v3-local.log, features-v3-workflow.log.

APK: C:\study\swproj\SilverRingo_Digital_Literacy_Assistant\.local\artifacts\SilverRingo-1.1.2-features-debug.apk

SHA256: DDC01F44884BDA24D96D6737AF16A9B0F0EBF56CCF0EE5799C3864DFEC7C6C4F

## 남은 실기기 검수

똑닥의 실제 화면/PASS·접근성/오버레이·TTS, 실제 음량 버튼·설정 복귀·전화/문자/연락처 앱 연결은 실기기로 추가 확인해야 한다. 이번에는 가상 실습과 앱 내부 화면 왕복만 검사했고 실제 발신·문자 전송·병원 접수는 하지 않았다. 전체 디자인과 마스코트 교체, DHub 학습 지식 배포는 다음 단계다.
