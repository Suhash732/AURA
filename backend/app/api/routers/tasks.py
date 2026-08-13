from fastapi import APIRouter, Depends, HTTPException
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
