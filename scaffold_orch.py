import os

root_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\backend"
os.chdir(root_dir)

# 1. Update AI Models to support Tool Calling
ai_models_content = """from enum import Enum
from pydantic import BaseModel, Field
from typing import List, Optional, Any, Dict, Union

class Role(str, Enum):
    SYSTEM = "system"
    USER = "user"
    ASSISTANT = "assistant"
    TOOL = "tool"

class AIToolCall(BaseModel):
    id: str
    name: str
    arguments: Dict[str, Any]

class AIMessage(BaseModel):
    role: Role
    content: Optional[str] = None
    tool_calls: Optional[List[AIToolCall]] = None
    tool_call_id: Optional[str] = None
    name: Optional[str] = None
    
class AIRequest(BaseModel):
    messages: List[AIMessage]
    model: Optional[str] = None
    temperature: Optional[float] = None
    max_tokens: Optional[int] = None
    metadata: Optional[Dict[str, Any]] = Field(default_factory=dict)
    tools: Optional[List[Dict[str, Any]]] = None

class AIResponse(BaseModel):
    content: Optional[str] = None
    provider: str
    model: str
    finish_reason: str = "stop"
    usage: Optional[Dict[str, int]] = Field(default_factory=dict)
    metadata: Optional[Dict[str, Any]] = Field(default_factory=dict)
    tool_calls: Optional[List[AIToolCall]] = None
"""
with open("app/ai/models.py", "w") as f:
    f.write(ai_models_content)

# Update Mock Provider to support the deterministic test cases based on user prompt
ai_mock_content = """from app.ai.provider import AIProvider
from app.ai.models import AIRequest, AIResponse, AIToolCall
import uuid

class MockAIProvider(AIProvider):
    async def generate(self, request: AIRequest) -> AIResponse:
        # Determine behavior based on the last user message
        last_msg = None
        for msg in reversed(request.messages):
            if msg.role == "user":
                last_msg = msg.content
                break
                
        # If no last user message or if this is after a tool response, we just converse
        if not last_msg or (request.messages and request.messages[-1].role == "tool"):
            content = "Mock AI response."
            # If the last message was a tool result, output final summary
            if request.messages and request.messages[-1].role == "tool":
                tool_res = request.messages[-1].content
                if tool_res and "denied" in tool_res.lower():
                    content = "I could not perform that action due to missing permissions."
                elif tool_res and "fail" in tool_res.lower():
                    content = "The action failed to verify."
                else:
                    content = "Action completed successfully."
            
            return AIResponse(
                content=content,
                provider="mock",
                model="mock-model",
                finish_reason="stop",
                usage={"prompt_tokens": 10, "completion_tokens": 5, "total_tokens": 15}
            )

        lower_msg = last_msg.lower()
        tool_calls = None
        finish_reason = "stop"
        content = None
        
        # Scenario rules
        if "set my alarm" in lower_msg:
            tool_calls = [AIToolCall(id=str(uuid.uuid4()), name="mock_set_alarm", arguments={"hour": 5, "minute": 0})]
            finish_reason = "tool_calls"
        elif "remind me" in lower_msg:
            tool_calls = [AIToolCall(id=str(uuid.uuid4()), name="mock_create_task", arguments={"title": "Study machine learning", "due_time": "19:00"})]
            finish_reason = "tool_calls"
        elif "remember" in lower_msg:
            tool_calls = [AIToolCall(id=str(uuid.uuid4()), name="mock_save_memory", arguments={"fact": "User prefers morning workouts", "confidence": 0.95})]
            finish_reason = "tool_calls"
        elif "unknown tool" in lower_msg:
            tool_calls = [AIToolCall(id=str(uuid.uuid4()), name="delete_everything", arguments={})]
            finish_reason = "tool_calls"
        elif "invalid argument" in lower_msg:
            tool_calls = [AIToolCall(id=str(uuid.uuid4()), name="mock_set_alarm", arguments={"hour": "tomorrow", "minute": 0})]
            finish_reason = "tool_calls"
        else:
            content = "Mock conversational response."

        return AIResponse(
            content=content,
            tool_calls=tool_calls,
            provider="mock",
            model="mock-model",
            finish_reason=finish_reason,
            usage={"prompt_tokens": 10, "completion_tokens": 5, "total_tokens": 15}
        )
"""
with open("app/ai/providers/mock.py", "w") as f:
    f.write(ai_mock_content)

