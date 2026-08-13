import os
import shutil

root_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\backend"
os.chdir(root_dir)

# Create capabilities module
os.makedirs("app/capabilities", exist_ok=True)

with open("app/capabilities/__init__.py", "w") as f: f.write("")

with open("app/capabilities/exceptions.py", "w") as f:
    f.write("""class CapabilityError(Exception): pass
class CapabilityAuthorizationError(CapabilityError): pass
class CapabilityValidationError(CapabilityError): pass
class CapabilityExecutionError(CapabilityError): pass
class CapabilityVerificationError(CapabilityError): pass
""")

with open("app/capabilities/models.py", "w") as f:
    f.write("""from pydantic import BaseModel, Field
from typing import Dict, Any, Callable, Optional
from enum import Enum

class RiskLevel(str, Enum):
    LOW = "LOW"
    MEDIUM = "MEDIUM"
    HIGH = "HIGH"

class Capability(BaseModel):
    id: str
    name: str
    description: str
    permission: str
    risk_level: RiskLevel
    input_schema: Dict[str, Any]
    output_schema: Dict[str, Any]
    enabled: bool = True
    requires_confirmation: bool = False
    
class CapabilityResult(BaseModel):
    status: str
    capability: str
    execution_id: str
    data: Optional[Dict[str, Any]] = None
    verification: Optional[Dict[str, Any]] = None
    reason: Optional[str] = None
""")

with open("app/capabilities/registry.py", "w") as f:
    f.write("""from typing import Dict, Any, Callable, Tuple
from app.capabilities.models import Capability, RiskLevel
from app.capabilities.exceptions import CapabilityError

class CapabilityRegistry:
    def __init__(self):
        self._capabilities: Dict[str, Capability] = {}
        self._handlers: Dict[str, Tuple[Callable, Callable]] = {} # (executor, verifier)

    def register(self, cap: Capability, executor: Callable, verifier: Callable):
        self._capabilities[cap.id] = cap
        self._handlers[cap.id] = (executor, verifier)

    def get(self, cap_id: str) -> Capability:
        return self._capabilities.get(cap_id)

    def exists(self, cap_id: str) -> bool:
        return cap_id in self._capabilities

    def get_handlers(self, cap_id: str) -> Tuple[Callable, Callable]:
        return self._handlers.get(cap_id)

    def list_capabilities(self) -> list[Dict[str, Any]]:
        return [
            {
                "type": "function",
                "function": {
                    "name": cap.id,
                    "description": cap.description,
                    "parameters": cap.input_schema
                }
            }
            for cap in self._capabilities.values() if cap.enabled
        ]

registry = CapabilityRegistry()

# Implement mock capabilities
def exec_alarm(args: Dict[str, Any]) -> Dict[str, Any]:
    hour = args.get("hour")
    minute = args.get("minute")
    return {"message": f"Mock alarm created for {hour:02d}:{minute:02d}"}
def verify_alarm(args: Dict[str, Any], res: Dict[str, Any]) -> Dict[str, Any]:
    if args.get("force_verify_fail"): return {"status": "VERIFICATION_FAILED"}
    return {"status": "VERIFIED"}

registry.register(
    Capability(
        id="ANDROID_ALARM_CREATE", name="Create Alarm", description="Creates an alarm on the Android device",
        permission="EXECUTE_ALARM", risk_level=RiskLevel.LOW,
        input_schema={"type": "object", "properties": {"hour": {"type": "integer"}, "minute": {"type": "integer"}}, "required": ["hour", "minute"]},
        output_schema={"type": "object"}
    ),
    exec_alarm, verify_alarm
)

def exec_task(args: Dict[str, Any]) -> Dict[str, Any]: return {"task_id": "mock-task-001"}
def verify_task(args: Dict[str, Any], res: Dict[str, Any]) -> Dict[str, Any]: return {"status": "VERIFIED"}

registry.register(
    Capability(
        id="TASK_CREATE", name="Create Task", description="Create a mock task",
        permission="WRITE_TASK", risk_level=RiskLevel.LOW,
        input_schema={"type": "object", "properties": {"title": {"type": "string"}, "due_time": {"type": "string"}}, "required": ["title", "due_time"]},
        output_schema={"type": "object"}
    ),
    exec_task, verify_task
)

def exec_memory(args: Dict[str, Any]) -> Dict[str, Any]: return {"memory_id": "mock-memory-001"}
def verify_memory(args: Dict[str, Any], res: Dict[str, Any]) -> Dict[str, Any]: return {"status": "VERIFIED"}

registry.register(
    Capability(
        id="MEMORY_WRITE", name="Write Memory", description="Save a mock memory",
        permission="WRITE_MEMORY", risk_level=RiskLevel.MEDIUM,
        input_schema={"type": "object", "properties": {"fact": {"type": "string"}, "confidence": {"type": "number"}}, "required": ["fact"]},
        output_schema={"type": "object"}
    ),
    exec_memory, verify_memory
)
""")

