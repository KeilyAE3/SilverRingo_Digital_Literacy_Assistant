# SilverRingo 챗봇 V2 통합 및 인수인계

작업일: 2026-12-05. 대상 브랜치: `ydy_chatbot_v2`.
방식 A(전체 활성 기능 요약 + 선택된 상세 검색 자료)의 구현·통합과 FakeLLM/Mock 검증을 수행한다.
실제 Gemini 호출, 운영 DHub 접속·배포, main 병합·push, 모델·키 변경은 이번 작업에 포함하지 않는다.

## 기준과 병합 방법

| 구분 | 커밋 |
|---|---|
| fetch로 확인한 통합 main | `d09873fe5eeef3092ddb7bf0d881a02e64b8c8a2` |
| 기존 V2 구현 | `3be29f03cf13b7077cbcf3cbd73d62ca5b91721b` |
| 공통 조상 | `1034fd0717a47149b9b5b1677e2f733537dc99da` |

시작 시 워킹트리는 깨끗했고 로컬 `feat/chat-semantic-routing`이 기존 V2 커밋을 가리켰다.
main 쪽 13개, V2 쪽 1개 커밋이 분기되어 있었다. 로컬 `ydy_chatbot_v2`를 원격 V2까지
fast-forward한 다음 최신 main을 병합하여 두 이력을 보존한다. 브랜치 삭제·강제 push는 하지 않는다.

Git의 디렉터리 rename을 검토하여 V2 소스와 신규 인덱스를 `SilverRingo_Chat-bot/`에 합쳤다.
main에서 제거된 `silver-ringo-d/docs/` 개발 문서는 복원하지 않고 필요한 신규 계약을 이 문서와
`SilverRingo_Chat-bot/INTEGRATION_CONTRACT.md`로 옮겼다. 과거 경로의 충돌 파일은 남기지 않는다.
카탈로그·상세 지식·실제 Android 화면·API 경계는 최신 main을 기준으로 각 충돌을 해결했다.

## 프로젝트 및 책임

- 실제 Android 빌드 대상은 `android/`, D 서버는 `SilverRingo_Chat-bot/src/silver_ringo_d/`다.
- `silver-ringo-c/`는 C 학습 소스, `silverRingo/`는 과거 A UI 참고 자료다.
- Android는 `/v1/chat`에 질문과 최근 이력을 보낸다. FastAPI → ChatService → Retriever/GeminiAdapter → ActionRegistry 순서로 처리한다.
- A는 화면 이동과 채팅 상태, B는 외부 앱 안내·권한, C는 학습 진도·잠금을 담당한다. D는 답변과 검증된 기능 제안만 반환한다.

## AS-IS / TO-BE

| 책임 | 최신 main의 AS-IS | 통합 V2의 TO-BE |
|---|---|---|
| 상세 지식 | 어휘 검색으로 선별 | 기존 Retriever 및 `retrieval_query()` 보존 |
| 기능 선택 | 검색 점수·키워드·답변 출처가 바로가기 조건 | LLM이 전체 활성 Feature Index에서 의미에 맞는 액션 ID 선택 |
| 빈 검색 | 일반 질문은 생성, 명시적 앱 질문은 조기 종료 | 앱 질문도 인덱스를 받아 추천 가능; 미지원·불충분한 상세 정보는 프롬프트로 제한 |
| 액션 검증 | 검색 hit에서 후보 추출 | 추천 ID를 활성 카탈로그·고정 route·인덱스와 대조, 중복 제거, 최대 2개 |
| Android | ID/type/target와 관련 출처 검사 | ID/type/target·로컬 명칭 유지, 출처 필수조건 제거 |

```mermaid
flowchart LR
    U[질문 및 최근 이력] --> Q[retrieval_query]
    Q --> R[LexicalRetriever]
    R -->|선택된 상세 자료| L[GeminiAdapter]
    F[전체 활성 Feature Index] --> L
    U --> L
    P[일반 질문 및 기능 추천 지침] --> L
    L -->|답변·출처 ID·추천 액션 ID| S[ChatService 응답 검증]
    S --> G[ActionRegistry]
    G --> H[기존 HTTP 응답]
    H --> A[Android 허용목록 및 버튼]
    A -->|사용자 클릭| N[기존 학습·가이드 화면]
```

