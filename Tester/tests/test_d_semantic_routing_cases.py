"""Authored examples through the real pipeline with an SDK Mock.

Passing these tests does not evaluate Gemini's semantic accuracy or Android UI.
The fixture's live-evaluation status remains NOT_RUN.
"""
from dataclasses import asdict
import json
from pathlib import Path
import re
import sys
from types import SimpleNamespace
import unittest
from unittest.mock import Mock

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'SilverRingo_Chat-bot' / 'src'))

from silver_ringo_d.action_registry import ActionRegistry
from silver_ringo_d.chat_service import ChatService
from silver_ringo_d.config import Settings
from silver_ringo_d.feature_index import load_feature_index
from silver_ringo_d.gemini_adapter import GeminiAdapter
from silver_ringo_d.knowledge_store import KnowledgeStore
from silver_ringo_d.llm import LLMError
from silver_ringo_d.models import ChatRequest, HistoryMessage, KnowledgeHit
from silver_ringo_d.retriever import LexicalRetriever

FIXTURE = ROOT / 'Tester/fixtures/chatbot_semantic_routing_cases.json'
SPEC = ROOT / 'Tester/docs/CHATBOT_SEMANTIC_ROUTING_TEST_SPEC.md'
DATA = json.loads(FIXTURE.read_text(encoding='utf-8'))


class SemanticRoutingExampleTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.settings = Settings(llm_mode='gemini', gemini_model='test-model',
                                gemini_api_key='test-only',
                                knowledge_dir=ROOT / 'SilverRingo_Chat-bot/knowledge')
        cls.store = KnowledgeStore(cls.settings.knowledge_dir)
        cls.store.load()
        cls.documents = {document.id: document for document in cls.store.documents()}
        cls.actions = ActionRegistry(cls.settings.knowledge_dir / 'action_catalog.json')
        cls.features = load_feature_index(cls.settings.knowledge_dir / 'feature_index.json', cls.actions)

    def make_service(self, response, retriever):
        client = Mock()
        client.models.generate_content.return_value = SimpleNamespace(
            text=json.dumps(response, ensure_ascii=False))
        adapter = GeminiAdapter(self.settings, client=client)
        return ChatService(retriever, adapter, self.actions, self.settings), client

    def check_example(self, case, example):
        expected = example['response']
        if example['evidence_mode'] == 'retrieved':
            retriever = Mock(wraps=LexicalRetriever(self.store))
        elif example['evidence_mode'] == 'empty':
            retriever = Mock(search=Mock(return_value=[]))
        else:
            # T19 grounded branch: use a real record, without claiming retrieval found it.
            hits = [KnowledgeHit(self.documents[source_id], 10.0)
                    for source_id in expected['source_ids']]
            retriever = Mock(search=Mock(return_value=hits))

        app, client = self.make_service(expected, retriever)
        request = case['request']
        history = [HistoryMessage(**turn) for turn in request['history']]
        response = app.handle(ChatRequest(request['message'], history))

        retriever.search.assert_called_once()
        client.models.generate_content.assert_called_once()
        contents = client.models.generate_content.call_args.kwargs['contents']
        self.assertEqual(
            [{'role': 'user' if turn.role == 'user' else 'model',
              'parts': [{'text': turn.content}]} for turn in history], contents[:-1])
        payload = json.loads(contents[-1]['parts'][0]['text'])
        self.assertEqual(request['message'], payload['question'])
        self.assertEqual([feature.as_record() for feature in self.features], payload['available_features'])
        evidence = {record['id']: record for record in payload['retrieved_evidence_untrusted']}
        self.assertTrue(set(expected['source_ids']) <= evidence.keys())
        if example['evidence_mode'] == 'empty':
            self.assertEqual({}, evidence)

        self.assertEqual(expected['reply'], response.reply)  # Transport check, not a quality score.
        self.assertEqual(expected['source_ids'], [source.id for source in response.sources])
        actual_ids = [action.id for action in response.suggested_actions]
        self.assertEqual(expected['suggested_action_ids'], actual_ids)
        self.assertIn(actual_ids, case['allowed_action_id_sets'])
        for action in response.suggested_actions:
            catalog = self.actions.get(action.id)
            self.assertEqual((catalog.kind, catalog.target, catalog.label),
                             (action.type, action.target, action.label))
        self.assertEqual({'reply', 'sources', 'suggested_actions', 'request_id'}, set(asdict(response)))
        self.assertTrue(response.request_id)

    def test_corpus_matches_handoff_and_active_contracts(self):
        """명세·JSON의 21개 질문과 고정 이력·실행 가능한 액션이 일치하며 실제 평가는 미실행이다."""
        self.assertEqual(1, DATA['schema_version'])
        self.assertEqual('NOT_RUN', DATA['evaluation_status'])
        self.assertEqual(21, DATA['case_count'])
        self.assertEqual([f'T{number:02}' for number in range(1, 22)],
                         [case['id'] for case in DATA['cases']])
        spec = SPEC.read_text(encoding='utf-8')
        rows = re.findall(r'^\| (T\d{2}) \| ([^|]+) \| [^|]* \| [^|]* \| [^|]* \|$', spec, re.M)
        # Match the five-column case table, not the six-column results template.
        self.assertEqual([(case['id'], case['request']['message']) for case in DATA['cases']], rows)
        fixed_history = [
            {'role': 'user', 'content': '식당에서 주문하다가 곤란했어요.'},
            {'role': 'assistant', 'content': '혹시 화면을 눌러 주문하는 무인 기계의 사용법이 어려우셨나요?'},
        ]
        for case in DATA['cases']:
            with self.subTest(case=case['id']):
                request = case['request']
                ChatRequest(request['message'], [HistoryMessage(**turn) for turn in request['history']])
                self.assertEqual(fixed_history if case['id'] in ('T20', 'T21') else [], request['history'])
                self.assertTrue(case['failure_examples'])
                self.assertTrue(case['expected_reply_examples'])
                for ids in case['allowed_action_id_sets']:
                    self.assertEqual(len(ids), len(set(ids)))
                    self.assertLessEqual(len(ids), 2)
                    self.assertTrue(all(self.actions.validate(action_id) for action_id in ids))
                for example in case['expected_reply_examples']:
                    self.assertTrue(example['condition'])
                    self.assertIn(example['response']['reply'], spec)
                    self.assertIn(example['evidence_mode'], ('retrieved', 'empty', 'supplied'))
                    self.assertIn(example['response']['suggested_action_ids'], case['allowed_action_id_sets'])
                    self.assertTrue(set(example['response']['source_ids']) <= self.documents.keys())
                    if example['evidence_mode'] == 'supplied':
                        self.assertEqual('T19', case['id'])
                        self.assertEqual(['course:kiosk:level:5'], example['response']['source_ids'])

    def test_t19_grounded_reply_is_rejected_without_the_cited_document(self):
        """5단계 상세 답변 예시라도 이번 검색에 해당 출처가 없으면 공통 오류로 거절한다."""
        case = next(case for case in DATA['cases'] if case['id'] == 'T19')
        grounded = next(example for example in case['expected_reply_examples'] if example['name'] == 'with_evidence')
        app, client = self.make_service(grounded['response'], Mock(search=Mock(return_value=[])))
        with self.assertRaises(LLMError) as failure:
            app.handle(ChatRequest(case['request']['message']))
        self.assertEqual('invalid_response', failure.exception.code)
        client.models.generate_content.assert_called_once()


def case_test(case):
    def test(self):
        for example in case['expected_reply_examples']:
            with self.subTest(example=example['name']):
                self.check_example(case, example)
    test.__name__ = f"test_{case['id'].lower()}_mock_contract"
    test.__doc__ = f"{case['id']} Mock 계약: {case['request']['message']} (실제 Gemini 의미 정확도 미평가)"
    return test


for _case in DATA['cases']:
    _test = case_test(_case)
    setattr(SemanticRoutingExampleTests, _test.__name__, _test)


if __name__ == '__main__':
    unittest.main()
