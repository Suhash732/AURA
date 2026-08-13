import os

root_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\backend"
os.chdir(root_dir)

# 1. Update Capabilities Registry
with open("app/capabilities/registry.py", "w") as f:
    f.write("""from typing import Dict, Any, Callable, Tuple
from app.capabilities.models import Capability, RiskLevel
from app.core.database import SessionLocal
from app.schemas.memory import MemoryCreate, MemoryUpdate, MemoryCategory, MemorySource
from app.services.memory import MemoryService
import logging

logger = logging.getLogger(__name__)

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

# ----------------------------------------------------
# PREVIOUS CAPABILITIES
# ----------------------------------------------------
registry.register(
    Capability(
        id="ANDROID_ALARM_CREATE", name="Create Alarm", description="Creates an alarm on the Android device",
        permission="EXECUTE_ALARM", risk_level=RiskLevel.LOW, client_side=True,
        input_schema={"type": "object", "properties": {"hour": {"type": "integer"}, "minute": {"type": "integer"}}, "required": ["hour", "minute"]},
        output_schema={"type": "object"}
    )
)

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

# ----------------------------------------------------
# MEMORY SYSTEM CAPABILITIES
# ----------------------------------------------------

MOCK_USER_ID = "dev_user_001"

def exec_memory_write(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = MemoryService(db)
        data = MemoryCreate(
            fact=args["fact"],
            category=MemoryCategory(args["category"]),
            confidence=args.get("confidence", 0.9),
            source=MemorySource.AI_INFERRED,
            importance=args.get("importance", 0.5)
        )
        mem, status = svc.create_memory(MOCK_USER_ID, data)
        return {"status": status, "memory": mem.model_dump()}

def verify_memory_op(args: Dict[str, Any], res: Dict[str, Any]) -> Dict[str, Any]:
    return {"status": "VERIFIED"}

registry.register(
    Capability(
        id="MEMORY_WRITE", name="Write Memory", description="Save a new memory about the user.",
        permission="WRITE_MEMORY", risk_level=RiskLevel.MEDIUM,
        input_schema={"type": "object", "properties": {"fact": {"type": "string"}, "category": {"type": "string", "enum": [e.value for e in MemoryCategory]}, "confidence": {"type": "number"}, "importance": {"type": "number"}}, "required": ["fact", "category"]},
        output_schema={"type": "object"}
    ), exec_memory_write, verify_memory_op
)

def exec_memory_read(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = MemoryService(db)
        mem = svc.get_memory(MOCK_USER_ID, args["id"])
        return {"memory": mem.model_dump() if mem else None}

registry.register(
    Capability(
        id="MEMORY_READ", name="Read Memory", description="Read a specific memory by ID.",
        permission="READ_MEMORY", risk_level=RiskLevel.LOW,
        input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
        output_schema={"type": "object"}
    ), exec_memory_read, verify_memory_op
)

def exec_memory_search(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = MemoryService(db)
        cats = args.get("categories", [])
        mems = svc.search_memories(MOCK_USER_ID, args.get("query"), cats, args.get("limit", 5))
        return {"memories": [m.model_dump() for m in mems]}

registry.register(
    Capability(
        id="MEMORY_SEARCH", name="Search Memories", description="Search for existing memories.",
        permission="READ_MEMORY", risk_level=RiskLevel.LOW,
        input_schema={"type": "object", "properties": {"query": {"type": "string"}, "categories": {"type": "array", "items": {"type": "string"}}, "limit": {"type": "integer"}}, "required": []},
        output_schema={"type": "object"}
    ), exec_memory_search, verify_memory_op
)

def exec_memory_update(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = MemoryService(db)
        data = MemoryUpdate(fact=args.get("fact"), category=args.get("category"), confidence=args.get("confidence"), importance=args.get("importance"))
        mem = svc.update_memory(MOCK_USER_ID, args["id"], data)
        return {"status": "success" if mem else "not_found", "memory": mem.model_dump() if mem else None}

registry.register(
    Capability(
        id="MEMORY_UPDATE", name="Update Memory", description="Update an existing memory.",
        permission="UPDATE_MEMORY", risk_level=RiskLevel.MEDIUM,
        input_schema={"type": "object", "properties": {"id": {"type": "string"}, "fact": {"type": "string"}, "category": {"type": "string"}}, "required": ["id"]},
        output_schema={"type": "object"}
    ), exec_memory_update, verify_memory_op
)

def exec_memory_delete(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = MemoryService(db)
        success = svc.delete_memory(MOCK_USER_ID, args["id"])
        return {"status": "success" if success else "not_found"}

registry.register(
    Capability(
        id="MEMORY_DELETE", name="Delete Memory", description="Delete a memory.",
        permission="DELETE_MEMORY", risk_level=RiskLevel.MEDIUM,
        input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
        output_schema={"type": "object"}
    ), exec_memory_delete, verify_memory_op
)

def exec_memory_delete_all(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = MemoryService(db)
        svc.delete_all_memories(MOCK_USER_ID)
        return {"status": "success"}

registry.register(
    Capability(
        id="MEMORY_DELETE_ALL", name="Delete All Memories", description="Deletes all user memories.",
        permission="DELETE_ALL_MEMORY", risk_level=RiskLevel.HIGH, requires_confirmation=True,
        input_schema={"type": "object", "properties": {}, "required": []},
        output_schema={"type": "object"}
    ), exec_memory_delete_all, verify_memory_op
)
""")

# 2. Update Authorization
with open("app/capabilities/authorization.py", "w") as f:
    f.write("""from app.capabilities.models import Capability
from app.capabilities.exceptions import CapabilityAuthorizationError

def authorize(user_id: str, cap: Capability) -> bool:
    if not cap.enabled:
        raise CapabilityAuthorizationError(f"Capability {cap.id} is disabled.")
        
    allowed_permissions = [
        "EXECUTE_ALARM", "WRITE_TASK", 
        "READ_MEMORY", "WRITE_MEMORY", "UPDATE_MEMORY", "DELETE_MEMORY", "DELETE_ALL_MEMORY"
    ]
    
    if cap.permission in allowed_permissions:
        return True
    
    raise CapabilityAuthorizationError(f"Permission {cap.permission} denied for {cap.id}.")
""")

# 3. Update MockAIProvider scenarios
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
        elif "unknown tool" in lower_msg:
            tool_calls = [AIToolCall(id=str(uuid.uuid4()), name="DELETE_EVERYTHING", arguments={})]
            finish_reason = "tool_calls"
        elif "invalid argument" in lower_msg:
            tool_calls = [AIToolCall(id=str(uuid.uuid4()), name="ANDROID_ALARM_CREATE", arguments={"hour": "tomorrow", "minute": 0})]
            finish_reason = "tool_calls"
        elif "favorite language is python" in lower_msg:
            tool_calls = [AIToolCall(id=str(uuid.uuid4()), name="MEMORY_WRITE", arguments={"fact": "User's favorite programming language is Python", "category": "PREFERENCE"})]
            finish_reason = "tool_calls"
        elif "what is my favorite language" in lower_msg:
            tool_calls = [AIToolCall(id=str(uuid.uuid4()), name="MEMORY_SEARCH", arguments={"query": "favorite language", "categories": ["PREFERENCE"]})]
            finish_reason = "tool_calls"
        elif "forget everything" in lower_msg:
            tool_calls = [AIToolCall(id=str(uuid.uuid4()), name="MEMORY_DELETE_ALL", arguments={})]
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

print("Capability integration Scaffolded successfully.")