with open("app/capabilities/authorization.py", "w") as f:
    f.write("""from app.capabilities.models import Capability
from app.capabilities.exceptions import CapabilityAuthorizationError

def authorize(user_id: str, cap: Capability) -> bool:
    if not cap.enabled:
        raise CapabilityAuthorizationError(f"Capability {cap.id} is disabled.")
        
    if cap.permission in ["EXECUTE_ALARM", "WRITE_TASK", "WRITE_MEMORY"]:
        return True
    
    raise CapabilityAuthorizationError(f"Permission {cap.permission} denied for {cap.id}.")
""")

with open("app/capabilities/validation.py", "w") as f:
    f.write("""from typing import Dict, Any
from app.capabilities.exceptions import CapabilityValidationError

def validate_input(schema: Dict[str, Any], args: Dict[str, Any]):
    required = schema.get("required", [])
    for req in required:
        if req not in args:
            raise CapabilityValidationError(f"Missing required argument: {req}")
    
    props = schema.get("properties", {})
    for k, v in args.items():
        if k in props:
            expected_type = props[k].get("type")
            if expected_type == "integer" and not isinstance(v, int):
                raise CapabilityValidationError(f"Argument {k} must be integer")
            if expected_type == "string" and not isinstance(v, str):
                raise CapabilityValidationError(f"Argument {k} must be string")
""")

with open("app/capabilities/gateway.py", "w") as f:
    f.write("""from typing import Dict, Any
import uuid
from app.capabilities.registry import registry
from app.capabilities.models import CapabilityResult
from app.capabilities.authorization import authorize
from app.capabilities.validation import validate_input
from app.capabilities.exceptions import (
    CapabilityError, CapabilityAuthorizationError, CapabilityValidationError, CapabilityExecutionError
)
import logging

logger = logging.getLogger(__name__)

class CapabilityGateway:
    def execute_capability(self, user_id: str, capability_id: str, arguments: Dict[str, Any]) -> CapabilityResult:
        logger.info(f"Gateway executing capability: {capability_id}")
        
        cap = registry.get(capability_id)
        if not cap:
            raise CapabilityValidationError(f"Unknown capability: {capability_id}")
            
        validate_input(cap.input_schema, arguments)
        authorize(user_id, cap)
        
        if cap.requires_confirmation:
            return CapabilityResult(
                status="confirmation_required", capability=cap.id,
                execution_id=str(uuid.uuid4()), reason="User confirmation required"
            )
            
        executor, verifier = registry.get_handlers(cap.id)
        execution_id = str(uuid.uuid4())
        
        try:
            data = executor(arguments)
        except Exception as e:
            raise CapabilityExecutionError(f"Execution failed: {e}")
            
        try:
            verif = verifier(arguments, data)
        except Exception as e:
            verif = {"status": "VERIFICATION_ERROR", "error": str(e)}
            
        return CapabilityResult(
            status="success",
            capability=cap.id,
            execution_id=execution_id,
            data=data,
            verification=verif
        )
""")

