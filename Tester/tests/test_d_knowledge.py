import sys
from pathlib import Path
import unittest
from Tester.tests.chat_contract import ACTIVE, INACTIVE

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'SilverRingo_Chat-bot' / 'src'))

from silver_ringo_d.action_registry import ActionRegistry
from silver_ringo_d.knowledge_store import KnowledgeStore


class DKnowledgeTests(unittest.TestCase):
    def test_kiosk_snapshot_matches_current_five_level_course(self):
        """키오스크 개편: RAG도 코스 4의 5레벨과 결제 단계 4를 설명한다."""
        import json
        source = json.loads((ROOT / 'silver-ringo-c/web/content.json').read_text(encoding='utf-8'))
        knowledge = json.loads((ROOT / 'SilverRingo_Chat-bot/knowledge/learning_courses.json').read_text(encoding='utf-8'))['courses'][0]
        self.assertEqual(knowledge['courseVersion'], source['courseVersion'])
        self.assertEqual([level['title'] for level in knowledge['levels']], [level['title'] for level in source['levels']])
        self.assertEqual(knowledge['levels'][3]['start'], 'cart')
        self.assertEqual(knowledge['levels'][3]['end'], 'receipt')

    @classmethod
    def setUpClass(cls):
        cls.knowledge_dir = ROOT / 'SilverRingo_Chat-bot' / 'knowledge'
        cls.store = KnowledgeStore(cls.knowledge_dir)
        cls.store.load()

    def test_json_resources_load_as_complete_snapshot(self):
        """D-QA-06: 지식 스냅샷과 별도 Feature Index 파일이 통합 경로에 존재한다."""
        self.assertGreater(len(self.store.documents()), 0)
        actions = self.store.actions()
        self.assertCountEqual(ACTIVE, [a['id'] for a in actions if a['enabled']])
        self.assertCountEqual(INACTIVE, [a['id'] for a in actions if not a['enabled']])
        for name in ('app_info.json', 'learning_courses.json',
                     'assistant_guides.json', 'action_catalog.json', 'feature_index.json'):
            self.assertTrue((self.knowledge_dir / name).is_file())

    def test_example_knowledge_is_not_runtime_knowledge(self):
        """M07 더미 자료는 별도 example 경로에 있고 기본 런타임 자료 수에 영향을 주지 않는다."""
        example = ROOT / 'Tester' / 'example' / 'knowledge' / 'm07_examples.json'
        self.assertTrue(example.is_file())
        self.assertNotEqual(example.parent, self.knowledge_dir)
        self.assertNotIn('example:course:payment',
                         {document.id for document in self.store.documents()})

    def test_only_main_integrated_routes_are_enabled(self):
        """D-QA-06: main에서 통합된 route만 런타임 액션으로 허용한다."""
        registry = ActionRegistry(self.knowledge_dir / 'action_catalog.json')
        self.assertEqual('learning.kiosk', registry.get('open_kiosk_course').target)
        self.assertEqual('guides.home', registry.get('open_guide_home').target)
        self.assertTrue(all(registry.get(action_id) is None
                            for action_id in ('open_learning_home', 'start_ddocdoc_companion')))
    def test_only_verified_screen_entries_are_enabled(self):
        """D-QA-06: 통합된 두 화면만 열며 서비스 자동 시작과 중복 학습 진입은 비활성이다."""
        registry = ActionRegistry(self.knowledge_dir / 'action_catalog.json')
        self.assertIsNotNone(registry.get('open_kiosk_course'))
        self.assertIsNotNone(registry.get('open_guide_home'))
        self.assertIsNone(registry.get('open_learning_home'))
        self.assertIsNone(registry.get('start_ddocdoc_companion'))


if __name__ == '__main__':
    unittest.main()
