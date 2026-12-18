# Silver Ringo 1.1.2 디자인 통일

2026-11-01. 1단계 기능 통합 뒤의 로컬 UI 작업이다. 버전 1.1.2 / code 4, 기존 저장 형식과 화면 이동을 유지한다. Commit·Push·병합·서버 배포는 하지 않는다.

## 디자인 기준과 실제 변경

최신 학습 담당자의 LearningTheme를 기준으로 흰 카드·밝은 배경·남색 글자와 버튼을 다른 화면에 적용했다. `C:\study\swproj\share_file\image2.png`는 키오스크 옆 흰 학습 카드와 테두리 버튼을 확인한 참고 자료다. `image.png`는 기존 남색·노랑·하늘색 정체성만 참고했으며 과거 기능은 추가하지 않았다.

정식 마스코트는 `C:\study\swproj\share_file\silver_ringo.png`의 안경·모자·별 지팡이를 든 파란 새다. 원본을 수정하거나 재생성하지 않고 Android drawable-nodpi와 웹 assets에 그대로 복사했다. 세 파일의 SHA256은 모두 `85CFEA4B0935FA060E35E66AEA28452773C819EB3C4452BBE2DB306FECCE8EC5`다.

| 화면 | 기존 문제와 변경 |
|---|---|
| 홈 | 임시 노란 스마일을 정식 마스코트로 교체. 흰 도우미 카드와 남색 본문, 명확한 입력 테두리·커서, 흰 글자의 남색 채팅 버튼 적용. 빠른 선택지는 좁은 폭에서 줄바꿈한다. 기존 진입점 유지. |
| 챗봇 | AI는 흰 카드, 사용자 메시지는 하늘색 카드로 구분. 출처는 구분선 아래, 바로가기는 해당 답변 아래 큰 남색 버튼. 입력·힌트·비활성 전송·오류·재시도 색을 명시하고 마스코트 헤더 추가. HTTP·대화 상태·액션 검증은 유지. |
| 학습 | LearningTheme가 공통 색상·타입·버튼을 재사용. 배움터 헤더에 마스코트 추가. 스마트폰 실습·진도·완료 엔진은 변경하지 않았다. |
| 키오스크 웹 | 상단 임시 ☺를 원본 마스코트로 교체. 실제 주문 화면 재현과 5단계 학습 엔진은 보존. |
| 가이드 | 상태 카드와 플로팅 도우미의 로봇 이모지를 마스코트로 교체. 안내 글자·버튼 최소 높이 확대. 긴 서비스명·상태 배지·시작 문구가 겹치지 않도록 배치. 권한 안내 본문과 프로필 입력창은 스크롤 가능. |
| 공통 | Typography에 고정된 검정 글자색을 제거해 남색 버튼에서는 흰 contentColor를 정상 상속. 상단 배경에 따라 상태 표시줄 글자색을 구분. |

전화·병원·체크·잠금·경고 등 의미 있는 상태/기능 아이콘, 스마트폰 학습 그림은 마스코트가 아니므로 유지했다. 외부 앱·Android 시스템 권한 화면은 수정하지 않았다.

## 공통 토큰

| 용도 | 값 |
|---|---|
| 주요 남색 / 강조 노랑 / 하늘색 배경 | #211C50 / #FFD337 / #EAF5FB |
| 화면 배경 / 카드 | #F3F5F9 / #FFFFFF |
| 본문 / 보조 본문 | #191D32 / #3C465B |
| 링크·행동 / 오류 / 성공 | #006C94 / #AD2C37 / #13704A |
| 비활성 배경 / 글자 | #E8ECF3 / #3C465B |

본문은 주로 18~20sp, 제목 22~28sp. 공통 모서리는 12/20/24dp, 주요 실행 버튼은 최소 56~64dp다. 화면별 기존 구조는 유지하고 공통 MaterialTheme와 버튼 색을 재사용한다. 시스템 글자 확대를 막지 않는다. 주요 9개 글자/배경 조합은 대비 4.5:1 이상을 단위 테스트로 확인한다.

## 변경 파일

경로는 저장소 기준이며 기능 통합 단계의 기존 미커밋 파일과 구분한 이번 UI 수정 목록이다.

