import json
import sys
from pathlib import Path
import unittest
from Tester.tests.chat_contract import FEATURES

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'SilverRingo_Chat-bot' / 'src'))

from silver_ringo_d.action_registry import ActionRegistry
from silver_ringo_d.chat_service import ChatService
from silver_ringo_d.config import Settings
from silver_ringo_d.knowledge_store import KnowledgeStore
from silver_ringo_d.llm import FakeLLM, LLMError
from silver_ringo_d.models import ChatRequest, HistoryMessage
from silver_ringo_d.retriever import LexicalRetriever


def service(llm, retriever=None):
    store = KnowledgeStore(ROOT / 'SilverRingo_Chat-bot' / 'knowledge')
    store.load()
    return ChatService(retriever or LexicalRetriever(store), llm, ActionRegistry(), Settings())


class CapturingLLM:
    def __init__(self, action_ids=(), source_ids=(), reply='안내 답변'):
        self.action_ids = list(action_ids)
        self.source_ids = list(source_ids)
        self.context = None
        self.history = None
        self.features = None
        self.question = None
        self.reply = reply

    def generate(self, question, context, history, feature_index='[]'):
        self.question = question
        self.context = context
        self.history = history
        self.features = json.loads(feature_index)
        return json.dumps({
            'reply': self.reply,
            'source_ids': self.source_ids,
            'suggested_action_ids': self.action_ids,
        }, ensure_ascii=False)


class EmptyRetriever:
    def search(self, query, *, top_k, include_ideas):
        return []


