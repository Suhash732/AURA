# AURA Personal Memory System

The AURA Personal Memory System provides persistent, private, and extensible storage for facts, preferences, and important context about the user.

## Architecture

The memory system is built across both the backend and the Android client.

### Backend (FastAPI + SQLAlchemy)
- **Database:** SQLite (via SQLAlchemy) for simple, local, single-file development initialization.
- **Models:** Strongly typed memory entity encapsulating fact, category, confidence, source, and importance.
- **Services:** `MemoryService` handles duplicate detection and conflict resolution.
- **Gateway:** Capability Gateway governs LLM access (No direct DB access allowed).
- **Orchestrator:** Handles automatic `MEMORY_WRITE` during conversation flow based on LLM intent inference.

### Android (Jetpack Compose + Room)
- **Database:** Room with Kotlin Symbol Processing (KSP).
- **Dao & Repo:** `MemoryDao` exposes memory streams via Kotlin `Flow`.
- **UI:** A dedicated Jetpack Compose `MemoryScreen` allowing users to view, search, and delete memories independently.

## Capability Gateway Integration

The AI orchestrator leverages the Capability Gateway to interact with the memory system using the following capabilities:
1. `MEMORY_WRITE` (Medium Risk)
2. `MEMORY_READ` (Low Risk)
3. `MEMORY_SEARCH` (Low Risk)
4. `MEMORY_UPDATE` (Medium Risk)
5. `MEMORY_DELETE` (Medium Risk)
6. `MEMORY_DELETE_ALL` (High Risk - Requires explicit confirmation)

## Duplicate & Conflict Detection

To prevent context bloat, the system implements deterministic duplicate detection:
- **Duplicates:** Exact or highly similar matches in the same category are ignored or update access timestamps.
- **Conflicts:** Strongly similar phrases with varying specific facts (e.g., "Favorite language Python" vs "Favorite language Rust") cause the older memory to be deactivated and a new one inserted.

## Privacy Model
- AURA does NOT automatically save every conversational utterance.
- Users have complete visibility into what is remembered via the Android UI.
- All AI memory queries respect a strict subset of user-owned records.
- Soft deletion (deactivation) is used to preserve conversational audit trails without exposing data to the context engine.

## Future Context Engine
In upcoming milestones, the Context Engine will automatically retrieve relevant active memories via the `MemoryService.search_memories` API to seed the AI prompt, significantly improving AURA's long-term conversational awareness.