# 2. Update Orchestrator to use Gateway
with open("app/orchestrator/orchestrator.py", "w") as f:
    f.write("""from app.orchestrator.models import OrchestratorRequest, OrchestratorResponse, OrchestrationState
from app.orchestrator.state import OrchestratorContext
from app.orchestrator.exceptions import OrchestratorLimitError
from app.capabilities.gateway import CapabilityGateway
from app.capabilities.registry import registry
from app.capabilities.exceptions import CapabilityError, CapabilityAuthorizationError, CapabilityValidationError
from app.ai.factory import create_ai_provider
from app.ai.models import AIRequest, AIMessage, Role
import logging
import json

logger = logging.getLogger(__name__)
MAX_TOOL_ITERATIONS = 5

class AIOrchestrator:
    def __init__(self):
        self.provider = create_ai_provider()
        self.gateway = CapabilityGateway()
        
    async def converse(self, req: OrchestratorRequest) -> OrchestratorResponse:
        ctx = OrchestratorContext(req.conversation_id)
        ctx.transition_to(OrchestrationState.UNDERSTANDING)
        
        messages = [AIMessage(role=Role.USER, content=req.message)]
        tools_executed = []
        
        for iteration in range(MAX_TOOL_ITERATIONS):
            ctx.transition_to(OrchestrationState.PLANNING)
            ai_req = AIRequest(messages=messages, tools=registry.list_capabilities())
            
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
                    
                    res = self.gateway.execute_capability(req.user_id, tool_call.name, tool_call.arguments)
                    
                    ctx.transition_to(OrchestrationState.VERIFYING)
                    
                    msg_content = json.dumps(res.model_dump())
                    tools_executed.append({
                        "name": tool_call.name,
                        "arguments": tool_call.arguments,
                        "result": res.model_dump()
                    })
                    
                except CapabilityAuthorizationError as e:
                    ctx.transition_to(OrchestrationState.DENIED)
                    msg_content = json.dumps({"status": "denied", "error": str(e)})
                except CapabilityValidationError as e:
                    ctx.transition_to(OrchestrationState.FAILED)
                    msg_content = json.dumps({"status": "error", "error": str(e)})
                except CapabilityError as e:
                    ctx.transition_to(OrchestrationState.FAILED)
                    msg_content = json.dumps({"status": "error", "error": str(e)})
                    
                messages.append(AIMessage(role=Role.ASSISTANT, tool_calls=[tool_call]))
                messages.append(AIMessage(role=Role.TOOL, tool_call_id=tool_call.id, name=tool_call.name, content=msg_content))
                
        raise OrchestratorLimitError("Maximum tool iterations reached.")
""")

# Fix Mock Provider to output standard capability names
with open("app/ai/providers/mock.py", "w") as f:
    f.write("""from app.ai.provider import AIProvider
from app.ai.models import AIRequest, AIResponse, AIToolCall
import uuid

class MockAIProvider(AIProvider):
    async def generate(self, request: AIRequest) -> AIResponse:
        last_msg = None
        for msg in reversed(request.messages):
            if msg.role == "user":
                last_msg = msg.content
                break
                
        if not last_msg or (request.messages and request.messages[-1].role == "tool"):
            content = "Mock AI response."
            if request.messages and request.messages[-1].role == "tool":
                tool_res = request.messages[-1].content or ""
                if "denied" in tool_res.lower():
                    content = "I could not perform that action due to missing permissions."
                elif "fail" in tool_res.lower() or "error" in tool_res.lower():
                    content = "The action failed to verify or execute."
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
        
        if "set my alarm" in lower_msg:
            tool_calls = [AIToolCall(id=str(uuid.uuid4()), name="ANDROID_ALARM_CREATE", arguments={"hour": 5, "minute": 0})]
            finish_reason = "tool_calls"
        elif "remind me" in lower_msg:
            tool_calls = [AIToolCall(id=str(uuid.uuid4()), name="TASK_CREATE", arguments={"title": "Study machine learning", "due_time": "19:00"})]
            finish_reason = "tool_calls"
        elif "remember" in lower_msg:
            tool_calls = [AIToolCall(id=str(uuid.uuid4()), name="MEMORY_WRITE", arguments={"fact": "User prefers morning workouts", "confidence": 0.95})]
            finish_reason = "tool_calls"
        elif "unknown tool" in lower_msg:
            tool_calls = [AIToolCall(id=str(uuid.uuid4()), name="DELETE_EVERYTHING", arguments={})]
            finish_reason = "tool_calls"
        elif "invalid argument" in lower_msg:
            tool_calls = [AIToolCall(id=str(uuid.uuid4()), name="ANDROID_ALARM_CREATE", arguments={"hour": "tomorrow", "minute": 0})]
            finish_reason = "tool_calls"
        else:
            content = "Mock AI response."

        return AIResponse(
            content=content,
            tool_calls=tool_calls,
            provider="mock",
            model="mock-model",
            finish_reason=finish_reason,
            usage={"prompt_tokens": 10, "completion_tokens": 5, "total_tokens": 15}
        )
""")

# Delete old Orchestrator files
for f in ["app/orchestrator/authorization.py", "app/orchestrator/execution.py", "app/orchestrator/registry.py"]:
    if os.path.exists(f): os.remove(f)

