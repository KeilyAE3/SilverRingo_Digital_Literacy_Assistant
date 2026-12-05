# SilverRingo Semantic Feature Routing

## Scope

Implemented stage 1 only: the D component sends an active feature index to the LLM and validates returned action IDs. No live Gemini evaluation, follow-up clarification branch, retrieval rewrite, embeddings, or deployment is included.

## Before and After

Before, ChatService returned early when retrieval found no documents, and ActionRegistry derived shortcuts from retrieved documents. The LLM therefore could not route a paraphrase when lexical retrieval missed its terms.

After, ChatService always searches for detailed evidence and sends it separately from the compact feature index. The LLM may recommend an indexed feature without retrieval evidence. Search citations remain restricted to retrieved document IDs. ActionRegistry filters the model's action IDs through the active catalog, the exact ID-to-route allow-list, and the feature index, then caps the result at two actions.

The public HTTP response remains `reply`, `sources`, `suggested_actions`, and `request_id`. No Android destination, URL, or executable command is accepted from the model.

## Active Feature Contracts

| Feature | Action ID | Route | Android destination |
|---|---|---|---|
| Kiosk learning | `open_kiosk_course` | `learning.kiosk` | `LearningEntry` |
| Hospital guide | `open_guide_home` | `guides.home` | Main guide dashboard |

Only these two routes were enabled in `origin/main` at implementation time. The remaining catalog actions stay disabled. `feature_index.json` must reference an active catalog action exactly once; startup fails on mismatch.

## Files Changed

- `silver-ringo-d/knowledge/feature_index.json`
- `silver-ringo-d/src/silver_ringo_d/feature_index.py`
- `silver-ringo-d/src/silver_ringo_d/llm.py`
- `silver-ringo-d/src/silver_ringo_d/gemini_adapter.py`
- `silver-ringo-d/src/silver_ringo_d/system_prompt.py`
- `silver-ringo-d/src/silver_ringo_d/chat_service.py`
- `silver-ringo-d/src/silver_ringo_d/action_registry.py`
- `silver-ringo-d/src/silver_ringo_d/knowledge_store.py`
- `android/app/src/main/java/com/silverlingo/app/chat/ChatActions.kt`
- Focused tests and `Tester/config.json`

## Validation and Limits

Python tests use FakeLLM/Mock and do not call Gemini. They cover empty retrieval with a valid action, evidence without an action, invalid/disabled IDs, route allow-listing, Feature Index consistency, and structured response validation. The HTTP response model was not changed; `api.py` still maps results to the existing public fields.

The D-only branch does not contain the Android Gradle project, so the Kotlin unit test could not be run here. The Android change is limited to dropping source-citation gating while retaining local ID/type/target validation and local button labels. Run its `ChatActionsTest` after applying this change to the integrated Android project.

No live Gemini accuracy claim is made. Stage 2 should test paraphrases such as indirect kiosk-learning requests against real API responses, measure false positives and false negatives, and record model/configuration details without logging sensitive user data.