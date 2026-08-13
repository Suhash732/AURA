import os

root_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch"
os.chdir(root_dir)

# 1. Update Backend Capability Models
with open("backend/app/capabilities/models.py", "w") as f:
    f.write("""from pydantic import BaseModel
from typing import Dict, Any, Optional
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
    client_side: bool = False
    
class CapabilityResult(BaseModel):
    status: str
    capability: str
    execution_id: str
    data: Optional[Dict[str, Any]] = None
    verification: Optional[Dict[str, Any]] = None
    reason: Optional[str] = None
""")

# 2. Update Backend Capability Registry
with open("backend/app/capabilities/registry.py", "w") as f:
    f.write("""from typing import Dict, Any, Callable, Tuple
from app.capabilities.models import Capability, RiskLevel

class CapabilityRegistry:
    def __init__(self):
        self._capabilities: Dict[str, Capability] = {}
        self._handlers: Dict[str, Tuple[Callable, Callable]] = {}

    def register(self, cap: Capability, executor: Callable = None, verifier: Callable = None):
        self._capabilities[cap.id] = cap
        if executor and verifier:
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

# ANDROID_ALARM_CREATE is now a REAL client-side capability
registry.register(
    Capability(
        id="ANDROID_ALARM_CREATE", name="Create Alarm", description="Creates an alarm on the Android device",
        permission="EXECUTE_ALARM", risk_level=RiskLevel.LOW, client_side=True,
        input_schema={"type": "object", "properties": {"hour": {"type": "integer"}, "minute": {"type": "integer"}}, "required": ["hour", "minute"]},
        output_schema={"type": "object"}
    )
)

# Keep mock_create_task and mock_save_memory as backend mocks
def exec_task(args: Dict[str, Any]) -> Dict[str, Any]: return {"task_id": "mock-task-001"}
def verify_task(args: Dict[str, Any], res: Dict[str, Any]) -> Dict[str, Any]: return {"status": "VERIFIED"}
registry.register(
    Capability(
        id="TASK_CREATE", name="Create Task", description="Create a mock task",
        permission="WRITE_TASK", risk_level=RiskLevel.LOW,
        input_schema={"type": "object", "properties": {"title": {"type": "string"}, "due_time": {"type": "string"}}, "required": ["title", "due_time"]},
        output_schema={"type": "object"}
    ), exec_task, verify_task
)

def exec_memory(args: Dict[str, Any]) -> Dict[str, Any]: return {"memory_id": "mock-memory-001"}
def verify_memory(args: Dict[str, Any], res: Dict[str, Any]) -> Dict[str, Any]: return {"status": "VERIFIED"}
registry.register(
    Capability(
        id="MEMORY_WRITE", name="Write Memory", description="Save a mock memory",
        permission="WRITE_MEMORY", risk_level=RiskLevel.MEDIUM,
        input_schema={"type": "object", "properties": {"fact": {"type": "string"}, "confidence": {"type": "number"}}, "required": ["fact"]},
        output_schema={"type": "object"}
    ), exec_memory, verify_memory
)
""")

# 3. Update Gateway to handle client_side
with open("backend/app/capabilities/gateway.py", "w") as f:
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
            
        if cap.client_side:
            return CapabilityResult(
                status="client_execution_required", capability=cap.id,
                execution_id=str(uuid.uuid4())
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
            status="success", capability=cap.id, execution_id=execution_id,
            data=data, verification=verif
        )
""")

# 4. Update Orchestrator Models
with open("backend/app/orchestrator/models.py", "w") as f:
    f.write("""from pydantic import BaseModel, Field
from typing import Dict, Any, List, Optional
from enum import Enum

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

class ToolResultInput(BaseModel):
    tool_call_id: str
    name: str
    result: Dict[str, Any]

class OrchestratorRequest(BaseModel):
    user_id: str
    conversation_id: str
    message: Optional[str] = None
    tool_results: Optional[List[ToolResultInput]] = None
    metadata: Optional[Dict[str, Any]] = Field(default_factory=dict)

