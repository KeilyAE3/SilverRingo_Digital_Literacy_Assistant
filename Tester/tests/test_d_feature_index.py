import json
import sys
from pathlib import Path
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'silver-ringo-d' / 'src'))

from silver_ringo_d.action_registry import ActionRegistry
from silver_ringo_d.feature_index import FeatureIndexError, load_feature_index, serialize_features


ACTIVE_ACTIONS = [
    {'id': 'open_kiosk_course', 'kind': 'navigate', 'target': 'learning.kiosk',
     'label': '키오스크 배우기', 'enabled': True, 'status': 'integrated'},
    {'id': 'open_guide_home', 'kind': 'navigate', 'target': 'guides.home',
     'label': '가이드 열기', 'enabled': True, 'status': 'integrated'},
]


def feature(action_id='open_kiosk_course'):
    return {
        'id': 'kiosk_learning',
        'name': '키오스크 배우기',
        'description': '무인 주문 및 결제 기기 사용법을 연습하는 기능',
        'recommend_when': '무인 주문 기기 조작이나 결제가 어렵고 사용법을 배우려는 경우',
        'exclude_when': '음식 추천, 가격 문의 또는 실제 주문 대행을 원하는 경우',
        'action_id': action_id,
    }


class FeatureIndexTests(unittest.TestCase):
    def load_payload(self, payload, actions=None):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / 'feature_index.json'
            path.write_text(json.dumps(payload, ensure_ascii=False), encoding='utf-8')
            return load_feature_index(path, ActionRegistry(ACTIVE_ACTIONS if actions is None else actions))

    def test_feature_must_reference_an_active_catalog_action(self):
        features = self.load_payload({'schema_version': 1, 'features': [feature()]})
        self.assertEqual('open_kiosk_course', features[0].action_id)
        self.assertIn('키오스크 배우기', serialize_features(features))

        with self.assertRaises(FeatureIndexError):
            self.load_payload({'schema_version': 1, 'features': [feature('unknown_action')]})

    def test_runtime_feature_index_matches_active_catalog(self):
        features = load_feature_index(
            ROOT / 'silver-ringo-d' / 'knowledge' / 'feature_index.json',
            ActionRegistry(ROOT / 'silver-ringo-d' / 'knowledge' / 'action_catalog.json'),
        )

        self.assertEqual({'open_kiosk_course', 'open_guide_home'},
                         {item.action_id for item in features})

    def test_duplicate_actions_and_malformed_records_are_rejected(self):
        second = feature('open_guide_home')
        with self.assertRaises(FeatureIndexError):
            self.load_payload({'schema_version': 1, 'features': [feature(), second]})
        with self.assertRaises(FeatureIndexError):
            self.load_payload({'schema_version': 1, 'features': [dict(feature(), extra='no')]})

    def test_inactive_catalog_action_cannot_be_indexed(self):
        inactive = [dict(ACTIVE_ACTIONS[0], enabled=False, status='unintegrated')]
        with self.assertRaises(FeatureIndexError):
            self.load_payload({'schema_version': 1, 'features': [feature()]}, inactive)


if __name__ == '__main__':
    unittest.main()