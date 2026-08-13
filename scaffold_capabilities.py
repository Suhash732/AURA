import os

backend_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\backend"
os.chdir(backend_dir)

with open("app/capabilities/registry.py", "r") as f:
    content = f.read()

# Need to replace the old mock TASK_CREATE capability and add all new ones.
# Find the start of TASK_CREATE
start_idx = content.find("def exec_task(args:")
if start_idx != -1:
    end_idx = content.find("# ----------------------------------------------------", start_idx)
    content = content[:start_idx] + content[end_idx:]

# Define new capabilities
new_caps = """from app.services.task import TaskService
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
    id="TASK_CREATE", name="Create Task", description="Create a new task.",
    permission="WRITE_TASK", risk_level=RiskLevel.MEDIUM,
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
    permission="WRITE_TASK", risk_level=RiskLevel.MEDIUM,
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
    permission="WRITE_TASK", risk_level=RiskLevel.MEDIUM,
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
    permission="WRITE_TASK", risk_level=RiskLevel.MEDIUM,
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

"""

content = content + "\n" + new_caps

with open("app/capabilities/registry.py", "w") as f:
    f.write(content)

print("Capability Gateway updated.")
