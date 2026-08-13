import os

backend_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\backend"
os.chdir(backend_dir)

# 1. Schemas
os.makedirs("app/schemas", exist_ok=True)
with open("app/schemas/task.py", "w") as f:
    f.write("""from pydantic import BaseModel, Field
from typing import Optional
from datetime import datetime

class TaskCreate(BaseModel):
    title: str = Field(..., min_length=1)
    description: Optional[str] = None
    priority: str = "MEDIUM"
    due_at: Optional[datetime] = None
    goal_id: Optional[str] = None

class TaskUpdate(BaseModel):
    title: Optional[str] = Field(None, min_length=1)
    description: Optional[str] = None
    priority: Optional[str] = None
    due_at: Optional[datetime] = None
    goal_id: Optional[str] = None

class TaskResponse(BaseModel):
    id: str
    user_id: str
    title: str
    description: Optional[str]
    status: str
    priority: str
    due_at: Optional[datetime]
    goal_id: Optional[str]
    created_at: datetime
    updated_at: datetime
    completed_at: Optional[datetime]
    is_active: bool

    class Config:
        orm_mode = True
        from_attributes = True
""")

with open("app/schemas/goal.py", "w") as f:
    f.write("""from pydantic import BaseModel, Field, validator
from typing import Optional
from datetime import datetime

class GoalCreate(BaseModel):
    title: str = Field(..., min_length=1)
    description: Optional[str] = None
    target_value: Optional[float] = None
    unit: Optional[str] = None
    deadline: Optional[datetime] = None

    @validator('target_value')
    def check_target(cls, v):
        if v is not None and v <= 0:
            raise ValueError("target_value must be positive")
        return v

class GoalUpdate(BaseModel):
    title: Optional[str] = Field(None, min_length=1)
    description: Optional[str] = None
    target_value: Optional[float] = None
    unit: Optional[str] = None
    deadline: Optional[datetime] = None

    @validator('target_value')
    def check_target(cls, v):
        if v is not None and v <= 0:
            raise ValueError("target_value must be positive")
        return v

class GoalProgressUpdate(BaseModel):
    current_value: float

    @validator('current_value')
    def check_value(cls, v):
        if v < 0:
            raise ValueError("current_value cannot be negative")
        return v

class GoalResponse(BaseModel):
    id: str
    user_id: str
    title: str
    description: Optional[str]
    status: str
    target_value: Optional[float]
    current_value: float
    unit: Optional[str]
    deadline: Optional[datetime]
    created_at: datetime
    updated_at: datetime
    completed_at: Optional[datetime]
    is_active: bool

    class Config:
        orm_mode = True
        from_attributes = True
""")

# 2. Repositories
os.makedirs("app/repositories", exist_ok=True)
with open("app/repositories/task.py", "w") as f:
    f.write("""from sqlalchemy.orm import Session
from app.models.task import TaskModel
from typing import List, Optional

class TaskRepository:
    def __init__(self, db: Session):
        self.db = db

    def create(self, task: TaskModel) -> TaskModel:
        self.db.add(task)
        self.db.commit()
        self.db.refresh(task)
        return task

    def get_by_id(self, task_id: str, user_id: str) -> Optional[TaskModel]:
        return self.db.query(TaskModel).filter(
            TaskModel.id == task_id, 
            TaskModel.user_id == user_id,
            TaskModel.is_active == True
        ).first()

    def list_active(self, user_id: str) -> List[TaskModel]:
        return self.db.query(TaskModel).filter(
            TaskModel.user_id == user_id,
            TaskModel.is_active == True
        ).all()
        
    def update(self, task: TaskModel) -> TaskModel:
        self.db.commit()
        self.db.refresh(task)
        return task
""")

with open("app/repositories/goal.py", "w") as f:
    f.write("""from sqlalchemy.orm import Session
from app.models.goal import GoalModel
from typing import List, Optional

class GoalRepository:
    def __init__(self, db: Session):
        self.db = db

    def create(self, goal: GoalModel) -> GoalModel:
        self.db.add(goal)
        self.db.commit()
        self.db.refresh(goal)
        return goal

    def get_by_id(self, goal_id: str, user_id: str) -> Optional[GoalModel]:
        return self.db.query(GoalModel).filter(
            GoalModel.id == goal_id, 
            GoalModel.user_id == user_id,
            GoalModel.is_active == True
        ).first()

    def list_active(self, user_id: str) -> List[GoalModel]:
        return self.db.query(GoalModel).filter(
            GoalModel.user_id == user_id,
            GoalModel.is_active == True
        ).all()
        
    def update(self, goal: GoalModel) -> GoalModel:
        self.db.commit()
        self.db.refresh(goal)
        return goal
""")

