# AUTOMATION ENGINE (MILESTONE 12)

## 1. Architecture
The Automation Engine allows the AI to create background-scheduled triggers for Capabilities. Instead of executing arbitrary code, the Engine strictly routes execution through the Capability Gateway to ensure user ownership, validity, and confirmation policies are respected.

User/Voice -> Orchestrator -> Gateway -> Automation Service -> Background Task Loop -> Execute matching scheduled tasks via Gateway.

## 2. Database Schema
- `id`: UUID string
- `user_id`: string
- `name`: string
- `description`: string (optional)
- `enabled`: boolean
- `trigger_type`: TIME_ONCE, TIME_DAILY, TIME_WEEKLY, TIME_INTERVAL, TASK_COMPLETED, GOAL_COMPLETED
- `trigger_config`: JSON
- `action_capability_id`: string (Must match Capability Registry ID)
- `action_arguments`: JSON (Must validate against Capability JSON Schema)
- `status`: ACTIVE, PAUSED, COMPLETED, FAILED, CANCELLED
- `next_run_at`: datetime
- `last_run_at`: datetime
- `last_result`: JSON
- `run_count`: int
- `failure_count`: int
- `execution_state`: PENDING, CLAIMED, RUNNING

## 3. Trigger Types
- **TIME_ONCE**: Run at a specific UTC datetime.
- **TIME_DAILY**: Run at a specific HH:MM UTC every day.
- **TIME_WEEKLY**: Run on a specific weekday (0-6) at HH:MM UTC.
- **TIME_INTERVAL**: Run continuously every X minutes.
- **TASK_COMPLETED**: Event-driven execution when a specific `task_id` is completed.
- **GOAL_COMPLETED**: Event-driven execution when a specific `goal_id` reaches 100% progress.

## 4. Trigger Configuration
Must be securely validated via Pydantic (`TriggerConfig`). No arbitrary natural language strings like "tomorrow". The Orchestrator LLM translates natural language into this struct.

## 5. Action Configuration
Configures the ID of the capability to invoke (e.g., `TASK_CREATE`, `ANDROID_ALARM_CREATE`) and its arguments payload. Arguments are strictly schema-validated at execution time.

## 6. Scheduler Lifecycle
Operates as an asyncio background task polling loop within the FastAPI `lifespan` context. Starts on boot and cleanly cancels on shutdown. Currently single-instance MVP logic.

## 7. Claim Mechanism
A lightweight optimistic concurrency model for SQLite:
1. `execution_state` is selected where `PENDING` and `next_run_at <= NOW`.
2. It is atomically updated to `CLAIMED`.
3. If successful, the job runs. If it fails midway, it transitions to `FAILED`.

## 8. Duplicate Protection
The claim system guarantees `execute_due_automations` does not pull jobs already grabbed by another thread/process in the same cycle. Events are caught eagerly and checked to avoid repeated triggering.

## 9. Execution State Machine
`PENDING` -> `CLAIMED` -> `RUNNING` -> (`SUCCESS` / `FAILED`)

## 10 & 11. Task & Goal Events
`TaskService` and `GoalService` emit hooks directly into `AutomationService.evaluate_task_completion()` and `evaluate_goal_completion()` upon completing an objective.

## 12 & 13. Capability Gateway & Confirmation
Destructive automations (e.g., executing `MEMORY_DELETE_ALL`) require user confirmation just like normal commands.

## 14 & 15. Failure Handling
If a capability crashes, `failure_count` increments, the error message is placed in `last_result`, and `status` transitions to `FAILED` instead of `ACTIVE` if the error is unrecoverable.

## 16 & 17. Android & Voice Integration
Room updated to V3. Retrofit bindings map to the `/automations` router. UI surfaces active automations. Voice transcripts funnel through `/ai/converse` identically to other flows.

## 18. Context Integration
Active automations are appended to the `ContextPackage` as readable metadata (up to 5 max), so the AI knows what is currently scheduled.

## 19 & 20. Future Scale
The asyncio loop should be replaced by Celery/Redis in a multi-node environment.
