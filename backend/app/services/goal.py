from app.repositories.goal import GoalRepository
from app.models.goal import GoalModel, utc_now
from app.services.notification import NotificationService
from app.schemas.notification import NotificationCreate
from app.models.notification import NotificationType, NotificationPriority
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
                try:
                    from app.services.automation import AutomationService
                    AutomationService(self.repo.db).evaluate_goal_completion(goal.id)
                except Exception as e:
                    pass

    def complete_goal(self, user_id: str, goal_id: str):
        goal = self.repo.get_by_id(goal_id, user_id)
        if not goal: return None
        goal.status = "COMPLETED"
        goal.completed_at = utc_now()
        res = self.repo.update(goal)
        try:
            from app.services.automation import AutomationService
            AutomationService(self.repo.db).evaluate_goal_completion(goal.id)
        except Exception as e:
            pass
        return res
        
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