# 3. Tests
with open("tests/test_capabilities.py", "w") as f:
    f.write("""import pytest
from app.capabilities.gateway import CapabilityGateway
from app.capabilities.exceptions import CapabilityValidationError, CapabilityAuthorizationError
from app.capabilities.models import Capability, RiskLevel
from app.capabilities.registry import registry

gateway = CapabilityGateway()

def test_capability_lookup_success():
    assert registry.exists("ANDROID_ALARM_CREATE")

def test_capability_lookup_unknown():
    assert not registry.exists("UNKNOWN_CAP")
    with pytest.raises(CapabilityValidationError):
        gateway.execute_capability("u1", "UNKNOWN_CAP", {})

def test_capability_invalid_input():
    with pytest.raises(CapabilityValidationError):
        gateway.execute_capability("u1", "ANDROID_ALARM_CREATE", {"hour": "invalid"})

def test_capability_authorization_denied():
    registry.register(
        Capability(id="SECURE_OP", name="Secure", description="", permission="ADMIN", risk_level=RiskLevel.HIGH, input_schema={}, output_schema={}),
        lambda x: {}, lambda x,y: {}
    )
    with pytest.raises(CapabilityAuthorizationError):
        gateway.execute_capability("u1", "SECURE_OP", {})

def test_capability_disabled():
    registry.register(
        Capability(id="DISABLED_OP", name="Disabled", description="", permission="EXECUTE_ALARM", risk_level=RiskLevel.LOW, input_schema={}, output_schema={}, enabled=False),
        lambda x: {}, lambda x,y: {}
    )
    with pytest.raises(CapabilityAuthorizationError):
        gateway.execute_capability("u1", "DISABLED_OP", {})

def test_capability_requires_confirmation():
    registry.register(
        Capability(id="CONFIRM_OP", name="Confirm", description="", permission="EXECUTE_ALARM", risk_level=RiskLevel.LOW, input_schema={}, output_schema={}, requires_confirmation=True),
        lambda x: {}, lambda x,y: {}
    )
    res = gateway.execute_capability("u1", "CONFIRM_OP", {})
    assert res.status == "confirmation_required"

def test_capability_execution_success():
    res = gateway.execute_capability("u1", "ANDROID_ALARM_CREATE", {"hour": 5, "minute": 0})
    assert res.status == "success"
    assert res.verification["status"] == "VERIFIED"

def test_capability_verification_failure():
    res = gateway.execute_capability("u1", "ANDROID_ALARM_CREATE", {"hour": 5, "minute": 0, "force_verify_fail": True})
    assert res.verification["status"] == "VERIFICATION_FAILED"
""")

with open("tests/test_orchestrator.py", "w") as f:
    f.write("""import pytest
import os
from fastapi.testclient import TestClient
from app.main import app

client = TestClient(app)

@pytest.fixture(autouse=True)
def setup_mock_provider():
    os.environ["AI_PROVIDER"] = "mock"

def test_converse_tool_alarm():
    payload = {"user_id": "u1", "conversation_id": "c1", "message": "Set my alarm for 5 AM"}
    res = client.post("/ai/converse", json=payload)
    assert res.status_code == 200
    data = res.json()
    assert len(data["tool_calls"]) == 1
    assert data["tool_calls"][0]["name"] == "ANDROID_ALARM_CREATE"
    assert data["tool_calls"][0]["result"]["status"] == "success"

def test_converse_tool_invalid_args():
    payload = {"user_id": "u1", "conversation_id": "c1", "message": "invalid argument"}
    res = client.post("/ai/converse", json=payload)
    assert res.status_code == 200
    data = res.json()
    assert len(data["tool_calls"]) == 0
    assert "fail" in data["response"].lower() or "error" in data["response"].lower()

def test_converse_unknown_tool():
    payload = {"user_id": "u1", "conversation_id": "c1", "message": "unknown tool"}
    res = client.post("/ai/converse", json=payload)
    assert res.status_code == 200
    data = res.json()
    assert "fail" in data["response"].lower() or "error" in data["response"].lower()
""")

# Docs
os.chdir("..")
os.makedirs("docs", exist_ok=True)
with open("docs/CAPABILITY_GATEWAY.md", "w") as f:
    f.write("""# Capability Gateway

The Capability Gateway replaces the simple Tool Registry to provide a robust security and capability boundary for AURA.

## Architecture
`Orchestrator -> CapabilityGateway -> Authorization -> Validation -> Execution -> Verification`

## Models
Capabilities define their inputs, outputs, permissions, and `RiskLevel`. Future user confirmation UI will inspect the risk level and the `requires_confirmation` flag to prompt the user before execution.

## Authorization
Before any execution, the authorization layer enforces the mock policy and checks if the capability is globally enabled.

## Security
The AI orchestrator cannot bypass the Gateway. LLM-generated JSON is mapped to stable Capability IDs (e.g. `ANDROID_ALARM_CREATE`), avoiding any dynamic loading of shell scripts or arbitrary Python.
""")

print("Capability Gateway scaffolded successfully.")