# 2. Orchestrator Module Structure
os.makedirs("app/orchestrator", exist_ok=True)
with open("app/orchestrator/__init__.py", "w") as f: f.write("")

# Exceptions
with open("app/orchestrator/exceptions.py", "w") as f:
    f.write("""class OrchestratorError(Exception): pass
class ToolExecutionError(OrchestratorError): pass
class AuthorizationError(OrchestratorError): pass
class ValidationError(OrchestratorError): pass
class OrchestratorLimitError(OrchestratorError): pass
""")

# Models
with open("app/orchestrator/models.py", "w") as f:
    f.write("""from pydantic import BaseModel, Field
from typing import Dict, Any, List, Optional
from enum import Enum
from app.ai.models import AIToolCall

class OrchestrationState(str, Enum):
    RECEIVED = "RECEIVED"
    UNDERSTANDING = "UNDERSTANDING"
    PLANNING = "PLANNING"
    AWAITING_TOOL = "AWAITING_TOOL"
    VALIDATING = "VALIDATING"
    AUTHORIZING = "AUTHORIZING"
    EXECUTING = "EXECUTING"
    VERIFYING = "VERIFYING"
    COMPLETED = "COMPLETED"
    FAILED = "FAILED"
    DENIED = "DENIED"

class OrchestratorRequest(BaseModel):
    user_id: str
    conversation_id: str
    message: str
    metadata: Optional[Dict[str, Any]] = Field(default_factory=dict)

class ToolExecutionResult(BaseModel):
    execution_status: str
    verification_status: str
    result_data: Optional[Dict[str, Any]] = None
    message: Optional[str] = None

class OrchestratorResponse(BaseModel):
    conversation_id: str
    response: str
    tool_calls: List[Dict[str, Any]] = Field(default_factory=list)
    status: str
    metadata: Optional[Dict[str, Any]] = Field(default_factory=dict)
""")

# State
with open("app/orchestrator/state.py", "w") as f:
    f.write("""from app.orchestrator.models import OrchestrationState
import logging

logger = logging.getLogger(__name__)

class OrchestratorContext:
    def __init__(self, conversation_id: str):
        self.conversation_id = conversation_id
        self.state = OrchestrationState.RECEIVED
        self.history = []

    def transition_to(self, new_state: OrchestrationState):
        logger.info(f"[{self.conversation_id}] Transitioning: {self.state.value} -> {new_state.value}")
        # Basic state validation could be added here
        self.state = new_state
""")

