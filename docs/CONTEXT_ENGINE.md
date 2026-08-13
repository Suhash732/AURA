# AURA Context Engine

The AURA Context Engine provides intelligent, privacy-first context orchestration for all AI conversations. It dynamically queries and filters system state, recent conversation history, and the user's personal memories to build an optimized prompt context.

## Purpose

To transition AURA from a stateless bot that relies entirely on full conversational history to a context-aware system that selectively uses information relevant *only* to the current request.

## Architecture

1. **Context Models (`app/context/models.py`)**: Strongly typed Pydantic models mapping out the schema for a `ContextPackage` and its nested `ContextItem` collections.
2. **Relevance Scorer (`app/context/relevance.py`)**: Evaluates unstructured text and deterministic properties (confidence, importance, recency) to generate a bounded float relevance score [0.0 - 1.0].
3. **Context Collector (`app/context/collector.py`)**: Gathers time, conversation, and memories, passes them through the Relevance Scorer, drops irrelevant ones, sorts by priority, and limits output based on configuration token budgets.
4. **Context Formatter (`app/context/formatter.py`)**: Flattens the structured `ContextPackage` into an optimized AI System Prompt Markdown block.
5. **Context Engine Service (`app/context/service.py`)**: The primary façade exposing `build_context(...)` and `preview_context(...)` to external consumers.

## Configuration Limits

The engine enforces strict token/item budgets via `app/core/config.py`:
- `CONTEXT_MAX_MESSAGES` (default 10)
- `CONTEXT_MAX_MEMORY_ITEMS` (default 5)
- `CONTEXT_MIN_RELEVANCE` (default 0.4)

## Relevance Algorithm

For MVP, vector embeddings are NOT used. A fast, deterministic weighting function evaluates relevance:

`Score = (Overlap * W_Keyword) + (Importance * W_Importance) + (Confidence * W_Confidence) + (Recency_Decay * W_Recency)`

Where overlap is a tokenized stop-word-filtered intersection ratio between the query and the memory fact.

## Orchestrator Integration

The `AIOrchestrator` intercepts incoming messages, builds the context block using `ContextEngineService.build_context(...)`, and explicitly prepends it as a `Role.SYSTEM` message injected just prior to the final LLM provider execution block.

## Future Extensibility

- **Vector Search**: The MVP `RelevanceScorer` can be directly replaced by an `EmbeddingRelevanceScorer` to support dense retrieval.
- **Goal / Task Context**: As the AURA Task/Goal systems come online, `ContextCollector` can query their respective services using the exact same prioritized injection flow.
