# 2026-12-06 로컬 최신 기능 통합

기준은 main d09873f 위에 남아 있던 1.1.2/code 4 기능·디자인 작업이다. 이를 보존하고 Juno f9846cf와 ydy_chatbot_v2 4bc469b의 변경만 파일별로 반영했다. 브랜치 전체 병합·Commit·Push·DHub 접속/배포는 하지 않았다. 기존 수정 파일은 `.local/integration-dec06-backup/`에 보관했다.

## 반영한 기능

- 가이드: 모든 앱 도우미, 공통 버튼의 쉬운 설명, 구글 G 검색창 안내, 알림 숫자 배지 구분, 보안/인증 화면 제외. 접근성 전용 오버레이와 기존 똑닥 순서 안내를 함께 유지한다.
- 챗봇: Gemini가 기능 인덱스를 보고 질문의 의미로 학습/병원 가이드를 추천한다. RAG 출처와 기능 추천을 분리하고 Android도 출처 없는 허용 액션을 표시한다. 임의 ID/목적지 차단과 최대 2개 제한은 유지한다.
- 기존 스마트폰 1주차, 키오스크 5레벨, 저장 키, 홈·대화 복귀, 마스코트·디자인을 보존했다. 버전과 Gradle/Kotlin/Compose/SDK·서버 주소·Manifest·요청 제한은 변경하지 않았다.

## 통합 시 맞춘 부분

| 파일 | 처리 |
|---|---|
| service/{FloatingCompanionService,SilverAccessibilityService,UniversalGuide}.kt | 최신 가이드 동작 반영, 기존 마스코트 유지, 범용 버튼 접근성 설명 구분 |
| ui/screens/MainDashboardScreen.kt | 새 진입 카드 추가, 로컬 디자인·스크롤 import와 새 Toast import 함께 보존. 로봇 이모지 설명을 링고로 변경 |
| chat/ChatActions.kt 및 관련 Kotlin/기기 테스트 | 출처 없는 추천 허용, 기존 허용 ID/목적지 검증 유지. 채팅 왕복·복원 검사 재사용 |
| SilverRingo_Chat-bot/src/silver_ringo_d/ | action_registry, chat_service, gemini_adapter, knowledge_store, llm, system_prompt 갱신. feature_index 추가. 로컬 5레벨 검증 유지 |
| knowledge/{feature_index,app_info}.json | 새 기능 인덱스 추가, 실제 범용 가이드 범위 설명. 기존 새 학습 자료 유지 |
| Tester/config.json 및 챗봇 테스트·명세 | 의미 기반 추천 검사 등록. HTTP 결제 출처는 실제 4단계로 수정, T19의 5단계 예시는 혼자 주문으로 수정 |
| UiDesignTest.kt, UniversalGuideTest.kt | 범용 UI 진입·마스코트 표시·버튼 동작과 구글 검색창/배지/보안 앱 규칙 검사 |
| IntegratedAppTest.kt | WebView JavaScript의 비동기 홈 복귀가 끝난 뒤 완료 표시를 검사하도록 대기 |

## 운영 서버에 반영할 때

이번 APK는 기존 DHub URL로 연결된다. 새 의미 기반 추천은 로컬 코드에서 검증했으며 운영 서버에는 아직 배포하지 않았다. 따라서 APK만 설치해도 새 범용 가이드는 사용할 수 있지만 실제 챗봇은 기존 서버 정책으로 답한다.

별도 배포에서는 위 Python 모듈들과 `feature_index.json`, 기존 5레벨 `learning_courses.json`, `app_info.json`을 함께 반영해야 한다. VM 코드를 먼저 백업·비교하고 기존 요청 제한과 환경변수·systemd 설정을 보존한다. 비밀 파일 열람이나 기존 서버를 git pull로 덮어쓰는 작업은 하지 않는다. POST /v1/chat 외부 계약은 동일하다. 모델 내부 응답의 suggested_action_ids는 서버에서 검증 후 기존 suggested_actions로 변환한다.

## 검증

실제 Gemini 호출 없이 Fake/Mock으로 검사했다. 로그와 화면 캡처는 `.local/integration-dec06/`에 보관한다. Team Sync workflow 68/68, local 84개 중 82개 통과이며 나머지 2개는 기존 Example-01 의도적 실패다. JavaScript 18/18과 Chrome의 5레벨·진도·결과·작은 폭/큰 글자 검사는 통과했다.

실제 DHub 의미 정확도, 똑닥 실기기 화면과 제조사별 접근성/오버레이 권한·좌표·TTS는 별도 확인이 필요하다. 이번 기기 검사의 플로팅 표시는 외부 앱 위 실제 서비스 전체 검증을 대신하지 않는다.

최종 Android Debug 빌드·서명 검증 성공. Kotlin 27/27, API37 에뮬레이터 13/13 통과. 출처 없는 추천과 기존 출처 있는 추천 모두 학습/가이드 왕복 및 대화 복원을 확인했다. 새 범용 진입 카드와 링고 위젯은 캡처로 확인했다. Lint 오류 0, 경고 48, 정보 1이며 검사를 비활성화하지 않았다.

APK: `C:\study\swproj\SilverRingo_Digital_Literacy_Assistant\.local\artifacts\SilverRingo-1.1.2-integrated-20261206-debug.apk`

SHA256: `1EE4933F9A15E5A81AE9F002D041485ABB8AEA3996A207A84A8A584E9317FE42`