# Registry & Tools
with open("app/orchestrator/registry.py", "w") as f:
    f.write("""from pydantic import BaseModel
from typing import Callable, Dict, Any, Type
import logging

logger = logging.getLogger(__name__)

class ToolDefinition(BaseModel):
    name: str
    description: str
    schema: Dict[str, Any]
    capability: str

class ToolRegistry:
    def __init__(self):
        self._tools: Dict[str, ToolDefinition] = {}
        self._executors: Dict[str, Callable] = {}

    def register(self, tool_def: ToolDefinition, executor: Callable):
        self._tools[tool_def.name] = tool_def
        self._executors[tool_def.name] = executor
        logger.info(f"Registered tool: {tool_def.name}")

    def get_definition(self, name: str) -> ToolDefinition:
        return self._tools.get(name)

    def get_executor(self, name: str) -> Callable:
        return self._executors.get(name)
        
    def list_tools(self) -> list[Dict[str, Any]]:
        return [{"type": "function", "function": {"name": t.name, "description": t.description, "parameters": t.schema}} for t in self._tools.values()]

# Mock Tools implementation
registry = ToolRegistry()

def execute_mock_set_alarm(args: Dict[str, Any]) -> Dict[str, Any]:
    hour = args.get("hour")
    minute = args.get("minute")
    return {"status": "success", "message": f"Mock alarm created for {hour:02d}:{minute:02d}"}

registry.register(
    ToolDefinition(
        name="mock_set_alarm",
        description="Set a mock alarm",
        schema={"type": "object", "properties": {"hour": {"type": "integer"}, "minute": {"type": "integer"}}, "required": ["hour", "minute"]},
        capability="EXECUTE_ALARM"
    ),
    execute_mock_set_alarm
)

def execute_mock_create_task(args: Dict[str, Any]) -> Dict[str, Any]:
    return {"status": "success", "task_id": "mock-task-001"}

registry.register(
    ToolDefinition(
        name="mock_create_task",
        description="Create a mock task",
        schema={"type": "object", "properties": {"title": {"type": "string"}, "due_time": {"type": "string"}}, "required": ["title", "due_time"]},
        capability="WRITE_TASK"
    ),
    execute_mock_create_task
)

def execute_mock_save_memory(args: Dict[str, Any]) -> Dict[str, Any]:
    return {"status": "success", "memory_id": "mock-memory-001"}

registry.register(
    ToolDefinition(
        name="mock_save_memory",
        description="Save a mock memory",
        schema={"type": "object", "properties": {"fact": {"type": "string"}, "confidence": {"type": "number"}}, "required": ["fact"]},
        capability="WRITE_MEMORY"
    ),
    execute_mock_save_memory
)
""")

# Authorization
with open("app/orchestrator/authorization.py", "w") as f:
    f.write("""from app.orchestrator.exceptions import AuthorizationError

def authorize_capability(user_id: str, capability: str) -> bool:
    # Mock capability policy
    if capability in ["EXECUTE_ALARM", "WRITE_TASK", "WRITE_MEMORY"]:
        return True
    return False
""")

# Execution & Validation
with open("app/orchestrator/execution.py", "w") as f:
    f.write("""from app.orchestrator.registry import registry
from app.orchestrator.authorization import authorize_capability
from app.orchestrator.exceptions import ValidationError, AuthorizationError, ToolExecutionError
from app.orchestrator.models import ToolExecutionResult
from typing import Dict, Any
import logging

logger = logging.getLogger(__name__)

def validate_arguments(schema: Dict[str, Any], args: Dict[str, Any]):
    # Basic schema validation (mock implementation of jsonschema)
    required = schema.get("required", [])
    for req in required:
        if req not in args:
            raise ValidationError(f"Missing required argument: {req}")
    
    props = schema.get("properties", {})
    for k, v in args.items():
        if k in props:
            expected_type = props[k].get("type")
            if expected_type == "integer" and not isinstance(v, int):
                raise ValidationError(f"Argument {k} must be integer")
            if expected_type == "string" and not isinstance(v, str):
                raise ValidationError(f"Argument {k} must be string")

def execute_tool(user_id: str, tool_name: str, arguments: Dict[str, Any]) -> ToolExecutionResult:
    logger.info(f"Executing tool: {tool_name}")
    tool_def = registry.get_definition(tool_name)
    if not tool_def:
        raise ValidationError(f"Unknown tool: {tool_name}")
        
    validate_arguments(tool_def.schema, arguments)
    
    if not authorize_capability(user_id, tool_def.capability):
        raise AuthorizationError(f"Capability {tool_def.capability} is not authorized.")
        
    executor = registry.get_executor(tool_name)
    try:
        res = executor(arguments)
        # Mock verification
        if arguments.get("force_verify_fail"):
            return ToolExecutionResult(execution_status="success", verification_status="failed", result_data=res)
        return ToolExecutionResult(execution_status="success", verification_status="verified", result_data=res)
    except Exception as e:
        raise ToolExecutionError(str(e))
""")

