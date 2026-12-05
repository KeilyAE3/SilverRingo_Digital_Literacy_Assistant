import sys
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'silver-ringo-d' / 'src'))

from silver_ringo_d.action_registry import ActionRegistry
from silver_ringo_d.knowledge_store import KnowledgeStore


class DKnowledgeTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.knowledge_dir = ROOT / 'silver-ringo-d' / 'knowledge'
        cls.store = KnowledgeStore(cls.knowledge_dir)
        cls.store.load()

    def test_json_resources_load_as_complete_snapshot(self):
        """D-QA-06: 네 개 JSON 자료가 손상 없이 하나의 검증된 스냅샷으로 적재된다."""
        self.assertGreater(len(self.store.documents()), 0)
        self.assertEqual(len(self.store.actions()), 4)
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


if __name__ == '__main__':
    unittest.main()
