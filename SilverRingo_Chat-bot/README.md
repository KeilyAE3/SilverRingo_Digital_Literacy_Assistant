# SilverRingo D

D파트는 일반 디지털 질문·잡담, 상세 지식 검색, Feature Index 기반 의미적 기능 추천,
LLM 경계와 FastAPI를 담당한다. 최신 통합 Android는 검증된 두 화면 진입을 지원한다.
검색 자료와 기능 목록은 따로 전달하며, 상세 출처 없이도 유효한 기능을 추천할 수 있다.
이번 V2는 로컬 FakeLLM/Mock으로 검증하며 운영 서버에는 배포하지 않는다.
[V2 통합 설계·검증·인수인계](../docs/CHATBOT_SEMANTIC_ROUTING.md)를 따른다.

## 로컬 실행

Fake 모드 데모:

```text
python SilverRingo_Chat-bot/scripts/demo_queries.py
```

HTTP API:

```text
pip install -e "./SilverRingo_Chat-bot[api]"
uvicorn silver_ringo_d.api:app --app-dir SilverRingo_Chat-bot/src --host 127.0.0.1 --port 8000
```

실제 Gemini는 모바일 앱이 아니라 D 서버의 환경변수로 설정한다. `.env`는 Git에서
제외되며 API 키를 코드·로그·APK에 넣지 않는다.

## 테스트

Tester의 등록 목록이 유일한 공통 검사 진입점이다.

```text
python Tester/automation/check.py --mode local
python Tester/automation/check.py --mode workflow
```

실행 범위는 `Tester/config.json`을 따른다. workflow는 기존 HTTP·문맥·요청 제한과
V2 Feature Index·LLM 계약·액션 검사를 실행하고, local은 검색 및 예제 검사도 포함한다.
Example-01에는 실패 보고 형식을 확인하기 위한 의도적 실패 2개가 그대로 남아 있다.

M07 예시 지식은 [Tester/example/knowledge](../Tester/example/knowledge)에 있다.
이는 `example_only=true`인 QA용 더미 자료이며 `SilverRingo_Chat-bot/knowledge`의
런타임 자료와 분리되어 있다. 실행 서비스는 이 예시를 읽지 않는다.

## 인터페이스

- 내부: `ChatService.handle(ChatRequest) -> ChatResponse`
- 외부: `POST /v1/chat`, `GET /health`
- `knowledge/feature_index.json`은 기능 선택용 요약이며 상세 검색 자료와 분리된다.
- `suggested_actions`는 LLM이 선택한 ID를 ActionRegistry가 검증한 결과다. 현재
  `open_kiosk_course`와 `open_guide_home`만 활성 route allow-list에 포함된다.
- Retriever 결과는 출처 인용용이며 기능 추천의 필수조건이 아니다. D는 화면 전환이나
  외부 앱 조작을 수행하지 않는다.

## 데이터 한계

현재 확인된 표본은 A 홈 메뉴, C 키오스크 1개 코스/6레벨, B 똑닥 Native/Web
안내다. 자유로운 사용자 발화 전반의 검색 성능을 보장하지 않으며, 정부24·카카오T
등 폐기 자료는 현재 기능으로 안내하지 않는다.
