from app.repositories.automation import AutomationRepository
from app.models.automation import AutomationModel, utc_now
from app.services.notification import NotificationService
from app.schemas.notification import NotificationCreate
from app.models.notification import NotificationType, NotificationPriority
from app.schemas.automation import AutomationCreate, AutomationUpdate
from app.automation.triggers import calculate_next_run
from app.capabilities.registry import registry
from sqlalchemy.orm import Session
import json

class AutomationService:
    def __init__(self, db: Session):
        self.db = db
        self.repo = AutomationRepository(db)

    def create_automation(self, user_id: str, req: AutomationCreate) -> AutomationModel:
        # Validate Capability
        if not registry.exists(req.action_capability_id):
            raise ValueError(f"Unknown capability: {req.action_capability_id}")
            
        config_dict = req.trigger_config.dict(exclude_none=True)
        next_run = calculate_next_run(req.trigger_type, config_dict)
        
        auto = AutomationModel(
            user_id=user_id,
            name=req.name,
            description=req.description,
            trigger_type=req.trigger_type,
            trigger_config=json.dumps(config_dict, default=str),
            action_capability_id=req.action_capability_id,
            action_arguments=json.dumps(req.action_arguments, default=str),
            next_run_at=next_run
        )
        return self.repo.create(auto)

    def get_automation(self, user_id: str, auto_id: str):
        return self.repo.get_by_id(auto_id, user_id)

    def list_automations(self, user_id: str):
        return self.repo.list_for_user(user_id)

    def update_automation(self, user_id: str, auto_id: str, req: AutomationUpdate):
        auto = self.repo.get_by_id(auto_id, user_id)
        if not auto: return None
        
        if req.name is not None: auto.name = req.name
        if req.description is not None: auto.description = req.description
        if req.trigger_type is not None: auto.trigger_type = req.trigger_type
        if req.trigger_config is not None:
            auto.trigger_config = json.dumps(req.trigger_config.dict(exclude_none=True), default=str)
        if req.action_capability_id is not None: auto.action_capability_id = req.action_capability_id
        if req.action_arguments is not None: auto.action_arguments = json.dumps(req.action_arguments, default=str)
        
        config = json.loads(auto.trigger_config)
        auto.next_run_at = calculate_next_run(auto.trigger_type, config)
        return self.repo.update(auto)
        
    def enable_automation(self, user_id: str, auto_id: str):
        auto = self.repo.get_by_id(auto_id, user_id)
        if not auto: return None
        auto.enabled = True
        auto.next_run_at = calculate_next_run(auto.trigger_type, json.loads(auto.trigger_config))
        return self.repo.update(auto)
        
    def disable_automation(self, user_id: str, auto_id: str):
        auto = self.repo.get_by_id(auto_id, user_id)
        if not auto: return None
        auto.enabled = False
        auto.next_run_at = None
        return self.repo.update(auto)

    def delete_automation(self, user_id: str, auto_id: str):
        auto = self.repo.get_by_id(auto_id, user_id)
        if not auto: return None
        auto.is_active = False
        return self.repo.update(auto)

    def _execute_internal(self, auto: AutomationModel):
        auto.execution_state = "RUNNING"
        self.repo.update(auto)
        
        try:
            handlers = registry.get_handlers(auto.action_capability_id)
            if not handlers:
                raise Exception("Capability not registered with handlers")
                
            executor, verifier = handlers
            args = json.loads(auto.action_arguments)
            
            # Execute
            res = executor(args)
            
            # Success
            auto.last_result = json.dumps(res, default=str)
            auto.status = "ACTIVE"
            auto.run_count += 1
            
            # Calculate next run
            config = json.loads(auto.trigger_config)
            next_run = calculate_next_run(auto.trigger_type, config)
            if next_run:
                auto.next_run_at = next_run
            else:
                auto.status = "COMPLETED"
                auto.next_run_at = None
                
        except Exception as e:
            # Failure
            auto.status = "FAILED"
            auto.failure_count += 1
            auto.last_result = json.dumps({"error": str(e)}, default=str)
            
        finally:
            auto.last_run_at = utc_now()
            auto.execution_state = "PENDING"
            self.repo.update(auto)
            
            # Milestone 13: Optional Notification result
            try:
                notif_svc = NotificationService(self.repo.db)
                req = NotificationCreate(
                    title=f"Automation: {auto.name}",
                    body="Execution " + ("Failed" if auto.status == "FAILED" else "Succeeded"),
                    notification_type=NotificationType.AUTOMATION_RESULT,
                    priority=NotificationPriority.DEFAULT if auto.status != "FAILED" else NotificationPriority.HIGH,
                    dedupe_key=f"auto:{auto.id}:{auto.last_run_at.isoformat()}"
                )
                notif_svc.create_notification(auto.user_id, req)
            except Exception as e:
                pass # Don't crash automation execution if notification fails


    def execute_manual(self, user_id: str, auto_id: str):
        auto = self.repo.get_by_id(auto_id, user_id)
        if not auto or not auto.enabled: return None
        
        if auto.execution_state != "PENDING":
            return None
            
        auto.execution_state = "CLAIMED"
        self.repo.update(auto)
        self._execute_internal(auto)
        return auto

    def evaluate_task_completion(self, task_id: str):
        autos = self.repo.get_by_event("TASK_COMPLETED")
        for auto in autos:
            if auto.execution_state != "PENDING": continue
            config = json.loads(auto.trigger_config)
            if config.get("task_id") == task_id:
                auto.execution_state = "CLAIMED"
                self.repo.update(auto)
                self._execute_internal(auto)

    def evaluate_goal_completion(self, goal_id: str):
        autos = self.repo.get_by_event("GOAL_COMPLETED")
        for auto in autos:
            if auto.execution_state != "PENDING": continue
            config = json.loads(auto.trigger_config)
            if config.get("goal_id") == goal_id:
                auto.execution_state = "CLAIMED"
                self.repo.update(auto)
                self._execute_internal(auto)

    def execute_due_automations(self):
        due = self.repo.get_due_and_claim(utc_now())
        for auto in due:
            self._execute_internal(auto)