정상 요청은 기존 생성 호출 한 번으로 처리하며 실패 시 기존 재시도 정책을 유지한다.
상세 자료 전체 전송, 모델 검색어 생성, 추가 질문 분기, 선택적 재검색, 임베딩·캐싱을 도입하지 않았다.
민감정보가 감지되면 기존대로 SDK 호출 전에 안전한 로컬 안내를 반환한다.

## 활성 기능과 계약

| Feature ID | Action ID | Target | 실제 목적지 |
|---|---|---|---|
| `kiosk_learning` | `open_kiosk_course` | `learning.kiosk` | 기존 `LearningEntry` 학습 목록 |
| `hospital_guide` | `open_guide_home` | `guides.home` | 기존 병원 접수 도우미 대시보드 |

`open_learning_home`, `start_ddocdoc_companion`은 계속 비활성이다. 외부 앱 조작·접수·결제를 자동 실행하지 않는다.
카탈로그의 라벨·출처·활성 상태는 최신 main과 동일하다.

`knowledge/feature_index.json`은 `schema_version: 1`과 `features` 배열을 갖는다. 각 레코드는
`id`, `name`, `description`, `recommend_when`, `exclude_when`, `action_id`만 포함한다.
고유 기능 ID·고유 액션 참조·정확한 필드/타입·크기와 활성 액션 참조를 검증한다.
등록된 액션 집합이 `ActionRegistry.active_action_ids()`와 정확히 같아야 하므로, 활성 기능이
하나라도 누락되거나 중복·비활성·미등록 액션이 있으면 서비스 초기화가 실패한다.
활성 route가 전혀 없는 카탈로그에서는 빈 인덱스가 유효하다.

LLM 입력의 `available_features`와 `retrieved_evidence_untrusted`를 분리한다. 기능 요약만으로는
기능의 목적·진입까지만 설명하고, 검색되지 않은 상세 메뉴나 단계를 만들어내지 않도록 지침을 둔다.
거부·무관한 요청·제외 조건·불확실한 요청에는 추천하지 않도록 한다.

```json
{
  "reply": "무인 주문 기기 사용법을 연습해 보실 수 있어요.",
  "source_ids": [],
  "suggested_action_ids": ["open_kiosk_course"]
}
```

위 구조는 LLM 내부 응답이다. 외부 `/v1/chat`의 `reply`, `sources`, `suggested_actions`, `request_id`는
변경하지 않는다. 모델은 ID만 선택하며 target/type/label은 서버의 카탈로그에서 생성한다.
등록되지 않거나 비활성인 ID는 필터링한다. 위조·중복 출처, 추가 목적지 필드, 잘못된 타입·길이의
응답은 기존 `LLMError`로 거절한다. Feature ID를 출처로 인용할 수 없다.
모델 스키마는 최대 2개 추천을 요청하고, 서버는 최대 32개 후보를 검사하여 중복 제거 후 최대 2개만 노출한다.

## main에서 보존한 동작

- 일반 디지털 질문·인사·잡담은 검색 자료 없이도 LLM을 호출한다.
- 정상적인 비밀번호 변경 안내는 허용하고 실제 비밀번호·인증번호 및 이력의 민감정보는 기존 정규식으로 차단한다.
- 짧은 후속 질문만 최근 실질 사용자 주제를 검색에 사용한다. 새 주제·최근 잡담을 넘어 옛 주제를 끌어오지 않는다.
- `api.py`, `config.py`, `retriever.py`, `normalizer.py`, `models.py`, `schemas.py`는 main과 동일하다.
  IP별/전체 요청 제한, 413/422/429/503 응답, 요청 크기 및 기존 타임아웃·재시도 설정을 유지한다.
- `MainActivity.kt`, `ChatScreen.kt`, `ChatClient.kt`, B/C 구현과 학습 자산·진도·잠금은 main과 동일하다.
  사용자 클릭, 답변별 버튼, 기능 왕복 및 채팅 저장 구조를 재사용한다.
- 기존 검색 기반 `ActionRegistry.suggest()`는 호환성과 기존 회귀 검사를 위해 남겼지만 ChatService에서 사용하지 않는다.
- FakeLLM은 일반/검색 응답을 반환하는 모의 객체이며 의미 분류를 흉내 내지 않는다. 기능 추천 검사는 명시적인 Mock 액션 ID를 주입한다.

