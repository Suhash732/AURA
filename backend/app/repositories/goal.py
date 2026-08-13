from sqlalchemy.orm import Session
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
