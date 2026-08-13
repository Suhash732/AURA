# AURA Architecture

The AURA AI Assistant is built using a decoupled client-server architecture focusing on privacy, extensibility, and strict execution boundaries.

## Component Flow

1. **Android Client**: Jetpack Compose frontend responsible for device-native tasks, user input, and displaying AI responses.
2. **Context Engine**: Intercepts the user request, compiles a dynamic ContextPackage using system time, conversation history, and relevant personal memories, and injects it as a System prompt.
3. **AI Orchestrator**: The central nervous system. Manages LLM context loops, capability routing, and conversation state.
4. **AI Provider**: Abstraction layer integrating with real-world LLMs.
5. **Capability Gateway**: The single security boundary governing AI Tool Execution. Handles Authorization, Validation, Execution, and Verification.
6. **Action Bridge**: Routes execution of native Android capabilities (like `ANDROID_ALARM_CREATE`) back to the physical device.

For more details, see individual system documents:
- [Context Engine](CONTEXT_ENGINE.md)
- [Personal Memory](PERSONAL_MEMORY.md)
- [Capability Gateway](CAPABILITY_GATEWAY.md)
- [AI Orchestrator](AI_ORCHESTRATOR.md)
- [Android Actions](ANDROID_ACTIONS.md)