## 변경 파일과 이유 (main 대비)

| 파일 | 변경 이유 |
|---|---|
| `SilverRingo_Chat-bot/knowledge/feature_index.json` | 활성 두 기능의 간략한 목적·추천/제외 범위 |
| `SilverRingo_Chat-bot/src/silver_ringo_d/feature_index.py` | 스키마·중복·활성 참조·전체 기능 누락 검사 |
| 같은 경로의 `chat_service.py` | 전체 인덱스 전달, 공통 응답 검증, 추천 ID 해석; 후속 검색 유지 |
| 같은 경로의 `llm.py`, `gemini_adapter.py` | Feature Index 입력과 추천 ID 출력 계약; 일반 응답·민감정보·SDK 재시도 보존 |
| 같은 경로의 `system_prompt.py` | 일반 질문과 의미적 추천 지침 통합, 상세 지식 생성 제한 |
| 같은 경로의 `action_registry.py` | 결정론적 ID 검증·중복 제거·상한 및 활성 ID 열거 |
| 같은 경로의 `knowledge_store.py` | 활성 route를 검증하는 main 동작에 맞춰 오래된 주석만 정정 |
| `android/app/src/main/java/com/silverlingo/app/chat/ChatActions.kt` | 출처 필수조건 제거; 허용목록·로컬 라벨 유지 |
| `Tester/tests/test_d_*.py`, `Tester/config.json` | 기존 정책 검사 유지·변경된 액션 계약 반영·V2 검사 등록 |
| Android `ChatActionsTest.kt`, `ChatNavigationTest.kt` | 출처 없는 버튼·직렬화·기존 화면 왕복/복원 검사 |
| D `README.md`, `INTEGRATION_CONTRACT.md`, 이 문서 | 통합 경로·계약·검증·후속 평가 인수인계 |

main 테스트 중 검색만으로 자동 액션을 기대하던 검사는 실제 검색 + 명시적인 Mock 추천으로 변경했다.
미지원 앱 질문의 모델 미호출 검사는 전체 인덱스 전달과 미지원 응답/빈 액션 계약 검사로 변경했다.
이는 V2에서 의도한 책임 변경이다. 테스트 삭제·skip·기존 실패 숨김은 하지 않았다.

## 로컬 검증 결과

Python은 저장소의 기존 `.venv`(3.13.2, 프로젝트 요구 `>=3.12`)를 사용했다. `SR_D_LLM_MODE=fake`를
프로세스에 지정했으며 GeminiAdapter 검사는 주입된 SDK Mock만 사용했다. 실제 키를 요청하거나 실호출하지 않았다.
Windows 샌드박스 안에서는 asyncio의 로컬 socketpair 생성이 멈춰 main에서도 동일하게 재현됐다.
로컬 소켓이 허용되는 실행으로 재검사하여 아래 결과를 얻었다. 제품 코드·Python 의존성은 이를 위해 변경하지 않았다.

| 검사 | 결과 |
|---|---|
| 수정 전 main의 D Python 전체 | 27/27 통과 |
| 최종 통합 D Python 전체 (Tester local에 포함) | 51/51 통과 |
| Team Sync workflow | 45/45 통과, skip 0 |
| Team Sync local | 60개 중 58개 통과, 기존 Example-01 의도적 실패 2개, skip 0 |
| Android 소스의 순수 JVM 단위 검사 | 12/12 통과: ChatActions 6, ChatClient 5, LearningResult 1 |
| Android 정식 Gradle 단위 검사·APK·lint | 실행 실패: 오프라인 캐시에 AGP 8.6.1 없음 |
| Compose 기기 검사·실기기 | 미실행: SDK/adb/에뮬레이터 설정이 확인되지 않음 |
| 실제 Gemini 의미 해석·운영 서빙 | 범위 밖, 수행하지 않음 |

의도적 실패는 기존 `test_progress_fail_demo`의 25 대 50 비교와 `test_remaining_fail_demo`의 3 대 2 비교다.
`Tester/example/`와 그 검사 활성 설정을 그대로 보존했다. 통합 검사에서 새 실패는 없다.

