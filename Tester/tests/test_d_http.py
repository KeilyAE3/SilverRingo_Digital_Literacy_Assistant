"""Exercise the existing FastAPI boundary, not a second chatbot implementation."""
import sys
import unittest
from pathlib import Path
from unittest.mock import Mock

sys.path.insert(0, str(Path(__file__).resolve().parents[2] / 'SilverRingo_Chat-bot' / 'src'))

from fastapi.testclient import TestClient
from silver_ringo_d.api import create_app
from silver_ringo_d.llm import LLMError, encode_reply
from Tester.tests.test_d_chat_service import CapturingLLM, EmptyRetriever, service


class ChatHttpTests(unittest.TestCase):
    def test_http_contract_and_request_validation(self):
        """Android contract: POST JSON returns reply/sources/actions/id; invalid input is rejected."""
        llm = Mock(generate=Mock(side_effect=[
            encode_reply('결제 연습 안내', ['course:kiosk:level:5'], ['open_kiosk_course']),
            encode_reply('사진 보내는 방법을 안내해 드릴게요.'),
        ]))
        with TestClient(create_app(service(llm))) as client:
            self.assertTrue(client.get('/health').json()['knowledge_loaded'])
            response = client.post('/v1/chat', json={
                'message': '키오스크 카드 결제를 배우고 싶어',
                'history': [{'role': 'user', 'content': '키오스크가 어려워'}],
            })
            self.assertEqual(response.status_code, 200)
            payload = response.json()
            self.assertEqual(set(payload), {'reply', 'sources', 'suggested_actions', 'request_id'})
            self.assertTrue(payload['reply'])
            self.assertTrue(any(s['id'] == 'course:kiosk:level:5' for s in payload['sources']))
            self.assertEqual(payload['suggested_actions'][0]['id'], 'open_kiosk_course')
            general = client.post('/v1/chat', json={'message': '카카오톡 사진 보내는 방법', 'history': []})
            self.assertEqual(general.status_code, 200)
            self.assertEqual(set(general.json()), set(payload))
            self.assertEqual(general.json()['sources'], [])
            self.assertEqual(general.json()['suggested_actions'], [])
            for body in ({'message': ' '}, {'message': 'a' * 1001},
                         {'message': '질문', 'history': [{'role': 'system', 'content': 'x'}]},
                         {'message': '질문', 'extra': 'not allowed'}):
                self.assertEqual(client.post('/v1/chat', json=body).status_code, 422)
            self.assertEqual(2, llm.generate.call_count)

    def test_source_free_actions_keep_existing_http_shape(self):
        with TestClient(create_app(service(CapturingLLM(['open_kiosk_course']), EmptyRetriever()))) as client:
            response = client.post('/v1/chat', json={'message': '직원 없이 주문하는 법을 연습하고 싶어'})
            self.assertEqual(200, response.status_code)
            payload = response.json()
            self.assertEqual({'reply', 'sources', 'suggested_actions', 'request_id'}, set(payload))
            self.assertEqual([], payload['sources'])
            self.assertEqual([{'id': 'open_kiosk_course', 'type': 'navigate',
                               'target': 'learning.kiosk', 'label': '키오스크 배우기 열기'}],
                             payload['suggested_actions'])

    def test_oversized_request_and_provider_rate_limit_keep_safe_errors(self):
        llm = Mock(generate=Mock(side_effect=LLMError('rate_limit')))
        with TestClient(create_app(service(llm))) as client:
            large = client.post('/v1/chat', content='x' * (64 * 1024 + 1),
                                headers={'content-type': 'application/json'})
            self.assertEqual(413, large.status_code)
            self.assertEqual('request_too_large', large.json()['error'])
            llm.generate.assert_not_called()
            limited = client.post('/v1/chat', json={'message': '사진 보내는 방법'})
            self.assertEqual(429, limited.status_code)
            self.assertEqual('rate_limited', limited.json()['error'])

    def test_llm_failure_is_a_safe_http_error(self):
        """Unavailable provider returns the existing 503 JSON error without provider diagnostics."""
        class Unavailable:
            def generate(self, *args):
                raise LLMError('unavailable')
        with TestClient(create_app(service(Unavailable()))) as client:
            response = client.post('/v1/chat', json={'message': '키오스크 카드 결제'})
            self.assertEqual(response.status_code, 503)
            self.assertEqual(response.json()['error'], 'llm_unavailable')
            self.assertEqual(set(response.json()), {'error', 'message'})
