# SilverRingo D

D파트는 Feature Index를 활용한 의미적 기능 라우팅, 상세 지식 검색, LLM 경계,
액션 허용목록, ChatService, FastAPI HTTP 경계를 담당한다. Android UI와 실제 기능
화면은 별도 컴포넌트 소유이며, D는 제안된 액션 ID만 반환한다.

## 로컬 실행

Fake 모드 데모:

```text
python silver-ringo-d/scripts/demo_queries.py
```

HTTP API:

```text
pip install -e "./silver-ringo-d[api]"
uvicorn silver_ringo_d.api:app --app-dir silver-ringo-d/src --host 127.0.0.1 --port 8000
```

실제 Gemini는 모바일 앱이 아니라 D 서버의 환경변수로 설정한다. `.env`는 Git에서
제외되며 API 키를 코드·로그·APK에 넣지 않는다.

## 테스트

Tester의 등록 목록이 유일한 공통 검사 진입점이다.

```text
python Tester/automation/check.py --mode local
python Tester/automation/check.py --mode workflow
```

main workflow는 대표 최종 QA 6개(D-QA-01~06)만 실행한다. 상세 회귀 검사는
local 모드에서 실행한다.

M07 예시 지식은 [Tester/example/knowledge](../Tester/example/knowledge)에 있다.
이는 `example_only=true`인 QA용 더미 자료이며 `silver-ringo-d/knowledge`의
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
