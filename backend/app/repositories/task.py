from sqlalchemy.orm import Session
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
