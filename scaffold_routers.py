import os

backend_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\backend"
os.chdir(backend_dir)

os.makedirs("app/api/routers", exist_ok=True)
with open("app/api/routers/tasks.py", "w") as f:
    f.write("""from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy.orm import Session
from app.core.database import get_db
from app.schemas.task import TaskCreate, TaskUpdate, TaskResponse
from app.services.task import TaskService
from typing import List

router = APIRouter(prefix="/tasks", tags=["tasks"])

# MOCK USER ID
def get_current_user_id() -> str:
    return "demo-user"

def get_task_service(db: Session = Depends(get_db)) -> TaskService:
    return TaskService(db)

@router.post("", response_model=TaskResponse)
def create_task(req: TaskCreate, service: TaskService = Depends(get_task_service), user_id: str = Depends(get_current_user_id)):
    return service.create_task(user_id, req)

@router.get("", response_model=List[TaskResponse])
def list_tasks(service: TaskService = Depends(get_task_service), user_id: str = Depends(get_current_user_id)):
    return service.list_tasks(user_id)

@router.get("/{task_id}", response_model=TaskResponse)
def get_task(task_id: str, service: TaskService = Depends(get_task_service), user_id: str = Depends(get_current_user_id)):
    task = service.get_task(user_id, task_id)
    if not task: raise HTTPException(status_code=404, detail="Task not found")
    return task

@router.put("/{task_id}", response_model=TaskResponse)
def update_task(task_id: str, req: TaskUpdate, service: TaskService = Depends(get_task_service), user_id: str = Depends(get_current_user_id)):
    task = service.update_task(user_id, task_id, req)
    if not task: raise HTTPException(status_code=404, detail="Task not found")
    return task

@router.post("/{task_id}/complete", response_model=TaskResponse)
def complete_task(task_id: str, service: TaskService = Depends(get_task_service), user_id: str = Depends(get_current_user_id)):
    task = service.complete_task(user_id, task_id)
    if not task: raise HTTPException(status_code=404, detail="Task not found")
    return task

@router.post("/{task_id}/cancel", response_model=TaskResponse)
def cancel_task(task_id: str, service: TaskService = Depends(get_task_service), user_id: str = Depends(get_current_user_id)):
    task = service.cancel_task(user_id, task_id)
    if not task: raise HTTPException(status_code=404, detail="Task not found")
    return task

@router.delete("/{task_id}")
def delete_task(task_id: str, service: TaskService = Depends(get_task_service), user_id: str = Depends(get_current_user_id)):
    task = service.delete_task(user_id, task_id)
    if not task: raise HTTPException(status_code=404, detail="Task not found")
    return {"status": "deleted"}
""")

with open("app/api/routers/goals.py", "w") as f:
    f.write("""from fastapi import APIRouter, Depends, HTTPException
from sqlalchemy.orm import Session
from app.core.database import get_db
from app.schemas.goal import GoalCreate, GoalUpdate, GoalProgressUpdate, GoalResponse
from app.services.goal import GoalService
from typing import List

router = APIRouter(prefix="/goals", tags=["goals"])

# MOCK USER ID
def get_current_user_id() -> str:
    return "demo-user"

def get_goal_service(db: Session = Depends(get_db)) -> GoalService:
    return GoalService(db)

@router.post("", response_model=GoalResponse)
def create_goal(req: GoalCreate, service: GoalService = Depends(get_goal_service), user_id: str = Depends(get_current_user_id)):
    return service.create_goal(user_id, req)

@router.get("", response_model=List[GoalResponse])
def list_goals(service: GoalService = Depends(get_goal_service), user_id: str = Depends(get_current_user_id)):
    return service.list_goals(user_id)

@router.get("/{goal_id}", response_model=GoalResponse)
def get_goal(goal_id: str, service: GoalService = Depends(get_goal_service), user_id: str = Depends(get_current_user_id)):
    goal = service.get_goal(user_id, goal_id)
    if not goal: raise HTTPException(status_code=404, detail="Goal not found")
    return goal

@router.put("/{goal_id}", response_model=GoalResponse)
def update_goal(goal_id: str, req: GoalUpdate, service: GoalService = Depends(get_goal_service), user_id: str = Depends(get_current_user_id)):
    goal = service.update_goal(user_id, goal_id, req)
    if not goal: raise HTTPException(status_code=404, detail="Goal not found")
    return goal

@router.post("/{goal_id}/progress", response_model=GoalResponse)
def update_progress(goal_id: str, req: GoalProgressUpdate, service: GoalService = Depends(get_goal_service), user_id: str = Depends(get_current_user_id)):
    goal = service.update_progress(user_id, goal_id, req)
    if not goal: raise HTTPException(status_code=404, detail="Goal not found")
    return goal

@router.post("/{goal_id}/complete", response_model=GoalResponse)
def complete_goal(goal_id: str, service: GoalService = Depends(get_goal_service), user_id: str = Depends(get_current_user_id)):
    goal = service.complete_goal(user_id, goal_id)
    if not goal: raise HTTPException(status_code=404, detail="Goal not found")
    return goal
    
@router.post("/{goal_id}/pause", response_model=GoalResponse)
def pause_goal(goal_id: str, service: GoalService = Depends(get_goal_service), user_id: str = Depends(get_current_user_id)):
    goal = service.pause_goal(user_id, goal_id)
    if not goal: raise HTTPException(status_code=404, detail="Goal not found")
    return goal

@router.post("/{goal_id}/resume", response_model=GoalResponse)
def resume_goal(goal_id: str, service: GoalService = Depends(get_goal_service), user_id: str = Depends(get_current_user_id)):
    goal = service.resume_goal(user_id, goal_id)
    if not goal: raise HTTPException(status_code=404, detail="Goal not found")
    return goal

@router.post("/{goal_id}/cancel", response_model=GoalResponse)
def cancel_goal(goal_id: str, service: GoalService = Depends(get_goal_service), user_id: str = Depends(get_current_user_id)):
    goal = service.cancel_goal(user_id, goal_id)
    if not goal: raise HTTPException(status_code=404, detail="Goal not found")
    return goal

@router.delete("/{goal_id}")
def delete_goal(goal_id: str, service: GoalService = Depends(get_goal_service), user_id: str = Depends(get_current_user_id)):
    goal = service.delete_goal(user_id, goal_id)
    if not goal: raise HTTPException(status_code=404, detail="Goal not found")
    return {"status": "deleted"}
""")

# Register routers in main.py
with open("app/main.py", "r") as f:
    main_py = f.read()

if "from app.api.routers import tasks, goals" not in main_py:
    main_py = main_py.replace("from app.api.routers import converse, context", "from app.api.routers import converse, context, tasks, goals")
    main_py = main_py.replace("app.include_router(context.router)", "app.include_router(context.router)\napp.include_router(tasks.router)\napp.include_router(goals.router)")
    with open("app/main.py", "w") as f:
        f.write(main_py)

print("Routers generated and registered.")
