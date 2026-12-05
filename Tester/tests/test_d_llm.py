import json
import sys
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'silver-ringo-d' / 'src'))

from silver_ringo_d.llm import FakeLLM, LLMError, encode_reply, prepare_request, validate_response


FEATURES = [{
    'id': 'kiosk_learning',
    'name': '키오스크 배우기',
    'description': '무인 주문 기기 사용법 연습',
    'recommend_when': '주문 기기 사용법이 어려운 경우',
    'exclude_when': '음식 추천을 원하는 경우',
    'action_id': 'open_kiosk_course',
}]
FEATURE_JSON = json.dumps(FEATURES, ensure_ascii=False)


class LLMContractTests(unittest.TestCase):
    def test_feature_index_and_retrieved_evidence_are_separate(self):
        request = prepare_request(
            '직원 없이 주문하는 방법이 어려워', '[]', [], feature_index=FEATURE_JSON)

        self.assertIsNone(request.fallback)
        payload = json.loads(request.contents[-1]['parts'][0]['text'])
        self.assertEqual(FEATURES, payload['available_features'])
        self.assertEqual([], payload['retrieved_evidence_untrusted'])

    def test_structured_response_requires_citations_and_action_ids(self):
        accepted = encode_reply('연습할 수 있어요.', (), ('open_kiosk_course',))
        self.assertEqual(accepted, validate_response(accepted, [], FEATURES))

        with self.assertRaises(LLMError):
            validate_response(json.dumps({'reply': '안내', 'source_ids': []}), [], FEATURES)
        with self.assertRaises(LLMError):
            validate_response(encode_reply('안내', ('unknown_source',), ()), [], FEATURES)
        with self.assertRaises(LLMError):
            validate_response(encode_reply('안내', (), (None,)), [], FEATURES)

    def test_fake_llm_keeps_network_free_no_evidence_behavior(self):
        response = json.loads(FakeLLM().generate(
            '일반 질문', '[]', [], feature_index=FEATURE_JSON))

        self.assertIn('확인된 정보로는 지원 여부를 알 수 없어요', response['reply'])
        self.assertEqual([], response['suggested_action_ids'])


if __name__ == '__main__':
    unittest.main()