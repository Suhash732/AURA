from pydantic import BaseModel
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