class OrchestratorResponse(BaseModel):
    conversation_id: str
    response: Optional[str] = None
    tool_calls: List[Dict[str, Any]] = Field(default_factory=list)
    status: str
    metadata: Optional[Dict[str, Any]] = Field(default_factory=dict)
""")

# 5. Update Orchestrator Logic
with open("backend/app/orchestrator/orchestrator.py", "w") as f:
    f.write("""from app.orchestrator.models import OrchestratorRequest, OrchestratorResponse, OrchestrationState
from app.orchestrator.state import OrchestratorContext
from app.orchestrator.exceptions import OrchestratorLimitError
from app.capabilities.gateway import CapabilityGateway
from app.capabilities.registry import registry
from app.capabilities.exceptions import CapabilityError, CapabilityAuthorizationError, CapabilityValidationError
from app.ai.factory import create_ai_provider
from app.ai.models import AIRequest, AIMessage, Role, AIToolCall
import logging
import json

logger = logging.getLogger(__name__)
MAX_TOOL_ITERATIONS = 5

# Global in-memory conversation store for mock purposes
CONVERSATIONS = {}

class AIOrchestrator:
    def __init__(self):
        self.provider = create_ai_provider()
        self.gateway = CapabilityGateway()
        
    async def converse(self, req: OrchestratorRequest) -> OrchestratorResponse:
        ctx = OrchestratorContext(req.conversation_id)
        ctx.transition_to(OrchestrationState.UNDERSTANDING)
        
        if req.conversation_id not in CONVERSATIONS:
            CONVERSATIONS[req.conversation_id] = []
        messages = CONVERSATIONS[req.conversation_id]
        
        if req.message:
            messages.append(AIMessage(role=Role.USER, content=req.message))
            
        if req.tool_results:
            for tr in req.tool_results:
                msg_content = json.dumps(tr.result)
                messages.append(AIMessage(role=Role.TOOL, tool_call_id=tr.tool_call_id, name=tr.name, content=msg_content))
        
        tools_executed = []
        
        for iteration in range(MAX_TOOL_ITERATIONS):
            ctx.transition_to(OrchestrationState.PLANNING)
            ai_req = AIRequest(messages=messages, tools=registry.list_capabilities())
            
            ai_res = await self.provider.generate(ai_req)
            
            if not ai_res.tool_calls:
                ctx.transition_to(OrchestrationState.COMPLETED)
                messages.append(AIMessage(role=Role.ASSISTANT, content=ai_res.content))
                return OrchestratorResponse(
                    conversation_id=req.conversation_id,
                    response=ai_res.content or "No response.",
                    tool_calls=tools_executed,
                    status="completed"
                )
                
            ctx.transition_to(OrchestrationState.AWAITING_TOOL)
            client_calls = []
            
            for tool_call in ai_res.tool_calls:
                ctx.transition_to(OrchestrationState.VALIDATING)
                try:
                    ctx.transition_to(OrchestrationState.AUTHORIZING)
                    ctx.transition_to(OrchestrationState.EXECUTING)
                    
                    res = self.gateway.execute_capability(req.user_id, tool_call.name, tool_call.arguments)
                    
                    if res.status == "client_execution_required":
                        client_calls.append(tool_call)
                        tools_executed.append({
                            "id": tool_call.id,
                            "name": tool_call.name,
                            "arguments": tool_call.arguments,
                            "status": "client_execution_required"
                        })
                        continue
                        
                    ctx.transition_to(OrchestrationState.VERIFYING)
                    
                    msg_content = json.dumps(res.model_dump())
                    tools_executed.append({
                        "id": tool_call.id,
                        "name": tool_call.name,
                        "arguments": tool_call.arguments,
                        "result": res.model_dump()
                    })
                    messages.append(AIMessage(role=Role.ASSISTANT, tool_calls=[tool_call]))
                    messages.append(AIMessage(role=Role.TOOL, tool_call_id=tool_call.id, name=tool_call.name, content=msg_content))
                    
                except CapabilityAuthorizationError as e:
                    ctx.transition_to(OrchestrationState.DENIED)
                    msg_content = json.dumps({"status": "denied", "error": str(e)})
                    messages.append(AIMessage(role=Role.ASSISTANT, tool_calls=[tool_call]))
                    messages.append(AIMessage(role=Role.TOOL, tool_call_id=tool_call.id, name=tool_call.name, content=msg_content))
                except CapabilityValidationError as e:
                    ctx.transition_to(OrchestrationState.FAILED)
                    msg_content = json.dumps({"status": "error", "error": str(e)})
                    messages.append(AIMessage(role=Role.ASSISTANT, tool_calls=[tool_call]))
                    messages.append(AIMessage(role=Role.TOOL, tool_call_id=tool_call.id, name=tool_call.name, content=msg_content))
                except CapabilityError as e:
                    ctx.transition_to(OrchestrationState.FAILED)
                    msg_content = json.dumps({"status": "error", "error": str(e)})
                    messages.append(AIMessage(role=Role.ASSISTANT, tool_calls=[tool_call]))
                    messages.append(AIMessage(role=Role.TOOL, tool_call_id=tool_call.id, name=tool_call.name, content=msg_content))
            
            if client_calls:
                messages.append(AIMessage(role=Role.ASSISTANT, tool_calls=client_calls))
                return OrchestratorResponse(
                    conversation_id=req.conversation_id,
                    response="Pending client action.",
                    tool_calls=tools_executed,
                    status="client_action_required"
                )
                
        raise OrchestratorLimitError("Maximum tool iterations reached.")
