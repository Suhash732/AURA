# AI Orchestrator

The AI Orchestrator is the central control layer of AURA. It enforces strict separation between the AI's intelligence (decision making) and the system's capabilities (tools).

## Lifecycle
1. **UNDERSTAND**: Parses the user request.
2. **PLAN**: Asks the AI Provider for a response or a tool call.
3. **VALIDATE**: Ensures the requested tool exists and arguments match the schema.
4. **AUTHORIZE**: Checks if the user has the required capability (e.g. `EXECUTE_ALARM`).
5. **EXECUTE**: Runs the tool.
6. **VERIFY**: Confirms the execution actually occurred.
7. **REPORT**: Supplies the execution result back to the AI for final conversational output.

## Tool Registry
Capabilities are registered dynamically in the `ToolRegistry`. The LLM has zero direct access to system APIs, filesystem, or database. It can only request registered tools.

## Security Model
- No dynamic execution of AI-generated code (`eval`/`exec`).
- No shell access.
- All actions undergo mock capability validation (to be replaced by real Android permission checks later).
