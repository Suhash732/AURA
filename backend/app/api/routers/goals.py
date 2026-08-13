from fastapi import APIRouter, Depends, HTTPException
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
