from app.repositories.task import TaskRepository
from app.models.task import TaskModel, utc_now
from app.services.notification import NotificationService
from app.schemas.notification import NotificationCreate
from app.models.notification import NotificationType, NotificationPriority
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
        res = self.repo.update(task)
        try:
            from app.services.automation import AutomationService
            AutomationService(self.repo.db).evaluate_task_completion(task_id)
        except Exception as e:
            pass
        return res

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
