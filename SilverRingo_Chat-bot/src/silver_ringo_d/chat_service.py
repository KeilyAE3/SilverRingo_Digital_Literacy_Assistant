"""Pure orchestration of retrieval, response generation and action suggestions."""
import re
from uuid import uuid4

from .action_registry import ActionRegistry
from .feature_index import load_feature_index, serialize_features
from .llm import LLMClient, decode_object, parse_context, serialize_context, validate_response
from .models import ChatRequest, ChatResponse, ResponseSource
from .normalizer import normalize


_PLAN_TERMS = ('앞으로', '향후', '예정', '계획', '구상', '추가될', '지원할 예정')

# Only short referential questions borrow the nearest substantive user topic.
_FOLLOWUP = re.compile(r'^(?:(?:그)?다음(?:에는|은|에|엔)?(?:\s*어떻게\s*해)?|그럼(?:\s*어떻게\s*해)?|그건\s*어떻게\s*해|(?:더\s*)?자세히(?:\s*알려줘)?|다시(?:\s*설명해줘)?|다른\s*방법은?)$')


def retrieval_query(request):
    current = normalize(request.message)
    if len(current) <= 40 and _FOLLOWUP.match(current):
        for turn in reversed(request.history):
            if turn.role == 'user' and not _FOLLOWUP.match(normalize(turn.content)):
                return turn.content
    return request.message


class ChatService:
    def __init__(self, retriever, llm_client: LLMClient,
                 action_registry: ActionRegistry, settings):
        if not hasattr(retriever, 'search'):
            raise TypeError('retriever must provide search')
        if not hasattr(llm_client, 'generate'):
            raise TypeError('llm_client must provide generate')
        if not isinstance(action_registry, ActionRegistry):
            raise TypeError('action_registry must be an ActionRegistry')
        if not hasattr(settings, 'top_k'):
            raise TypeError('settings must provide top_k')
        self._retriever = retriever
        self._llm = llm_client
        self._actions = action_registry
        self._settings = settings
        self._features = load_feature_index(settings.knowledge_dir / 'feature_index.json', action_registry)
        self._feature_payload = serialize_features(self._features)

    def handle(self, request: ChatRequest) -> ChatResponse:
        if not isinstance(request, ChatRequest):
            raise TypeError('request must be a ChatRequest')
        query = retrieval_query(request)
        include_ideas = any(term in query.casefold() for term in _PLAN_TERMS)
        hits = self._retriever.search(query, top_k=self._settings.top_k,
                                      include_ideas=include_ideas)
        if not isinstance(hits, list):
            raise ValueError('retriever must return a list')
        request_id = 'local-' + uuid4().hex
        context = serialize_context(hits)
        raw = self._llm.generate(request.message, context, request.history,
                                 self._feature_payload)
        # Enforce the same contract for injected clients as for GeminiAdapter.
        payload = decode_object(validate_response(
            raw, parse_context(context), [feature.as_record() for feature in self._features]))
        source_by_id = {hit.document.id: hit.document for hit in hits}
        source_ids = payload['source_ids']
        action_ids = payload['suggested_action_ids']
        sources = [ResponseSource(source_id, source_by_id[source_id].category,
                                  source_by_id[source_id].status)
                   for source_id in source_ids]
        allowed_action_ids = frozenset(feature.action_id for feature in self._features)
        suggestions = self._actions.resolve_suggestions(
            action_ids, allowed_action_ids=allowed_action_ids)
        return ChatResponse(payload['reply'], sources, suggestions, request_id)
