import sys
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'silver-ringo-d' / 'src'))

from silver_ringo_d.action_registry import ActionRegistry


class DActionTests(unittest.TestCase):
    def test_unknown_and_disabled_actions_are_blocked(self):
        """D-QA-04: 활성 통합 액션만 허용하고 미등록·비활성 액션은 차단한다."""
        registry = ActionRegistry(ROOT / 'silver-ringo-d' / 'knowledge' / 'action_catalog.json')
        self.assertFalse(registry.validate('unknown_action'))
        self.assertTrue(registry.validate('open_kiosk_course'))
        self.assertFalse(registry.validate('start_ddocdoc_companion'))
        self.assertFalse(registry.validate('open_kiosk_course', {'level': 5}))

    def test_llm_action_ids_resolve_only_exact_active_routes(self):
        registry = ActionRegistry([
            {'id': 'open_kiosk_course', 'kind': 'navigate', 'target': 'learning.kiosk',
             'label': '키오스크 배우기', 'enabled': True, 'status': 'integrated'},
            {'id': 'open_guide_home', 'kind': 'navigate', 'target': 'guides.home',
             'label': '가이드 열기', 'enabled': True, 'status': 'integrated'},
            {'id': 'disabled_action', 'kind': 'navigate', 'target': 'learning.home',
             'label': '비활성', 'enabled': False, 'status': 'unintegrated'},
            {'id': 'open_kiosk_course_typo', 'kind': 'navigate', 'target': 'learning.other',
             'label': '잘못된 경로', 'enabled': True, 'status': 'integrated'},
        ])

        suggestions = registry.resolve_suggestions([
            'open_kiosk_course', 'unknown_action', 'open_kiosk_course',
            'disabled_action', 'open_guide_home', 'open_kiosk_course_typo',
        ])

        self.assertEqual(
            [('open_kiosk_course', 'learning.kiosk'), ('open_guide_home', 'guides.home')],
            [(suggestion.id, suggestion.target) for suggestion in suggestions],
        )

    def test_llm_action_suggestions_are_capped(self):
        registry = ActionRegistry([
            {'id': 'open_kiosk_course', 'kind': 'navigate', 'target': 'learning.kiosk',
             'label': '키오스크 배우기', 'enabled': True, 'status': 'integrated'},
            {'id': 'open_guide_home', 'kind': 'navigate', 'target': 'guides.home',
             'label': '가이드 열기', 'enabled': True, 'status': 'integrated'},
        ])

        self.assertEqual(1, len(registry.resolve_suggestions(
            ['open_kiosk_course', 'open_guide_home'], limit=1)))
        self.assertEqual([], registry.resolve_suggestions(['open_kiosk_course'], limit=0))


if __name__ == '__main__':
    unittest.main()
