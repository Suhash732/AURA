# AURA Architecture

The AURA AI Assistant is built using a decoupled client-server architecture focusing on privacy, extensibility, and strict execution boundaries.

## Component Flow

1. **Android Client**: Jetpack Compose frontend responsible for device-native tasks, user input, and displaying AI responses.
2. **Context Engine**: Intercepts the user request, compiles a dynamic ContextPackage using system time, conversation history, and relevant personal memories, tasks, and goals, and injects it as a System prompt.
3. **AI Orchestrator**: The central nervous system. Manages LLM context loops, capability routing, and conversation state.
4. **AI Provider**: Abstraction layer integrating with real-world LLMs.
5. **Capability Gateway**: The single security boundary governing AI Tool Execution. Handles Authorization, Validation, Execution, and Verification.
6. **Action Bridge**: Routes execution of native Android capabilities (like `ANDROID_ALARM_CREATE`) back to the physical device.

## System Sub-Components

### AURA Personal Memory
**Status**: Implemented (Milestone 7)
- Stores immutable, confidence-scored facts.

### AURA Context Engine
**Status**: Implemented (Milestone 8, 9, 11)
- Retrieves active relevant Context dynamically.
- Formats Memories, Tasks, and Goals into LLM SYSTEM directives.
- Implements strict token/item limits (`CONTEXT_MAX_TASK_ITEMS`).

### AURA Tasks & Goals
**Status**: Implemented (Milestone 11)
- Structured Task management (`PENDING`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`).
- Structured Goal management (`ACTIVE`, `PAUSED`, `COMPLETED`, `CANCELLED`) with automatic completion logic based on progress tracking.
- Backend SQLAlchemy isolation ensures hard boundaries against cross-user data leakage.
- Android caching via `Room` Database utilizing safe Migration paths (`Migration(1, 2)`).

### AURA Automation Engine
**Status**: Not Started
- Event-based triggers.
- Time-based triggers.

For more details, see individual system documents:
- [Context Engine](CONTEXT_ENGINE.md)
- [Personal Memory](PERSONAL_MEMORY.md)
- [Capability Gateway](CAPABILITY_GATEWAY.md)
- [AI Orchestrator](AI_ORCHESTRATOR.md)
- [Android Actions](ANDROID_ACTIONS.md)
- [Tasks & Goals](TASKS_GOALS.md)
