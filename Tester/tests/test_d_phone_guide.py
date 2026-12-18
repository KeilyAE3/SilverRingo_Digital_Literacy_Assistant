"""신규 전화/기본앱 가이드의 검색·지원 범위·액션 계약만 확인한다."""
from pathlib import Path
import json
import sys
import unittest

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'SilverRingo_Chat-bot/src'))
from silver_ringo_d.knowledge_store import KnowledgeStore
from silver_ringo_d.retriever import LexicalRetriever
from silver_ringo_d.feature_index import load_feature_index
from silver_ringo_d.action_registry import ActionRegistry


class PhoneGuideKnowledgeTests(unittest.TestCase):
    def test_phone_keywords_find_the_actual_supported_app(self):
        """전화·부재중·스피커·음소거 질의는 삼성 전화 전용 문서에 연결된다."""
        store = KnowledgeStore(ROOT / 'SilverRingo_Chat-bot/knowledge')
        store.load()
        retriever = LexicalRetriever(store)
        for query in ('전화 앱 키패드', '부재중 전화 뜻', '통화 스피커 음소거'):
            with self.subTest(query=query):
                hits = retriever.search(query, top_k=4)
                self.assertIn('app:phone_overlay', [hit.document.id for hit in hits])

    def test_common_settings_scope_and_shared_guide_route_are_explicit(self):
        """화면 설명은 인식 한계를 밝히고, 병원 접수와 구분된 전용 경로를 사용한다."""
        directory = ROOT / 'SilverRingo_Chat-bot/knowledge'
        entries = json.loads((directory / 'app_info.json').read_text(encoding='utf-8'))['entries']
        common = next(item for item in entries if item['id'] == 'app:common_overlay')
        self.assertIn('모든 화면을 인식하지는 못하며', common['content'])
        self.assertIn('보안·인증 화면은 제외', common['content'])
        phone = next(item for item in entries if item['id'] == 'app:phone_overlay')
        for item in (common, phone):
            self.assertEqual(['open_screen_help'], item['related_action_ids'])
        registry = ActionRegistry(directory / 'action_catalog.json')
        features = load_feature_index(directory / 'feature_index.json', registry)
        guide = next(item for item in features if item.action_id == 'open_screen_help')
        for app in ('설정', '전화', '메시지'):
            self.assertIn(app, guide.description)
        self.assertEqual('다른 앱 화면 설명받기', registry.get('open_screen_help').label)
        self.assertEqual('생활 가이드 열기', registry.get('open_guide_home').label)