""")

# 6. Update Tests
with open("backend/tests/test_orchestrator.py", "w") as f:
    f.write("""import pytest
import os
import uuid
from fastapi.testclient import TestClient
from app.main import app

client = TestClient(app)

@pytest.fixture(autouse=True)
def setup_mock_provider():
    os.environ["AI_PROVIDER"] = "mock"

def test_converse_tool_alarm_client_protocol():
    c_id = str(uuid.uuid4())
    # Step 1: User asks for alarm
    payload = {"user_id": "u1", "conversation_id": c_id, "message": "Set my alarm for 5 AM"}
    res = client.post("/ai/converse", json=payload)
    assert res.status_code == 200
    data = res.json()
    assert data["status"] == "client_action_required"
    assert len(data["tool_calls"]) == 1
    
    tcall = data["tool_calls"][0]
    assert tcall["name"] == "ANDROID_ALARM_CREATE"
    assert tcall["status"] == "client_execution_required"
    
    # Step 2: Client returns execution result
    payload2 = {
        "user_id": "u1", "conversation_id": c_id,
        "tool_results": [{
            "tool_call_id": tcall["id"],
            "name": tcall["name"],
            "result": {"status": "success", "verification_status": "verified"}
        }]
    }
    res2 = client.post("/ai/converse", json=payload2)
    assert res2.status_code == 200
    data2 = res2.json()
    assert data2["status"] == "completed"
    assert "success" in data2["response"].lower()

def test_converse_tool_invalid_args():
    c_id = str(uuid.uuid4())
    payload = {"user_id": "u1", "conversation_id": c_id, "message": "invalid argument"}
    res = client.post("/ai/converse", json=payload)
    assert res.status_code == 200
    data = res.json()
    assert data["status"] == "completed"
    assert "fail" in data["response"].lower() or "error" in data["response"].lower()

def test_converse_unknown_tool():
    c_id = str(uuid.uuid4())
    payload = {"user_id": "u1", "conversation_id": c_id, "message": "unknown tool"}
    res = client.post("/ai/converse", json=payload)
    assert res.status_code == 200
    data = res.json()
    assert data["status"] == "completed"
    assert "fail" in data["response"].lower() or "error" in data["response"].lower()
""")

with open("backend/tests/test_capabilities.py", "w") as f:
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
        Capability(id="SECURE_OP", name="Secure", description="", permission="ADMIN", risk_level=RiskLevel.HIGH, input_schema={}, output_schema={})
    )
    with pytest.raises(CapabilityAuthorizationError):
        gateway.execute_capability("u1", "SECURE_OP", {})

def test_capability_client_side():
    res = gateway.execute_capability("u1", "ANDROID_ALARM_CREATE", {"hour": 5, "minute": 0})
    assert res.status == "client_execution_required"
""")

print("Backend configured for client-side Android Actions.")