class DChatServiceTests(unittest.TestCase):
    def test_setting_actions(self):
        """설정 질문의 검색 근거와 모델이 선택한 목적별 Android 경로를 확인한다."""
        for key, question in [('font', '글자 크기'), ('size', '화면 표시 크기'),
                              ('brightness', '화면 밝기'), ('sound', '벨소리 음량'),
                              ('timeout', '화면 자동 꺼짐 시간'), ('wifi', '와이파이 연결 방법'),
                              ('bluetooth', '무선 이어폰 연결')]:
            with self.subTest(key=key):
                llm = CapturingLLM(['guide_' + key], ['app:settings_' + key])
                response = service(llm).handle(ChatRequest(question))
                self.assertEqual(['settings.' + key], [a.target for a in response.suggested_actions])
                self.assertEqual(['app:settings_' + key], [s.id for s in response.sources])

    def test_app_answer_contains_evidence(self):
        """D-QA-01: 앱 설명 응답에 검색 근거가 포함된다."""
        response = service(FakeLLM()).handle(ChatRequest('실버링고는 어떤 앱이야?'))
        self.assertTrue(response.reply)
        self.assertTrue(any(source.id == 'app:overview' for source in response.sources))

    def test_general_question_does_not_get_a_shortcut_by_default(self):
        response = service(FakeLLM()).handle(ChatRequest('휴대폰 화면 밝기를 바꾸고 싶어'))

        self.assertTrue(response.reply)
        self.assertEqual([], response.suggested_actions)

    def test_learning_answer_contains_payment_evidence(self):
        """D-QA-02: 마이크로러닝 응답이 카드 결제 학습 근거를 포함한다."""
        response = service(FakeLLM()).handle(
            ChatRequest('키오스크에서 카드 결제하는 법을 배우고 싶어'))
        self.assertTrue(any(source.id == 'course:kiosk:level:4'
                            for source in response.sources))

    def test_assistant_answer_contains_ddocdoc_evidence(self):
        """D-QA-03: 병원 접수 안내 응답이 똑닥 근거를 포함한다."""
        response = service(FakeLLM()).handle(
            ChatRequest('똑닥으로 병원 접수를 하려는데 어려워'))
        self.assertTrue(any(source.id.startswith('guide:ddocdoc')
                            for source in response.sources))

    def test_unsupported_request_has_no_action(self):
        """D-QA-04: 정부24 요청에 현재 지원하지 않는 기능임을 안전하게 안내한다."""
        llm = CapturingLLM(reply='앱에서 확인된 정보로는 지원 여부를 알 수 없어요.')
        response = service(llm).handle(ChatRequest('실버링고에서 정부24로 등본을 발급할 수 있어?'))
        self.assertCountEqual(FEATURES.keys(), [item['id'] for item in llm.features])
        self.assertEqual(response.suggested_actions, [])
        self.assertFalse(any(source.id.startswith('guide:retired')
                             for source in response.sources))
        self.assertIn('확인된 정보로는 지원 여부를 알 수 없어요', response.reply)

    def test_gemini_failure_becomes_safe_error(self):
        """D-QA-05: Gemini 호출 실패가 안전한 공통 오류로 변환된다."""
        class FailingLLM:
            def generate(self, question, context, history, feature_index='[]'):
                raise LLMError('unavailable')
        with self.assertRaises(LLMError) as raised:
            service(FailingLLM()).handle(
                ChatRequest('키오스크에서 카드 결제하는 법을 배우고 싶어'))
        self.assertEqual(raised.exception.http_status, 503)
        self.assertNotIn('API', str(raised.exception))

    def test_llm_can_recommend_a_feature_without_retrieval_sources(self):
        llm = CapturingLLM([
            'open_kiosk_course', 'unknown_action', 'open_kiosk_course',
            'start_ddocdoc_companion', 'open_guide_home',
        ])

        history = [HistoryMessage('user', '무인 주문 기기가 어렵다')]
        response = service(llm, EmptyRetriever()).handle(
            ChatRequest('직원 없이 화면으로 주문하는 법을 연습하고 싶어', history))

        self.assertEqual([], response.sources)
        self.assertEqual(['open_kiosk_course', 'open_guide_home'],
                         [action.id for action in response.suggested_actions])
        self.assertEqual([], json.loads(llm.context))
        self.assertCountEqual([(name, route[0]) for name, route in FEATURES.items()],
                              [(item['id'], item['action_id']) for item in llm.features])
        self.assertEqual(history, llm.history)

    def test_retrieval_evidence_does_not_force_a_feature_action(self):
        llm = CapturingLLM()

        response = service(llm).handle(
            ChatRequest('키오스크에서 카드 결제하는 법을 배우고 싶어'))

        self.assertNotEqual([], json.loads(llm.context))
        self.assertCountEqual(FEATURES.keys(), [item['id'] for item in llm.features])
        self.assertEqual([], response.suggested_actions)

    def test_app_named_request_without_evidence_still_reaches_routing(self):
        llm = CapturingLLM(['open_kiosk_course'])
        question = '실버링고에서 직원 없이 화면으로 주문하는 법을 연습할 수 있어?'
        response = service(llm, EmptyRetriever()).handle(ChatRequest(question))
        self.assertEqual(question, llm.question)
        self.assertEqual([], response.sources)
        self.assertEqual(['open_kiosk_course'], [action.id for action in response.suggested_actions])

    def test_invalid_structured_reply_cannot_cross_service_boundary(self):
        from unittest.mock import Mock
        from silver_ringo_d.llm import encode_reply

        valid = json.loads(encode_reply('안내', (), ('open_kiosk_course',)))
        invalid = [
            dict(valid, source_ids=['kiosk_learning']),  # Feature IDs are not citations.
            dict(valid, target='https://example.invalid'),
            dict(valid, suggested_action_ids=[{'id': 'open_kiosk_course'}]),
            dict(valid, suggested_action_ids=['open_kiosk_course'] * 33),
            dict(valid, reply='a' * 2001),
            dict(valid, reply='비밀번호: sample1234'),
        ]
        raws = [json.dumps(value) for value in invalid]
        raws += ['{"reply":"안내","reply":"위조","source_ids":[],"suggested_action_ids":[]}',
                 ' ' * 16001, 'not JSON']
        for raw in raws:
            with self.subTest(raw=raw[:80]), self.assertRaises(LLMError):
                service(Mock(generate=Mock(return_value=raw)), EmptyRetriever()).handle(ChatRequest('안내해줘'))

    def test_duplicate_and_unretrieved_sources_are_rejected(self):
        for ids in (['course:kiosk:level:5'] * 2, ['made:up']):
            with self.subTest(ids=ids), self.assertRaises(LLMError):
                service(CapturingLLM(source_ids=ids)).handle(ChatRequest('키오스크 카드 결제'))


if __name__ == '__main__':
    unittest.main()
