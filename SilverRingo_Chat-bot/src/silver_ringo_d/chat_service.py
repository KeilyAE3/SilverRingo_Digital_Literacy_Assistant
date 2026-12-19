"""Pure orchestration of retrieval, response generation and action suggestions."""
import re
from uuid import uuid4

from .action_registry import ActionRegistry
from .feature_index import load_feature_index, serialize_features
from .llm import SENSITIVE, LLMClient, decode_object, parse_context, serialize_context, validate_response
from .models import ChatRequest, ChatResponse, ResponseSource
from .normalizer import normalize


_PLAN_TERMS = ('앞으로', '향후', '예정', '계획', '구상', '추가될', '지원할 예정')

# Only short referential questions borrow the nearest substantive user topic.
_FOLLOWUP = re.compile(r'^(?:(?:그)?다음(?:에는|은|에|엔)?(?:\s*어떻게\s*해)?|그럼(?:\s*어떻게\s*해)?|그건\s*어떻게\s*해|(?:더\s*)?자세히(?:\s*알려줘)?|다시(?:\s*설명해줘)?|다른\s*방법은?)$')


# Only unqualified complaints need a fixed clarification. Specific symptoms
# and answers to a previous question keep the normal six-turn model context.
_CLARIFY = (
    (r'(?:화면이?)?(?:너무)?(?:안보여|안보이네|보이지않아|보기힘들어)', '글씨가 작은가요, 버튼이 작은가요, 아니면 화면이 어두운가요?'),
    (r'(?:소리[가를]?(?:잘)?(?:안들려|안나|작아|안들리네)|안들려|안들리네)', '전화가 올 때 벨소리인가요, 통화 상대 목소리인가요, 아니면 동영상 소리인가요?'),
    (r'(?:(?:휴대폰|핸드폰|폰)이?)?(?:자꾸|계속)?꺼져', '화면만 어두워지나요, 아니면 휴대폰 전원이 꺼지나요?'),
    (r'인터넷[이가]?(?:안돼|안되네|안터져)', '와이파이에 처음 연결하시나요, 아니면 연결은 됐는데 인터넷이 안 되나요?'),
    (r'사진(?:을|좀)?(?:보내고싶어|보내려면|보내는법|보내야해|어떻게보내|보내는법알려줘)', '문자로 보내실 건가요, 카카오톡으로 보내실 건가요?'),
    (r'(?:카톡|카카오톡)이?(?:안돼|안되네|안열려)', '앱이 없나요, 업데이트하라고 나오나요, 아니면 눌러도 열리지 않나요?'),
    (r'병원(?:에|을)?(?:가고싶어|가야해|가려고|가야겠어)', '가까운 병원을 찾으세요, 아니면 진료 접수를 도와드릴까요?'),
)


def clarification(request):
    text = normalize(request.message).replace(' ', '')
    if request.history and request.history[-1].role == 'assistant':
        if request.history[-1].content.rstrip().endswith(('?', '？')):
            return None
    if len(request.history) >= 2 and re.search(r'사진.*보내', text):
        prior = request.history[-2]
        if prior.role == 'user' and re.search('카카오톡|카톡|문자로', prior.content):
            return None
    for pattern, prompt in _CLARIFY:
        if re.fullmatch(r'(?:저기|좀)?(?:잘)?(?:' + pattern + r')(?:요|서요)?', text):
            return prompt
    return None


def appropriate_actions(request, reply, ids):
    text = normalize(request.message).replace(' ', '')
    if reply.rstrip().endswith(('?', '？')) or re.search(r'필요없|하지마|원하지않|그만할', text):
        return []
    if re.search(r'통화중|상대방?목소리|영상소리|동영상소리|유튜브소리', text):
        ids = [key for key in ids if key != 'guide_sound']
    if re.search(r'전원|재부팅', text):
        ids = [key for key in ids if key != 'guide_timeout']
    # A visible label can be explained, but screen help cannot install or update an app.
    label_question = re.search(r'뜻|의미|뭐|무엇|뭔|설명|짚어|어떤버튼', text)
    task = re.search(r'(설치|업데이트)(를)?(해|하|좀|방법|어떻게)|어떻게(설치|업데이트)|어디|뭐(를)?눌', text)
    if re.search(r'구독|결제|돈나가|지워줘', text) or (
            re.search(r'설치|업데이트', text) and (not label_question or task)):
        ids = [key for key in ids if key != 'open_screen_help']
    if re.search(r'보내줘|전화해줘|틀어줘|찍어줘|예약해줘|방금찍은사진어디|주문취소|사진.{0,6}보내고싶어', text) and not re.search(r'연습|배우|실습', text):
        return []
    return ids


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
        prompt = clarification(request)
        if prompt and not any(SENSITIVE.search(t.content) for t in request.history):
            return ChatResponse(prompt, [], [], 'local-' + uuid4().hex)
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
        action_ids = appropriate_actions(request, payload['reply'], payload['suggested_action_ids'])
        sources = [ResponseSource(source_id, source_by_id[source_id].category,
                                  source_by_id[source_id].status)
                   for source_id in source_ids]
        allowed_action_ids = frozenset(feature.action_id for feature in self._features)
        suggestions = self._actions.resolve_suggestions(
            action_ids, allowed_action_ids=allowed_action_ids)
        return ChatResponse(payload['reply'], sources, suggestions, request_id)