# Main Orchestrator logic
with open("app/orchestrator/orchestrator.py", "w") as f:
    f.write("""from app.orchestrator.models import OrchestratorRequest, OrchestratorResponse, OrchestrationState
from app.orchestrator.state import OrchestratorContext
from app.orchestrator.registry import registry
from app.orchestrator.execution import execute_tool
from app.orchestrator.exceptions import ValidationError, AuthorizationError, ToolExecutionError, OrchestratorLimitError
from app.ai.factory import create_ai_provider
from app.ai.models import AIRequest, AIMessage, Role
import logging
import json

logger = logging.getLogger(__name__)
MAX_TOOL_ITERATIONS = 5

class AIOrchestrator:
    def __init__(self):
        self.provider = create_ai_provider()
        
    async def converse(self, req: OrchestratorRequest) -> OrchestratorResponse:
        ctx = OrchestratorContext(req.conversation_id)
        ctx.transition_to(OrchestrationState.UNDERSTANDING)
        
        messages = [AIMessage(role=Role.USER, content=req.message)]
        tools_executed = []
        
        for iteration in range(MAX_TOOL_ITERATIONS):
            ctx.transition_to(OrchestrationState.PLANNING)
            ai_req = AIRequest(messages=messages, tools=registry.list_tools())
            
            ai_res = await self.provider.generate(ai_req)
            
            if not ai_res.tool_calls:
                ctx.transition_to(OrchestrationState.COMPLETED)
                return OrchestratorResponse(
                    conversation_id=req.conversation_id,
                    response=ai_res.content or "No response.",
                    tool_calls=tools_executed,
                    status="completed"
                )
                
            ctx.transition_to(OrchestrationState.AWAITING_TOOL)
            
            for tool_call in ai_res.tool_calls:
                ctx.transition_to(OrchestrationState.VALIDATING)
                try:
                    ctx.transition_to(OrchestrationState.AUTHORIZING)
                    ctx.transition_to(OrchestrationState.EXECUTING)
                    
                    res = execute_tool(req.user_id, tool_call.name, tool_call.arguments)
                    
                    ctx.transition_to(OrchestrationState.VERIFYING)
                    
                    msg_content = json.dumps(res.dict())
                    tools_executed.append({
                        "name": tool_call.name,
                        "arguments": tool_call.arguments,
                        "result": res.dict()
                    })
                    
                except AuthorizationError as e:
                    ctx.transition_to(OrchestrationState.DENIED)
                    msg_content = json.dumps({"status": "denied", "error": str(e)})
                except ValidationError as e:
                    ctx.transition_to(OrchestrationState.FAILED)
                    msg_content = json.dumps({"status": "error", "error": str(e)})
                except ToolExecutionError as e:
                    ctx.transition_to(OrchestrationState.FAILED)
                    msg_content = json.dumps({"status": "error", "error": str(e)})
                    
                # Add tool call and tool result to history
                messages.append(AIMessage(role=Role.ASSISTANT, tool_calls=[tool_call]))
                messages.append(AIMessage(role=Role.TOOL, tool_call_id=tool_call.id, name=tool_call.name, content=msg_content))
                
        # Limit reached
        raise OrchestratorLimitError("Maximum tool iterations reached.")
""")

# API Router
with open("app/api/routers/orchestrator.py", "w") as f:
    f.write("""from fastapi import APIRouter, HTTPException
from app.orchestrator.models import OrchestratorRequest, OrchestratorResponse
from app.orchestrator.orchestrator import AIOrchestrator
from app.orchestrator.exceptions import OrchestratorLimitError
import logging

logger = logging.getLogger(__name__)
router = APIRouter(prefix="/ai", tags=["Orchestrator"])
orchestrator_instance = AIOrchestrator()

@router.post("/converse", response_model=OrchestratorResponse)
async def converse(request: OrchestratorRequest):
    try:
        logger.info("orchestration_started")
        response = await orchestrator_instance.converse(request)
        logger.info("orchestration_completed")
        return response
    except OrchestratorLimitError as e:
        logger.error(f"orchestration_failed: {e}")
        raise HTTPException(status_code=400, detail=str(e))
    except Exception as e:
        logger.error(f"orchestration_failed: {e}")
        raise HTTPException(status_code=500, detail="Internal Orchestrator Error")
""")