# 3. Services
os.makedirs("app/services", exist_ok=True)
with open("app/services/task.py", "w") as f:
    f.write("""from app.repositories.task import TaskRepository
from app.models.task import TaskModel, utc_now
from app.schemas.task import TaskCreate, TaskUpdate
from sqlalchemy.orm import Session

class TaskService:
    def __init__(self, db: Session):
        self.repo = TaskRepository(db)

    def create_task(self, user_id: str, req: TaskCreate) -> TaskModel:
        task = TaskModel(
            user_id=user_id,
            title=req.title,
            description=req.description,
            priority=req.priority,
            due_at=req.due_at,
            goal_id=req.goal_id
        )
        return self.repo.create(task)

    def get_task(self, user_id: str, task_id: str):
        return self.repo.get_by_id(task_id, user_id)

    def list_tasks(self, user_id: str):
        return self.repo.list_active(user_id)

    def update_task(self, user_id: str, task_id: str, req: TaskUpdate):
        task = self.repo.get_by_id(task_id, user_id)
        if not task: return None
        
        if req.title is not None: task.title = req.title
        if req.description is not None: task.description = req.description
        if req.priority is not None: task.priority = req.priority
        if req.due_at is not None: task.due_at = req.due_at
        if req.goal_id is not None: task.goal_id = req.goal_id
        
        return self.repo.update(task)

    def complete_task(self, user_id: str, task_id: str):
        task = self.repo.get_by_id(task_id, user_id)
        if not task: return None
        task.status = "COMPLETED"
        task.completed_at = utc_now()
        return self.repo.update(task)

    def cancel_task(self, user_id: str, task_id: str):
        task = self.repo.get_by_id(task_id, user_id)
        if not task: return None
        task.status = "CANCELLED"
        return self.repo.update(task)

    def delete_task(self, user_id: str, task_id: str):
        task = self.repo.get_by_id(task_id, user_id)
        if not task: return None
        task.is_active = False
        return self.repo.update(task)
""")

with open("app/services/goal.py", "w") as f:
    f.write("""from app.repositories.goal import GoalRepository
from app.models.goal import GoalModel, utc_now
from app.schemas.goal import GoalCreate, GoalUpdate, GoalProgressUpdate
from sqlalchemy.orm import Session

class GoalService:
    def __init__(self, db: Session):
        self.repo = GoalRepository(db)

    def create_goal(self, user_id: str, req: GoalCreate) -> GoalModel:
        goal = GoalModel(
            user_id=user_id,
            title=req.title,
            description=req.description,
            target_value=req.target_value,
            unit=req.unit,
            deadline=req.deadline
        )
        return self.repo.create(goal)

    def get_goal(self, user_id: str, goal_id: str):
        return self.repo.get_by_id(goal_id, user_id)

    def list_goals(self, user_id: str):
        return self.repo.list_active(user_id)

    def update_goal(self, user_id: str, goal_id: str, req: GoalUpdate):
        goal = self.repo.get_by_id(goal_id, user_id)
        if not goal: return None
        
        if req.title is not None: goal.title = req.title
        if req.description is not None: goal.description = req.description
        if req.target_value is not None: goal.target_value = req.target_value
        if req.unit is not None: goal.unit = req.unit
        if req.deadline is not None: goal.deadline = req.deadline
        
        self._check_completion(goal)
        return self.repo.update(goal)

    def update_progress(self, user_id: str, goal_id: str, req: GoalProgressUpdate):
        goal = self.repo.get_by_id(goal_id, user_id)
        if not goal: return None
        
        goal.current_value = req.current_value
        self._check_completion(goal)
        return self.repo.update(goal)

    def _check_completion(self, goal: GoalModel):
        if goal.target_value is not None and goal.current_value >= goal.target_value:
            if goal.status != "COMPLETED":
                goal.status = "COMPLETED"
                goal.completed_at = utc_now()

    def complete_goal(self, user_id: str, goal_id: str):
        goal = self.repo.get_by_id(goal_id, user_id)
        if not goal: return None
        goal.status = "COMPLETED"
        goal.completed_at = utc_now()
        return self.repo.update(goal)
        
    def pause_goal(self, user_id: str, goal_id: str):
        goal = self.repo.get_by_id(goal_id, user_id)
        if not goal: return None
        goal.status = "PAUSED"
        return self.repo.update(goal)

    def resume_goal(self, user_id: str, goal_id: str):
        goal = self.repo.get_by_id(goal_id, user_id)
        if not goal: return None
        goal.status = "ACTIVE"
        return self.repo.update(goal)

    def cancel_goal(self, user_id: str, goal_id: str):
        goal = self.repo.get_by_id(goal_id, user_id)
        if not goal: return None
        goal.status = "CANCELLED"
        return self.repo.update(goal)

    def delete_goal(self, user_id: str, goal_id: str):
        goal = self.repo.get_by_id(goal_id, user_id)
        if not goal: return None
        goal.is_active = False
        return self.repo.update(goal)
""")

print("Backend domains generated.")
