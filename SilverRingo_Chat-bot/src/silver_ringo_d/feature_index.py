"""Curated capability summaries used for semantic feature routing."""
from dataclasses import asdict, dataclass
import json
from pathlib import Path
import re

from .action_registry import ActionRegistry


class FeatureIndexError(ValueError):
    """The feature index is malformed or references an inactive action."""


@dataclass(frozen=True)
class Feature:
    id: str
    name: str
    description: str
    recommend_when: str
    exclude_when: str
    action_id: str

    def as_record(self):
        return asdict(self)


_ID = re.compile(r'^[a-z][a-z0-9_-]*$')
_FIELDS = {'id', 'name', 'description', 'recommend_when', 'exclude_when', 'action_id'}
MAX_FEATURE_INDEX_CHARS = 8000


def load_feature_index(path: str | Path, actions: ActionRegistry) -> tuple[Feature, ...]:
    def unique_pairs(pairs):
        result = {}
        for key, value in pairs:
            if key in result:
                raise ValueError('duplicate JSON key')
            result[key] = value
        return result

    try:
        raw = Path(path).read_text(encoding='utf-8-sig')
        if len(raw) > MAX_FEATURE_INDEX_CHARS:
            raise ValueError('feature index is too large')
        payload = json.loads(raw, object_pairs_hook=unique_pairs)
    except (OSError, UnicodeError, ValueError):
        raise FeatureIndexError('Cannot read valid feature index') from None
    if (not isinstance(payload, dict) or set(payload) != {'schema_version', 'features'}
            or type(payload['schema_version']) is not int or payload['schema_version'] != 1
            or not isinstance(payload['features'], list) or len(payload['features']) > 32):
        raise FeatureIndexError('Invalid feature index schema')

    features = []
    seen_ids = set()
    seen_actions = set()
    for record in payload['features']:
        if not isinstance(record, dict) or set(record) != _FIELDS:
            raise FeatureIndexError('Invalid feature record')
        if any(not isinstance(record[field], str) or not record[field].strip()
               for field in _FIELDS):
            raise FeatureIndexError('Feature fields must be nonblank strings')
        if not _ID.fullmatch(record['id']) or not _ID.fullmatch(record['action_id']):
            raise FeatureIndexError('Invalid feature or action identifier')
        if record['id'] in seen_ids or record['action_id'] in seen_actions:
            raise FeatureIndexError('Duplicate feature or action reference')
        if actions.get(record['action_id']) is None:
            raise FeatureIndexError('Feature references an inactive or unknown action')
        seen_ids.add(record['id'])
        seen_actions.add(record['action_id'])
        features.append(Feature(**record))
    if seen_actions != actions.active_action_ids():
        raise FeatureIndexError('Feature index must cover every active catalog action')
    return tuple(features)


def serialize_features(features: tuple[Feature, ...]) -> str:
    if not isinstance(features, tuple) or any(not isinstance(feature, Feature) for feature in features):
        raise TypeError('features must be a tuple of Feature records')
    raw = json.dumps([feature.as_record() for feature in features], ensure_ascii=False)
    if len(raw) > MAX_FEATURE_INDEX_CHARS:
        raise ValueError('feature index exceeds its size limit')
    return raw


def parse_feature_records(raw: str) -> list[dict]:
    def unique_pairs(pairs):
        result = {}
        for key, value in pairs:
            if key in result:
                raise ValueError('duplicate JSON key')
            result[key] = value
        return result

    if not isinstance(raw, str) or len(raw) > MAX_FEATURE_INDEX_CHARS:
        raise ValueError('feature index exceeds its size limit or has invalid type')
    try:
        records = json.loads(raw, object_pairs_hook=unique_pairs)
    except (TypeError, ValueError):
        raise ValueError('Invalid feature index JSON') from None
    if not isinstance(records, list) or len(records) > 32:
        raise ValueError('Invalid feature index records')
    seen_ids = set()
    seen_actions = set()
    for record in records:
        if not isinstance(record, dict) or set(record) != _FIELDS:
            raise ValueError('Invalid feature index record')
        if any(not isinstance(record[field], str) or not record[field].strip()
               for field in _FIELDS):
            raise ValueError('Invalid feature index fields')
        if not _ID.fullmatch(record['id']) or not _ID.fullmatch(record['action_id']):
            raise ValueError('Invalid feature or action identifier')
        if record['id'] in seen_ids or record['action_id'] in seen_actions:
            raise ValueError('Duplicate feature or action reference')
        seen_ids.add(record['id'])
        seen_actions.add(record['action_id'])
    return records
