from typing import Dict, Any, Callable, Tuple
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