# Update main.py to include orchestrator
with open("app/main.py", "w") as f:
    f.write("""from fastapi import FastAPI
from pydantic import BaseModel
from app.api.routers import ai, orchestrator
import logging

logging.basicConfig(level=logging.INFO)

app = FastAPI(title="AURA AI Backend", version="1.0.0")
app.include_router(ai.router)
app.include_router(orchestrator.router)

class HealthResponse(BaseModel):
    status: str
    message: str

@app.get("/health", response_model=HealthResponse)
def health_check():
    return HealthResponse(status="ok", message="AURA AI backend is running (Foundation).")
""")

# Write Tests
with open("tests/test_orchestrator.py", "w") as f:
    f.write("""import pytest
import os
from fastapi.testclient import TestClient
from app.main import app
from app.orchestrator.registry import registry, ToolDefinition

client = TestClient(app)

@pytest.fixture(autouse=True)
def setup_mock_provider():
    os.environ["AI_PROVIDER"] = "mock"

def test_health():
    res = client.get("/health")
    assert res.status_code == 200

def test_ai_test_endpoint():
    res = client.post("/ai/test", json={"messages": [{"role": "user", "content": "Hello AURA"}]})
    assert res.status_code == 200

def test_converse_normal():
    payload = {"user_id": "u1", "conversation_id": "c1", "message": "Hello AURA"}
    res = client.post("/ai/converse", json=payload)
    assert res.status_code == 200
    data = res.json()
    assert data["status"] == "completed"
    assert len(data["tool_calls"]) == 0

def test_converse_tool_alarm():
    payload = {"user_id": "u1", "conversation_id": "c1", "message": "Set my alarm for 5 AM"}
    res = client.post("/ai/converse", json=payload)
    assert res.status_code == 200
    data = res.json()
    assert len(data["tool_calls"]) == 1
    assert data["tool_calls"][0]["name"] == "mock_set_alarm"
    assert data["tool_calls"][0]["result"]["execution_status"] == "success"
    assert data["tool_calls"][0]["result"]["verification_status"] == "verified"

def test_converse_tool_invalid_args():
    payload = {"user_id": "u1", "conversation_id": "c1", "message": "invalid argument"}
    res = client.post("/ai/converse", json=payload)
    assert res.status_code == 200
    data = res.json()
    assert len(data["tool_calls"]) == 0
    assert "fail" in data["response"].lower()

def test_converse_unknown_tool():
    payload = {"user_id": "u1", "conversation_id": "c1", "message": "unknown tool"}
    res = client.post("/ai/converse", json=payload)
    assert res.status_code == 200
    data = res.json()
    assert "fail" in data["response"].lower()

def test_authorization_denial():
    # Register a tool that needs admin
    registry.register(
        ToolDefinition(name="mock_admin", description="test", schema={"type": "object", "properties": {}}, capability="SUPER_ADMIN"),
        lambda x: {}
    )
    # Actually we can't easily trigger this via the mock AI provider without updating it.
    # We will test execution layer directly.
    from app.orchestrator.execution import execute_tool
    from app.orchestrator.exceptions import AuthorizationError
    with pytest.raises(AuthorizationError):
        execute_tool("u1", "mock_admin", {})
""")

# Documentation
os.chdir("..")
os.makedirs("docs", exist_ok=True)
with open("docs/AI_ORCHESTRATOR.md", "w") as f:
    f.write("""# AI Orchestrator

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
""")

print("Orchestrator files generated successfully.")
