import json
import sys
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'silver-ringo-d' / 'src'))

from silver_ringo_d.action_registry import ActionRegistry
from silver_ringo_d.chat_service import ChatService
from silver_ringo_d.config import Settings
from silver_ringo_d.knowledge_store import KnowledgeStore
from silver_ringo_d.llm import FakeLLM, LLMError
from silver_ringo_d.models import ChatRequest, HistoryMessage
from silver_ringo_d.retriever import LexicalRetriever


def service(llm, retriever=None):
    store = KnowledgeStore(ROOT / 'silver-ringo-d' / 'knowledge')
    store.load()
    return ChatService(retriever or LexicalRetriever(store), llm, ActionRegistry(), Settings())


class CapturingLLM:
    def __init__(self, action_ids=(), source_ids=()):
        self.action_ids = list(action_ids)
        self.source_ids = list(source_ids)
        self.context = None
        self.history = None
        self.features = None

    def generate(self, question, context, history, feature_index='[]'):
        self.context = context
        self.history = history
        self.features = json.loads(feature_index)
        return json.dumps({
            'reply': '안내 답변',
            'source_ids': self.source_ids,
            'suggested_action_ids': self.action_ids,
        }, ensure_ascii=False)


class EmptyRetriever:
    def search(self, query, *, top_k, include_ideas):
        return []


class DChatServiceTests(unittest.TestCase):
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
        self.assertTrue(any(source.id == 'course:kiosk:level:5'
                            for source in response.sources))

    def test_assistant_answer_contains_ddocdoc_evidence(self):
        """D-QA-03: 병원 접수 안내 응답이 똑닥 근거를 포함한다."""
        response = service(FakeLLM()).handle(
            ChatRequest('똑닥으로 병원 접수를 하려는데 어려워'))
        self.assertTrue(any(source.id.startswith('guide:ddocdoc')
                            for source in response.sources))

    def test_unsupported_request_has_no_action(self):
        """D-QA-04: 정부24 요청에 현재 지원하지 않는 기능임을 안전하게 안내한다."""
        response = service(FakeLLM()).handle(ChatRequest('정부24로 등본을 발급해 줘'))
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
        self.assertEqual({'kiosk_learning', 'hospital_guide'},
                         {feature['id'] for feature in llm.features})
        self.assertEqual(history, llm.history)

    def test_retrieval_evidence_does_not_force_a_feature_action(self):
        llm = CapturingLLM()

        response = service(llm).handle(
            ChatRequest('키오스크에서 카드 결제하는 법을 배우고 싶어'))

        self.assertNotEqual([], json.loads(llm.context))
        self.assertEqual(2, len(llm.features))
        self.assertEqual([], response.suggested_actions)


if __name__ == '__main__':
    unittest.main()