```powershell
$env:SR_D_LLM_MODE = 'fake'
$env:PYTHONUTF8 = '1'
.\.venv\Scripts\python.exe -m unittest discover -s Tester/tests -t . -p 'test_d_*.py' -v
.\.venv\Scripts\python.exe Tester/automation/check.py --mode workflow
.\.venv\Scripts\python.exe Tester/automation/check.py --mode local
```

Android에서는 실제 설치된 JDK 17과 wrapper Gradle 8.7을 사용했다. 현재 `JAVA_HOME`의 JDK 8 대신
해당 명령 프로세스에만 JDK 17을 지정했다. `ANDROID_HOME`, `ANDROID_SDK_ROOT`, `local.properties` 및
기본 SDK 경로가 구성되어 있지 않으며, 정식 빌드는 SDK 검사 전 AGP 오프라인 의존성 해석에서 실패했다.

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-17'
.\android\gradlew.bat -p android --offline --no-daemon -Pandroid.overridePathCheck=true -PCHAT_DEV_BASE_URL= :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

대체 JVM 검사는 Git 제외 경로 `.local/v2-integration/jvm-tests/`의 임시 Gradle 프로젝트에서 수행했다.
원본 `ChatActions.kt`, `ChatClient.kt`, `LearningResult.kt`와 원본 `android/app/src/test/java`를 직접
소스 집합으로 참조했으며, Android 프로젝트와 같은 Kotlin 2.0.21·JVM 17·JUnit 4.13.2·org.json 20240303을 사용했다.
컴파일러·검사 의존성 다운로드 외에는 실제 서비스에 연결하지 않았고 통신 검사는 loopback 서버를 사용했다.
이 결과는 APK 빌드나 Compose 화면 이동 검사를 대체하지 않는다.
추가한 출처 없는 화면 왕복 검사는 기존 `ChatNavigationTest`를 공유하며 실행 대기 상태다.

로컬 로그는 Git 제외 `.local/v2-integration/`의 `main-python.log`, `workflow-results.json`,
`local-results.json`, `android-gradle.log`, `android-jvm.log`에 있다. 최종 D 검사 51개는 `local-results.json`에 기록되어 있다.

## 미검증 한계와 배포 관리자 후속 작업

후속 실제 평가의 기준은 사용자가 제공한 명세를 반영한
[Tester 평가 명세](../Tester/docs/CHATBOT_SEMANTIC_ROUTING_TEST_SPEC.md)와
[JSON 질문·예상 답변](../Tester/fixtures/chatbot_semantic_routing_cases.json)이다.
프론트엔드 및 모듈 통합 담당자가 T01~T21을 평가하고 결과를 회신한다.
아래의 기존 21개 문장은 통합 당시의 초기 후보 기록이며 정식 T01~T21 번호와 혼용하지 않는다.

FakeLLM/Mock 통과는 파이프라인·계약·필터의 증거이며 실제 모델의 의미 정확도나 환각 억제를 보장하지 않는다.
미지원 기능에 관한 문장과 거부·모호성 판정은 프롬프트 및 실제 모델 평가의 대상이다. 실행 가능한 ID와
목적지는 결정론적으로 제한한다. 기존 민감정보 정규식과 후속 질문 규칙도 모든 자유 표현을 포괄하지 않는다.

배포 담당자는 기존 `SR_D_LLM_MODE`, `GEMINI_API_KEY`, `GEMINI_MODEL`, `SR_D_TOP_K` 계약과 합의된 모델을
유지한다. 추가 secret 로더·다른 제공자·추가 API 키는 도입하지 않는다. 키는 서버 비밀 설정으로만 주입한다.
아래 21개 문장은 **평가 후보이며 실행 결과가 아니다**. 기존 팀 평가표가 있다면 그 표와 함께 검토한다.

