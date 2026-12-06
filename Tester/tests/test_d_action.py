import sys
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'SilverRingo_Chat-bot' / 'src'))

from silver_ringo_d.action_registry import ActionRegistry


class DActionTests(unittest.TestCase):
    def test_unknown_and_disabled_actions_are_blocked(self):
        """D-QA-04: 미등록·비활성 액션은 바로가기 실행 후보가 될 수 없다."""
        registry = ActionRegistry(ROOT / 'SilverRingo_Chat-bot' / 'knowledge' / 'action_catalog.json')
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

    def test_known_id_cannot_authorize_a_forged_destination_or_type(self):
        action = {'id': 'open_kiosk_course', 'kind': 'navigate', 'target': 'learning.kiosk',
                  'label': '학습 열기', 'enabled': True, 'status': 'integrated'}
        for changed in ({'target': 'https://example.invalid'}, {'target': 'guides.home'},
                        {'kind': 'execute'}, {'enabled': False}, {'status': 'unintegrated'}):
            with self.subTest(changed=changed):
                registry = ActionRegistry([dict(action, **changed)])
                self.assertFalse(registry.validate('open_kiosk_course'))
                self.assertEqual([], registry.resolve_suggestions(['open_kiosk_course']))

    def test_only_indexed_actions_can_be_returned(self):
        registry = ActionRegistry()
        suggestions = registry.resolve_suggestions(
            ['open_guide_home', 'open_kiosk_course'], allowed_action_ids={'open_kiosk_course'})
        self.assertEqual(['open_kiosk_course'], [action.id for action in suggestions])


if __name__ == '__main__':
    unittest.main()
