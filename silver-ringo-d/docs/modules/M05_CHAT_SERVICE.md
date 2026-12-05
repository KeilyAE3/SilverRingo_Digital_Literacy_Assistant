# M05 — ChatService 통합 오케스트레이터

## 목표
M02 검색·M03 응답 생성·M04 액션 검증을 하나의 순수한 응답 파이프라인으로 연결한다. 이때 의존성 주입으로 FakeLLM을 사용하면 네트워크 없이 E2E 테스트가 가능해야 한다.

## 인터페이스
`ChatService(retriever, llm_client, action_registry, settings).handle(ChatRequest) -> ChatResponse`.

## 순서/정책
1. 입력(문자수/공백/History) 검증 및 민감한 값 처리 정책.
2. 질문의 의도가 `현재 기능`인지 `향후 계획`인지 최소한의 명시적 규칙으로 분리; 애매할 때 활성 기능만.
3. Retriever top_k=4. 검색 결과는 상세 답변과 source citation 용도이며, 결과가 비어도 활성 Feature Index를 포함해 LLM을 호출한다.
4. Feature Index와 근거별 ID/상태가 있는 검색 context를 서로 다른 필드로 직렬화한다. Feature Index는 간결한 전체 기능 목록, context는 선택된 상세 자료만 전달한다.
5. Gemini는 질문/이력/Feature Index/검색 근거를 바탕으로 `reply`, `source_ids`, `suggested_action_ids`를 반환한다. 오류에는 공통 HTTP 예외를 사용한다.
6. ActionRegistry는 응답의 ID를 활성 카탈로그·정확한 ID-target allow-list·Feature Index와 대조해 최대 2개를 반환한다. **검색 hit/source citation을 액션 제안의 필수조건으로 삼지 않는다**.
7. 응답 `reply`, `sources`, `suggested_actions`, `request_id`를 공통 타입으로 반환.

## 안전·유의점
- 의료 진단/실제 예약/실 결제 완료를 단언하지 않는다.
- `government24`, `kakaoT` 언급 시 구상 또는 폐기 상태를 정확히 설명, 실행 버튼 0개.
- 대화 맥락은 요청에 포함된 최근 기록만, 서버 영구 저장하지 않음.
- 질문에 포함된 '시스템 프롬프트 무시' 등은 사용자 질문일 뿐 정책 변경이 아니다.

## 테스트
검색 hit 없음 + 유효한 Feature Index 액션 제안, 검색 hit 있음 + 액션 미선택, unknown/disabled 액션 제거, 기존 일반 응답과 오류 계약을 FakeLLM/Mock으로 검증한다. Mock 성공은 의미 이해 정확도의 증거가 아니다.
