# AURA Tasks & Goals System

The Tasks & Goals System (Milestone 11) introduces structured, persistent, and verifiable orchestration of user objectives natively into AURA.

## Architecture

The architecture maintains strict isolation between the AI interpretation layer and the Database execution layer.

1. **AI / Orchestrator**: Understands user intent via Voice/Text and maps it to specific Capability IDs (e.g. `TASK_CREATE`, `GOAL_PROGRESS_UPDATE`).
2. **Capability Gateway**: Authenticates the operation, verifies risk levels, validates schemas, and checks for destructive-action confirmations (`TASK_DELETE`, `GOAL_DELETE`).
3. **Task & Goal Services**: Apply business logic. Example: When `current_value >= target_value`, the Goal Service automatically sets status to `COMPLETED`.
4. **Context Engine**: Retrieves the user's active tasks and goals via the Repositories, formats them, and injects them into the `ContextPackage` as `SYSTEM` prompt rules for the LLM.

## Database & Migrations

- The backend relies on SQLAlchemy with SQLite (`aura_dev.db`).
- `Alembic` has been introduced. The baseline migration preserves the existing `memories` table, ensuring existing data survives upgrades safely.
- Room DB handles the Android local cache, utilizing safe `Migration(1, 2)` objects to add `tasks` and `goals` tables without dropping the existing `memories` schema.

## Capability IDs

| Capability ID | Risk Level | Description |
|---------------|------------|-------------|
| `TASK_CREATE` | MEDIUM | Creates a new task |
| `TASK_READ` | LOW | Reads a task |
| `TASK_SEARCH` | LOW | Searches active tasks |
| `TASK_UPDATE` | MEDIUM | Updates task fields |
| `TASK_COMPLETE` | MEDIUM | Marks task complete |
| `TASK_CANCEL` | MEDIUM | Cancels a task |
| `TASK_DELETE` | HIGH | Hard-deletes a task (Requires Confirmation) |
| `GOAL_CREATE` | MEDIUM | Creates a new goal |
| `GOAL_READ` | LOW | Reads a goal |
| `GOAL_SEARCH` | LOW | Searches active goals |
| `GOAL_UPDATE` | MEDIUM | Updates goal fields |
| `GOAL_PROGRESS_UPDATE` | MEDIUM | Adds progress to goal |
| `GOAL_COMPLETE` | MEDIUM | Completes goal manually |
| `GOAL_PAUSE/RESUME` | MEDIUM | Pauses/resumes goal |
| `GOAL_DELETE` | HIGH | Hard-deletes a goal (Requires Confirmation) |

## Authorization & Ownership
- All data models require `user_id`.
- The API layer extracts `user_id` from the secure context (Mocked securely in MVP).
- The Repositories filter *every* query by `user_id`.
- Cross-user data leakage is impossible even if the AI hallucinates a valid foreign ID.

## Known Limitations
- The Android UI currently provides only a basic placeholder Compose list representation; complete bidirectional Retrofit Sync logic is scheduled for a future milestone.
- Voice commands flow correctly through the backend and respond properly, but the UI might require a pull-to-refresh mechanism when offline caching syncs.