| 영역 | 파일 |
|---|---|
| 공통 | android/app/src/main/java/com/silverlingo/app/ui/theme/{Color,Theme,Type}.kt, ui/RingoMascot.kt |
| 홈 | android/app/src/main/java/com/silverringo/app/HomeScreen.kt, ui/theme/{Theme,Type}.kt |
| 챗봇·전환 | android/app/src/main/java/com/silverlingo/app/chat/ChatScreen.kt, MainActivity.kt |
| 가이드 | android/app/src/main/java/com/silverlingo/app/ui/screens/{MainDashboardScreen,UserProfileDialog,CompanionBrowserActivity}.kt, service/FloatingCompanionService.kt |
| 학습 | android/app/src/main/java/kr/silverringo/learning/{LearningTheme,LearningHub}.kt |
| 원본 복사 | android/app/src/main/res/drawable-nodpi/ringo_mascot.png, silver-ringo-c/web/assets/ringo_mascot.png |
| 웹 표시 | silver-ringo-c/web/index.html, styles.css |
| 검증 | android/app/src/test/java/com/silverlingo/app/UiPaletteTest.kt, android/app/src/androidTest/java/com/silverlingo/app/UiDesignTest.kt |

## 검증 범위와 남은 확인

검토용 로그·캡처는 Git 제외 경로 `.local/ui-review/`에 보관한다. 캡처 fixture는 로컬 HTTP Mock과 임시 화면 상태만 사용하며 실제 개인정보 저장·권한 부여·Gemini 호출을 하지 않는다. 기기 검사는 정상 폭과 320dp 폭/글자 1.5배에서 진행하고 에뮬레이터 크기·글자 설정은 원래대로 복원한다.

실제 렌더링 검토 대상은 홈, 배움터, 주차 목록, 스마트폰 설명, 가이드 카드, 권한 안내, 프로필 입력, 플로팅 도우미 표시, 채팅 키보드·로딩·긴 답변·출처·바로가기다. 전체 기기 회귀 검사는 채팅→학습/가이드→채팅 복귀, WebView 결과·진도, 스마트폰 실습도 포함한다. 키오스크 브라우저 검사는 5레벨·작은 폭·큰 글자·이미지·저장 실패·기존 진도 키 보존을 확인한다.

실기기의 똑닥 화면, 실제 권한 설정 왕복·오버레이 드래그/좌표·TTS, 제조사별 키보드와 글꼴, TalkBack, 실제 전화/문자/설정 앱 실습은 추가 검수해야 한다. 플로팅 Compose 표시 확인은 실제 외부 앱 위의 서비스 검증을 대신하지 않는다. 테스트에서 기존 진도를 초기화하지 않았지만 사용자의 실기기 기존 데이터는 직접 검사하지 않았다.

Python·지식 JSON·Manifest·서버 URL·접근성 서비스·학습 결과/엔진 핵심 파일과 참고 원본은 작업 시작 시 해시와 비교해 이번 UI 작업에서 변경되지 않았음을 확인한다. 앞선 기능 통합에서 변경된 로컬 키오스크 5레벨 지식의 DHub 동기화는 별도 서버 작업으로 남는다.

## 최종 실행 결과

| 검사 | 결과 |
|---|---|
| Android Debug / 서명 | 빌드 성공, APK v2 서명 검증 성공 |
| Kotlin | 23/23 통과. 기존 21개 + 색상 대비·글자색 상속 2개 |
| API37 에뮬레이터 | 전체 12/12 통과. 기존 9개 + UI 3개 |
| 320dp / 글자 1.5배 | UI 3/3 통과. 채팅 입력·전송, 긴 답변 바로가기, 홈/학습/가이드 왕복, 안내창·플로팅 표시 확인 |
| 키오스크 JavaScript | 18/18 통과 |
| Chrome 브라우저 | 420/1440px 전 5레벨 및 320px/큰 글자, 결과·이미지·진도·종료·저장 불가 검사 통과 |
| Team Sync workflow | 21/21 통과 |
| Team Sync local | 37개 중 35개 통과. Example-01의 기존 의도적 실패 2개를 그대로 유지 |
| Android Lint | 오류 0, 경고 51, 정보 1. 경고를 삭제·비활성화하지 않음 |

최종 정상 캡처는 `.local/ui-review/verified-final/`, 작은 화면 캡처는 `verified-small/`, 웹 렌더링은 `web-learning.png`다. 작은 화면의 카드 배지 겹침을 캡처로 발견해 수정하고 재검사했다. 최초 작은 화면 테스트의 가이드 실패는 LazyColumn의 아직 생성되지 않은 항목을 찾는 fixture 문제로, 목록을 먼저 스크롤하도록 고친 뒤 통과했다. 캡처의 화면 전환 애니메이션 잔상이 검토를 방해해 안정된 프레임을 기다리도록 했다.

APK: `C:\study\swproj\SilverRingo_Digital_Literacy_Assistant\.local\artifacts\SilverRingo-1.1.2-ui-unified-debug.apk`

SHA256: `75950D194663C3E4D240B65EF643AE40525A47EBB071096EEEE46544AB30FB24`

앞선 기능 통합을 포함한 미커밋 작업은 모두 유지했다. 이 문서의 결과는 로컬 검증이며 GitHub Actions 실행이나 실기기 설치 완료를 의미하지 않는다.
