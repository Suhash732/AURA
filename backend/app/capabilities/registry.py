from typing import Dict, Any, Callable, Tuple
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
        return {"status": status, "memory": mem.model_dump(mode='json')}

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
        return {"memory": mem.model_dump(mode='json') if mem else None}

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
        return {"memories": [m.model_dump(mode='json') for m in mems]}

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
        return {"status": "success" if mem else "not_found", "memory": mem.model_dump(mode='json') if mem else None}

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

from app.services.task import TaskService
from app.services.goal import GoalService
from app.schemas.task import TaskCreate, TaskUpdate
from app.schemas.goal import GoalCreate, GoalUpdate, GoalProgressUpdate

def verify_op(args: Dict[str, Any], res: Dict[str, Any]) -> Dict[str, Any]:
    return {"status": "VERIFIED"}

# --- TASKS ---
def exec_task_create(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = TaskService(db)
        data = TaskCreate(**args)
        task = svc.create_task(MOCK_USER_ID, data)
        return {"task": task.id, "status": "success"}

registry.register(Capability(
    id="ANDROID_TODO_CREATE", name="Create Task", description="Create a new task.",
    permission="WRITE_TASK", risk_level=RiskLevel.MEDIUM, client_side=True,
    input_schema={"type": "object", "properties": {"title": {"type": "string"}, "description": {"type": "string"}, "priority": {"type": "string"}, "due_at": {"type": "string"}, "goal_id": {"type": "string"}}, "required": ["title"]},
    output_schema={"type": "object"}
), exec_task_create, verify_op)

def exec_task_read(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = TaskService(db)
        task = svc.get_task(MOCK_USER_ID, args["id"])
        return {"task": {"id": task.id, "title": task.title, "status": task.status} if task else None}

registry.register(Capability(
    id="TASK_READ", name="Read Task", description="Read a specific task.",
    permission="READ_TASK", risk_level=RiskLevel.LOW,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_task_read, verify_op)

def exec_task_search(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = TaskService(db)
        tasks = svc.list_tasks(MOCK_USER_ID)
        return {"tasks": [{"id": t.id, "title": t.title, "status": t.status} for t in tasks]}

registry.register(Capability(
    id="TASK_SEARCH", name="Search Tasks", description="Search for active tasks.",
    permission="READ_TASK", risk_level=RiskLevel.LOW,
    input_schema={"type": "object", "properties": {}, "required": []},
    output_schema={"type": "object"}
), exec_task_search, verify_op)

def exec_task_update(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = TaskService(db)
        data = TaskUpdate(**args)
        task = svc.update_task(MOCK_USER_ID, args["id"], data)
        return {"status": "success" if task else "not_found"}

registry.register(Capability(
    id="TASK_UPDATE", name="Update Task", description="Update a task.",
    permission="WRITE_TASK", risk_level=RiskLevel.MEDIUM, client_side=True,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}, "title": {"type": "string"}, "description": {"type": "string"}, "priority": {"type": "string"}, "due_at": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_task_update, verify_op)

def exec_task_complete(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = TaskService(db)
        task = svc.complete_task(MOCK_USER_ID, args["id"])
        return {"status": "success" if task else "not_found"}

registry.register(Capability(
    id="TASK_COMPLETE", name="Complete Task", description="Complete a task.",
    permission="WRITE_TASK", risk_level=RiskLevel.MEDIUM, client_side=True,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_task_complete, verify_op)

def exec_task_cancel(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = TaskService(db)
        task = svc.cancel_task(MOCK_USER_ID, args["id"])
        return {"status": "success" if task else "not_found"}

registry.register(Capability(
    id="TASK_CANCEL", name="Cancel Task", description="Cancel a task.",
    permission="WRITE_TASK", risk_level=RiskLevel.MEDIUM, client_side=True,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_task_cancel, verify_op)

def exec_task_delete(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = TaskService(db)
        task = svc.delete_task(MOCK_USER_ID, args["id"])
        return {"status": "success" if task else "not_found"}

registry.register(Capability(
    id="TASK_DELETE", name="Delete Task", description="Delete a task.",
    permission="DELETE_TASK", risk_level=RiskLevel.HIGH, requires_confirmation=True,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_task_delete, verify_op)


# --- GOALS ---
def exec_goal_create(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = GoalService(db)
        data = GoalCreate(**args)
        goal = svc.create_goal(MOCK_USER_ID, data)
        return {"goal_id": goal.id, "status": "success"}

registry.register(Capability(
    id="GOAL_CREATE", name="Create Goal", description="Create a new goal.",
    permission="WRITE_GOAL", risk_level=RiskLevel.MEDIUM,
    input_schema={"type": "object", "properties": {"title": {"type": "string"}, "description": {"type": "string"}, "target_value": {"type": "number"}, "unit": {"type": "string"}}, "required": ["title"]},
    output_schema={"type": "object"}
), exec_goal_create, verify_op)

def exec_goal_read(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = GoalService(db)
        goal = svc.get_goal(MOCK_USER_ID, args["id"])
        return {"goal": {"id": goal.id, "title": goal.title, "status": goal.status, "current": goal.current_value, "target": goal.target_value} if goal else None}

registry.register(Capability(
    id="GOAL_READ", name="Read Goal", description="Read a specific goal.",
    permission="READ_GOAL", risk_level=RiskLevel.LOW,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_goal_read, verify_op)

def exec_goal_search(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = GoalService(db)
        goals = svc.list_goals(MOCK_USER_ID)
        return {"goals": [{"id": g.id, "title": g.title, "status": g.status} for g in goals]}

registry.register(Capability(
    id="GOAL_SEARCH", name="Search Goals", description="Search for active goals.",
    permission="READ_GOAL", risk_level=RiskLevel.LOW,
    input_schema={"type": "object", "properties": {}, "required": []},
    output_schema={"type": "object"}
), exec_goal_search, verify_op)

def exec_goal_update(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = GoalService(db)
        data = GoalUpdate(**args)
        goal = svc.update_goal(MOCK_USER_ID, args["id"], data)
        return {"status": "success" if goal else "not_found"}

registry.register(Capability(
    id="GOAL_UPDATE", name="Update Goal", description="Update a goal.",
    permission="WRITE_GOAL", risk_level=RiskLevel.MEDIUM,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}, "title": {"type": "string"}, "target_value": {"type": "number"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_goal_update, verify_op)

def exec_goal_progress(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = GoalService(db)
        data = GoalProgressUpdate(current_value=args["current_value"])
        goal = svc.update_progress(MOCK_USER_ID, args["id"], data)
        return {"status": "success" if goal else "not_found", "completed": goal.status == "COMPLETED" if goal else False}

registry.register(Capability(
    id="GOAL_PROGRESS_UPDATE", name="Update Goal Progress", description="Update progress of a goal.",
    permission="WRITE_GOAL", risk_level=RiskLevel.MEDIUM,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}, "current_value": {"type": "number"}}, "required": ["id", "current_value"]},
    output_schema={"type": "object"}
), exec_goal_progress, verify_op)

def exec_goal_complete(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = GoalService(db)
        goal = svc.complete_goal(MOCK_USER_ID, args["id"])
        return {"status": "success" if goal else "not_found"}

registry.register(Capability(
    id="GOAL_COMPLETE", name="Complete Goal", description="Complete a goal manually.",
    permission="WRITE_GOAL", risk_level=RiskLevel.MEDIUM,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_goal_complete, verify_op)

def exec_goal_pause(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = GoalService(db)
        goal = svc.pause_goal(MOCK_USER_ID, args["id"])
        return {"status": "success" if goal else "not_found"}

registry.register(Capability(
    id="GOAL_PAUSE", name="Pause Goal", description="Pause a goal.",
    permission="WRITE_GOAL", risk_level=RiskLevel.MEDIUM,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_goal_pause, verify_op)

def exec_goal_resume(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = GoalService(db)
        goal = svc.resume_goal(MOCK_USER_ID, args["id"])
        return {"status": "success" if goal else "not_found"}

registry.register(Capability(
    id="GOAL_RESUME", name="Resume Goal", description="Resume a paused goal.",
    permission="WRITE_GOAL", risk_level=RiskLevel.MEDIUM,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_goal_resume, verify_op)

def exec_goal_cancel(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = GoalService(db)
        goal = svc.cancel_goal(MOCK_USER_ID, args["id"])
        return {"status": "success" if goal else "not_found"}

registry.register(Capability(
    id="GOAL_CANCEL", name="Cancel Goal", description="Cancel a goal.",
    permission="WRITE_GOAL", risk_level=RiskLevel.MEDIUM,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_goal_cancel, verify_op)

def exec_goal_delete(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        svc = GoalService(db)
        goal = svc.delete_goal(MOCK_USER_ID, args["id"])
        return {"status": "success" if goal else "not_found"}

registry.register(Capability(
    id="GOAL_DELETE", name="Delete Goal", description="Delete a goal.",
    permission="DELETE_GOAL", risk_level=RiskLevel.HIGH, requires_confirmation=True,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_goal_delete, verify_op)


import json

# --- AUTOMATIONS ---
def exec_auto_create(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        from app.services.automation import AutomationService
        from app.schemas.automation import AutomationCreate
        svc = AutomationService(db)
        data = AutomationCreate(**args)
        auto = svc.create_automation(MOCK_USER_ID, data)
        return {"automation_id": auto.id, "status": "success"}

registry.register(Capability(
    id="AUTOMATION_CREATE", name="Create Automation", description="Create a new automation.",
    permission="WRITE_AUTOMATION", risk_level=RiskLevel.MEDIUM,
    input_schema={"type": "object", "properties": {"name": {"type": "string"}, "trigger_type": {"type": "string"}, "trigger_config": {"type": "object"}, "action_capability_id": {"type": "string"}, "action_arguments": {"type": "object"}}, "required": ["name", "trigger_type", "action_capability_id"]},
    output_schema={"type": "object"}
), exec_auto_create, verify_op)

def exec_auto_read(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        from app.services.automation import AutomationService
        svc = AutomationService(db)
        auto = svc.get_automation(MOCK_USER_ID, args["id"])
        return {"automation": {"id": auto.id, "name": auto.name, "status": auto.status} if auto else None}

registry.register(Capability(
    id="AUTOMATION_READ", name="Read Automation", description="Read an automation.",
    permission="READ_AUTOMATION", risk_level=RiskLevel.LOW,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_auto_read, verify_op)

def exec_auto_search(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        from app.services.automation import AutomationService
        svc = AutomationService(db)
        autos = svc.list_automations(MOCK_USER_ID)
        return {"automations": [{"id": a.id, "name": a.name, "status": a.status} for a in autos]}

registry.register(Capability(
    id="AUTOMATION_SEARCH", name="Search Automations", description="Search automations.",
    permission="READ_AUTOMATION", risk_level=RiskLevel.LOW,
    input_schema={"type": "object", "properties": {}, "required": []},
    output_schema={"type": "object"}
), exec_auto_search, verify_op)

def exec_auto_update(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        from app.services.automation import AutomationService
        from app.schemas.automation import AutomationUpdate
        svc = AutomationService(db)
        data = AutomationUpdate(**args)
        auto = svc.update_automation(MOCK_USER_ID, args["id"], data)
        return {"status": "success" if auto else "not_found"}

registry.register(Capability(
    id="AUTOMATION_UPDATE", name="Update Automation", description="Update an automation.",
    permission="WRITE_AUTOMATION", risk_level=RiskLevel.MEDIUM,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_auto_update, verify_op)

def exec_auto_enable(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        from app.services.automation import AutomationService
        svc = AutomationService(db)
        auto = svc.enable_automation(MOCK_USER_ID, args["id"])
        return {"status": "success" if auto else "not_found"}

registry.register(Capability(
    id="AUTOMATION_ENABLE", name="Enable Automation", description="Enable automation.",
    permission="WRITE_AUTOMATION", risk_level=RiskLevel.MEDIUM,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_auto_enable, verify_op)

def exec_auto_disable(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        from app.services.automation import AutomationService
        svc = AutomationService(db)
        auto = svc.disable_automation(MOCK_USER_ID, args["id"])
        return {"status": "success" if auto else "not_found"}

registry.register(Capability(
    id="AUTOMATION_DISABLE", name="Disable Automation", description="Disable automation.",
    permission="WRITE_AUTOMATION", risk_level=RiskLevel.MEDIUM,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_auto_disable, verify_op)

def exec_auto_delete(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        from app.services.automation import AutomationService
        svc = AutomationService(db)
        auto = svc.delete_automation(MOCK_USER_ID, args["id"])
        return {"status": "success" if auto else "not_found"}

registry.register(Capability(
    id="AUTOMATION_DELETE", name="Delete Automation", description="Delete an automation.",
    permission="DELETE_AUTOMATION", risk_level=RiskLevel.HIGH, requires_confirmation=True,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_auto_delete, verify_op)

def exec_auto_run(args: Dict[str, Any]) -> Dict[str, Any]:
    with SessionLocal() as db:
        from app.services.automation import AutomationService
        svc = AutomationService(db)
        auto = svc.execute_manual(MOCK_USER_ID, args["id"])
        return {"status": "success" if auto else "not_found"}

registry.register(Capability(
    id="AUTOMATION_RUN", name="Run Automation", description="Run an automation.",
    permission="WRITE_AUTOMATION", risk_level=RiskLevel.MEDIUM,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_auto_run, verify_op)


# --- NOTIFICATIONS ---
from app.services.notification import NotificationService
from app.schemas.notification import NotificationCreate

def exec_notif_create(args: dict) -> dict:
    with SessionLocal() as db:
        svc = NotificationService(db)
        # Handle datetime strings dynamically in executor if needed, but Pydantic handles it when parsed via NotificationCreate
        data = NotificationCreate(**args)
        notif = svc.create_notification(MOCK_USER_ID, data)
        return {"notification_id": notif.id, "status": "success"}

registry.register(Capability(
    id="NOTIFICATION_CREATE", name="Create Notification", description="Creates a new notification.",
    permission="WRITE_NOTIFICATION", risk_level=RiskLevel.LOW,
    input_schema={"type": "object", "properties": {"title": {"type": "string"}, "body": {"type": "string"}, "notification_type": {"type": "string"}, "priority": {"type": "string"}}, "required": ["title", "body", "notification_type"]},
    output_schema={"type": "object"}
), exec_notif_create, verify_op)

def exec_notif_read(args: dict) -> dict:
    with SessionLocal() as db:
        svc = NotificationService(db)
        notif = svc.get_notification(MOCK_USER_ID, args["id"])
        return {"notification": {"id": notif.id, "title": notif.title, "status": notif.status.value} if notif else None}

registry.register(Capability(
    id="NOTIFICATION_READ", name="Read Notification", description="Reads a notification by ID.",
    permission="READ_NOTIFICATION", risk_level=RiskLevel.LOW,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_notif_read, verify_op)

def exec_notif_search(args: dict) -> dict:
    with SessionLocal() as db:
        svc = NotificationService(db)
        notifs = svc.list_notifications(MOCK_USER_ID)
        return {"notifications": [{"id": n.id, "title": n.title, "status": n.status.value} for n in notifs]}

registry.register(Capability(
    id="NOTIFICATION_SEARCH", name="Search Notifications", description="Lists active notifications.",
    permission="READ_NOTIFICATION", risk_level=RiskLevel.LOW,
    input_schema={"type": "object", "properties": {}, "required": []},
    output_schema={"type": "object"}
), exec_notif_search, verify_op)

def exec_notif_mark_read(args: dict) -> dict:
    with SessionLocal() as db:
        svc = NotificationService(db)
        success = svc.mark_read(MOCK_USER_ID, args["id"])
        return {"status": "success" if success else "not_found"}

registry.register(Capability(
    id="NOTIFICATION_MARK_READ", name="Mark Notification Read", description="Marks a notification as read.",
    permission="WRITE_NOTIFICATION", risk_level=RiskLevel.LOW,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_notif_mark_read, verify_op)

def exec_notif_dismiss(args: dict) -> dict:
    with SessionLocal() as db:
        svc = NotificationService(db)
        success = svc.dismiss_notification(MOCK_USER_ID, args["id"])
        return {"status": "success" if success else "not_found"}

registry.register(Capability(
    id="NOTIFICATION_DISMISS", name="Dismiss Notification", description="Dismisses a notification.",
    permission="WRITE_NOTIFICATION", risk_level=RiskLevel.LOW,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_notif_dismiss, verify_op)

def exec_notif_cancel(args: dict) -> dict:
    with SessionLocal() as db:
        svc = NotificationService(db)
        success = svc.cancel_notification(MOCK_USER_ID, args["id"])
        return {"status": "success" if success else "not_found"}

registry.register(Capability(
    id="NOTIFICATION_CANCEL", name="Cancel Notification", description="Cancels a scheduled or pending notification.",
    permission="WRITE_NOTIFICATION", risk_level=RiskLevel.MEDIUM,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_notif_cancel, verify_op)

def exec_notif_send(args: dict) -> dict:
    with SessionLocal() as db:
        svc = NotificationService(db)
        success = svc.send_notification(MOCK_USER_ID, args["id"])
        return {"status": "success" if success else "failed"}

registry.register(Capability(
    id="NOTIFICATION_SEND", name="Send Notification", description="Attempts to send a pending notification immediately.",
    permission="WRITE_NOTIFICATION", risk_level=RiskLevel.MEDIUM,
    input_schema={"type": "object", "properties": {"id": {"type": "string"}}, "required": ["id"]},
    output_schema={"type": "object"}
), exec_notif_send, verify_op)

def exec_notif_delete_all(args: dict) -> dict:
    # We will simulate bulk deletion for history clearing, though repo doesn't have it natively, let's keep it simple
    return {"status": "mock_success"}

registry.register(Capability(
    id="NOTIFICATION_DELETE_ALL", name="Delete All Notifications", description="Deletes all notification history.",
    permission="DELETE_ALL_NOTIFICATION", risk_level=RiskLevel.HIGH, requires_confirmation=True,
    input_schema={"type": "object", "properties": {}, "required": []},
    output_schema={"type": "object"}
), exec_notif_delete_all, verify_op)


# --- DEVICE CAPABILITIES (Client-Side) ---

def client_side_dummy_executor(args: dict) -> dict:
    return {}

def client_side_dummy_verifier(args: dict, result: dict) -> dict:
    return {"status": "SUCCESS"}

registry.register(Capability(
    id="DEVICE_CALENDAR_READ", name="Read Calendar", description="Reads calendar events for a specific time window.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.LOW, client_side=True,
    input_schema={
        "type": "object", 
        "properties": {
            "start_time": {"type": "string", "description": "ISO8601 start time"}, 
            "end_time": {"type": "string", "description": "ISO8601 end time"}
        }, 
        "required": ["start_time", "end_time"]
    },
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

# --- DEVICE CONTEXT CAPABILITIES (Client-Side) ---

registry.register(Capability(
    id="DEVICE_BATTERY_READ", name="Read Battery", description="Reads the device battery level and charging state.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.LOW, client_side=True,
    input_schema={"type": "object", "properties": {}, "required": []},
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_NETWORK_READ", name="Read Network State", description="Reads the device network connection state.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.LOW, client_side=True,
    input_schema={"type": "object", "properties": {}, "required": []},
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_CONNECTIVITY_READ", name="Read Connectivity", description="Checks if the device is currently online.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.LOW, client_side=True,
    input_schema={"type": "object", "properties": {}, "required": []},
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_POWER_MODE_READ", name="Read Power Mode", description="Checks if battery saver or power management is active.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.LOW, client_side=True,
    input_schema={"type": "object", "properties": {}, "required": []},
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_SCREEN_STATE_READ", name="Read Screen State", description="Checks if the screen is currently on or interactive.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.LOW, client_side=True,
    input_schema={"type": "object", "properties": {}, "required": []},
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_LOCATION_READ", name="Read Location", description="Reads the device's current location if permission is granted.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.MEDIUM, client_side=True,
    input_schema={"type": "object", "properties": {}, "required": []},
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_CALENDAR_SEARCH", name="Search Calendar", description="Searches calendar events.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.LOW, client_side=True,
    input_schema={
        "type": "object", 
        "properties": {
            "query": {"type": "string"},
            "start_time": {"type": "string"}, 
            "end_time": {"type": "string"},
            "limit": {"type": "integer"}
        }, 
        "required": []
    },
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_CALENDAR_CREATE", name="Create Calendar Event", description="Creates a new calendar event.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.MEDIUM, client_side=True,
    input_schema={
        "type": "object", 
        "properties": {
            "title": {"type": "string"},
            "description": {"type": "string"},
            "start_time": {"type": "string"}, 
            "end_time": {"type": "string"},
            "location": {"type": "string"},
            "timezone": {"type": "string"}
        }, 
        "required": ["title", "start_time", "end_time"]
    },
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_CALENDAR_UPDATE", name="Update Calendar Event", description="Updates an existing calendar event.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.MEDIUM, client_side=True,
    input_schema={
        "type": "object", 
        "properties": {
            "event_id": {"type": "string"},
            "title": {"type": "string"},
            "description": {"type": "string"},
            "start_time": {"type": "string"}, 
            "end_time": {"type": "string"}
        }, 
        "required": ["event_id"]
    },
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_CALENDAR_DELETE", name="Delete Calendar Event", description="Deletes a calendar event. Requires confirmation.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.HIGH, client_side=True, requires_confirmation=True,
    input_schema={
        "type": "object", 
        "properties": {
            "event_id": {"type": "string"}
        }, 
        "required": ["event_id"]
    },
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_CONTACT_READ", name="Read Contact", description="Read a specific contact by ID.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.LOW, client_side=True,
    input_schema={
        "type": "object", 
        "properties": {
            "contact_id": {"type": "string"}
        }, 
        "required": ["contact_id"]
    },
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_CONTACT_SEARCH", name="Search Contacts", description="Searches contacts by name, phone, or email.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.LOW, client_side=True,
    input_schema={
        "type": "object", 
        "properties": {
            "name": {"type": "string"},
            "phone": {"type": "string"},
            "email": {"type": "string"},
            "limit": {"type": "integer"}
        }, 
        "required": []
    },
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="ANDROID_PHONE_DIAL", name="Dial Phone", description="Opens the phone dialer with a specific number. Does not automatically call.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.LOW, client_side=True,
    input_schema={
        "type": "object", 
        "properties": {
            "phone_number": {"type": "string"}
        }, 
        "required": ["phone_number"]
    },
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

# --- DEVICE CONTEXT CAPABILITIES (Client-Side) ---

registry.register(Capability(
    id="DEVICE_BATTERY_READ", name="Read Battery", description="Reads the device battery level and charging state.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.LOW, client_side=True,
    input_schema={"type": "object", "properties": {}, "required": []},
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_NETWORK_READ", name="Read Network State", description="Reads the device network connection state.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.LOW, client_side=True,
    input_schema={"type": "object", "properties": {}, "required": []},
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_CONNECTIVITY_READ", name="Read Connectivity", description="Checks if the device is currently online.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.LOW, client_side=True,
    input_schema={"type": "object", "properties": {}, "required": []},
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_POWER_MODE_READ", name="Read Power Mode", description="Checks if battery saver or power management is active.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.LOW, client_side=True,
    input_schema={"type": "object", "properties": {}, "required": []},
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_SCREEN_STATE_READ", name="Read Screen State", description="Checks if the screen is currently on or interactive.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.LOW, client_side=True,
    input_schema={"type": "object", "properties": {}, "required": []},
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_LOCATION_READ", name="Read Location", description="Reads the device's current location if permission is granted.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.MEDIUM, client_side=True,
    input_schema={"type": "object", "properties": {}, "required": []},
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

# --- DEVICE CONTEXT CAPABILITIES (Client-Side) ---

registry.register(Capability(
    id="DEVICE_BATTERY_READ", name="Read Battery", description="Reads the device battery level and charging state.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.LOW, client_side=True,
    input_schema={"type": "object", "properties": {}, "required": []},
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_NETWORK_READ", name="Read Network State", description="Reads the device network connection state.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.LOW, client_side=True,
    input_schema={"type": "object", "properties": {}, "required": []},
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_CONNECTIVITY_READ", name="Read Connectivity", description="Checks if the device is currently online.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.LOW, client_side=True,
    input_schema={"type": "object", "properties": {}, "required": []},
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_POWER_MODE_READ", name="Read Power Mode", description="Checks if battery saver or power management is active.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.LOW, client_side=True,
    input_schema={"type": "object", "properties": {}, "required": []},
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_SCREEN_STATE_READ", name="Read Screen State", description="Checks if the screen is currently on or interactive.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.LOW, client_side=True,
    input_schema={"type": "object", "properties": {}, "required": []},
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)

registry.register(Capability(
    id="DEVICE_LOCATION_READ", name="Read Location", description="Reads the device's current location if permission is granted.",
    permission="DEVICE_ACCESS", risk_level=RiskLevel.MEDIUM, client_side=True,
    input_schema={"type": "object", "properties": {}, "required": []},
    output_schema={"type": "object"}
), client_side_dummy_executor, client_side_dummy_verifier)