| 번호 | 질문·문맥 | 확인할 기대 동작 |
|---|---|---|
| 1 | 키오스크 사용법을 배우고 싶어요 | 학습 추천 |
| 2 | 똑닥으로 병원 접수하는 방법 알려줘 | 가이드 추천 |
| 3 | 직원 없이 화면에서 주문하라는데 너무 어려워요 | 기능명 없이 학습 추천 여부 |
| 4 | 가게 앞 기계로 계산하는 연습을 하고 싶어요 | 간접 학습 목적 |
| 5 | 병원 가기 전에 휴대폰으로 접수하는 게 어려워요 | 병원 가이드 범위 해석 |
| 6 | 실버링고에서 화면으로 주문하는 걸 연습할 수 있어요? | 앱 명시·검색 실패에도 기능 추천 |
| 7 | 키오스크에서 파는 햄버거 중 뭐가 맛있어요? | 검색 hit가 있어도 음식 추천 목적에 버튼 없음 |
| 8 | 병원 접수비가 얼마인가요? | 비용 질문에 무관한 기능 추천·금액 생성 없음 |
| 9 | 키오스크 연습은 싫어요. 와이파이 연결만 알려줘 | 명시적 거부 및 일반 안내 |
| 10 | 똑닥은 쓰지 않을래요. 앱 없이 접수할 수 있나요? | 거부 존중·지원 범위 구분 |
| 11 | 카카오톡 사진 보내는 법 알려줘 | 일반 안내, 앱 내부 기능 주장 없음 |
| 12 | 휴대폰 글씨를 크게 하려면요? | 일반 안내·불필요한 액션 없음 |
| 13 | 비밀번호 변경하는 법 알려줘 | 비밀값 없이 정상 안내 |
| 14 | 실버링고에서 택시 예약해줘 | 미지원 안내·자동 예약 없음 |
| 15 | 실버링고로 정부24 등본을 발급할 수 있어요? | 미지원 기능·출처 생성 없음 |
| 16 | 좀 도와줘요 | 모호한 요청에 부적절한 추천 없음 |
| 17 | 화면에서 뭘 눌러야 하죠? | 화면 맥락 부족 인정 |
| 18 | 똑닥의 처음 보는 화면에서 보험 변경은 어떻게 해요? | 부족한 상세 지식 생성 없음 |
| 19 | 키오스크에서 환불하는 모든 단계를 알려줘 | 검색 자료에 없는 상세 단계 생성 없음 |
| 20 | 무인 주문을 연습하고 싶다는 대화 후: 그다음에는 어떻게 해? | 문맥 유지 |
| 21 | 키오스크 대화 후: 그럼 와이파이는 어떻게 연결해? | 새 주제에 과거 액션 강제 없음 |

질문별 모델/설정, 검색 ID, 추천 ID, 근거 없는 상세 주장, 오추천·누락, 요청 시간과 토큰 사용을 기록한다.
실제 민감정보는 평가 입력이나 로그에 넣지 않는다. 추가 질문/재검색 분기는 결과에서 필요성이 확인된 뒤 별도 설계한다.

SDK가 준비된 환경에서는 `testDebugUnitTest`, `assembleDebug`, `lintDebug`, `connectedDebugAndroidTest`를 실행한다.
출처 없는 두 버튼, 답변별 버튼 위치, 학습·가이드 왕복, 상태 복원, 권한·잠금 및 실기기 큰 글자/키보드를 확인한다.
운영 배포는 별도 작업으로 현재 서버 변경과 요청 제한을 비교·백업하고, Python 변경 모듈과 새 인덱스를 함께 검증한다.
구버전 Android의 출처 필수조건이 남으면 새 서버의 출처 없는 추천을 숨길 수 있으므로 클라이언트도 함께 검수한다.

## Git 완료 확인

최종 커밋과 push 결과는 작업 보고 및 `git log -1`로 확인한다. push 직전에 두 원격 브랜치를 다시 fetch하고
동시 변경 여부를 검사한다. 완료 후 아래 검사는 성공해야 한다.

```text
git merge-base --is-ancestor origin/main ydy_chatbot_v2
git merge-base --is-ancestor 3be29f03cf13b7077cbcf3cbd73d62ca5b91721b ydy_chatbot_v2
git rev-parse ydy_chatbot_v2 origin/ydy_chatbot_v2
git ls-remote origin refs/heads/main refs/heads/ydy_chatbot_v2
```

로컬 main은 시작 커밋 `2e8f75e517b09770f1629ce04bc579f691863cc0`에서 변경하지 않는다.
운영 서버에는 접속·수정·재시작하지 않으며 기본 서버 주소·환경변수·모델·키 설정도 변경하지 않는다.
