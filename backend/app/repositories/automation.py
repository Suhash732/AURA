from sqlalchemy.orm import Session
from app.models.automation import AutomationModel
from typing import List, Optional

class AutomationRepository:
    def __init__(self, db: Session):
        self.db = db

    def create(self, automation: AutomationModel) -> AutomationModel:
        self.db.add(automation)
        self.db.commit()
        self.db.refresh(automation)
        return automation

    def get_by_id(self, automation_id: str, user_id: str) -> Optional[AutomationModel]:
        return self.db.query(AutomationModel).filter(
            AutomationModel.id == automation_id, 
            AutomationModel.user_id == user_id,
            AutomationModel.is_active == True
        ).first()

    def list_for_user(self, user_id: str) -> List[AutomationModel]:
        return self.db.query(AutomationModel).filter(
            AutomationModel.user_id == user_id,
            AutomationModel.is_active == True
        ).all()
        
    def get_due_and_claim(self, current_time) -> List[AutomationModel]:
        # Simple claim mechanism for SQLite MVP: Find PENDING/due and mark CLAIMED
        due_automations = self.db.query(AutomationModel).filter(
            AutomationModel.is_active == True,
            AutomationModel.enabled == True,
            AutomationModel.next_run_at <= current_time,
            AutomationModel.execution_state == "PENDING"
        ).all()
        
        for auto in due_automations:
            auto.execution_state = "CLAIMED"
        
        if due_automations:
            self.db.commit()
            for auto in due_automations:
                self.db.refresh(auto)
                
        return due_automations
        
    def get_by_event(self, trigger_type: str) -> List[AutomationModel]:
        return self.db.query(AutomationModel).filter(
            AutomationModel.is_active == True,
            AutomationModel.enabled == True,
            AutomationModel.trigger_type == trigger_type
        ).all()

    def update(self, automation: AutomationModel) -> AutomationModel:
        self.db.commit()
        self.db.refresh(automation)
        return automation
