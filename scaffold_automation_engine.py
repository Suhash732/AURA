import os

backend_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\backend"
os.chdir(backend_dir)

# 1. Repositories
os.makedirs("app/repositories", exist_ok=True)
with open("app/repositories/automation.py", "w") as f:
    f.write("""from sqlalchemy.orm import Session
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
""")

# 2. Automation Module (Scheduler, Triggers, Executor)
os.makedirs("app/automation", exist_ok=True)
with open("app/automation/__init__.py", "w") as f:
    f.write("")

with open("app/automation/triggers.py", "w") as f:
    f.write("""from datetime import datetime, timedelta, timezone
from typing import Optional, Dict, Any
import json

def utc_now():
    return datetime.now(timezone.utc)

def calculate_next_run(trigger_type: str, config: Dict[str, Any], current_time: datetime = None) -> Optional[datetime]:
    if current_time is None:
        current_time = utc_now()
        
    if trigger_type == "TIME_ONCE":
        run_at_str = config.get("run_at")
        if not run_at_str: return None
        try:
            # Simple ISO parse fallback for Python 3.12
            dt = datetime.fromisoformat(run_at_str.replace("Z", "+00:00"))
            return dt if dt > current_time else None
        except Exception:
            return None
            
    elif trigger_type == "TIME_DAILY":
        time_str = config.get("time")
        if not time_str: return None
        try:
            hour, minute = map(int, time_str.split(":"))
            candidate = current_time.replace(hour=hour, minute=minute, second=0, microsecond=0)
            if candidate <= current_time:
                candidate += timedelta(days=1)
            return candidate
        except Exception:
            return None
            
    elif trigger_type == "TIME_WEEKLY":
        time_str = config.get("time")
        weekday = config.get("weekday")
        if not time_str or weekday is None: return None
        try:
            hour, minute = map(int, time_str.split(":"))
            candidate = current_time.replace(hour=hour, minute=minute, second=0, microsecond=0)
            while candidate.weekday() != weekday or candidate <= current_time:
                candidate += timedelta(days=1)
            return candidate
        except Exception:
            return None
            
    elif trigger_type == "TIME_INTERVAL":
        interval = config.get("interval_minutes")
        if not interval: return None
        return current_time + timedelta(minutes=interval)
        
    return None
""")

with open("app/services/automation.py", "w") as f:
    f.write("""from app.repositories.automation import AutomationRepository
from app.models.automation import AutomationModel, utc_now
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
            trigger_config=json.dumps(config_dict),
            action_capability_id=req.action_capability_id,
            action_arguments=json.dumps(req.action_arguments),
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
            auto.trigger_config = json.dumps(req.trigger_config.dict(exclude_none=True))
        if req.action_capability_id is not None: auto.action_capability_id = req.action_capability_id
        if req.action_arguments is not None: auto.action_arguments = json.dumps(req.action_arguments)
        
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
            auto.last_result = json.dumps(res)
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
            auto.last_result = json.dumps({"error": str(e)})
            
        finally:
            auto.last_run_at = utc_now()
            auto.execution_state = "PENDING"
            self.repo.update(auto)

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
""")

with open("app/automation/scheduler.py", "w") as f:
    f.write("""import asyncio
import logging
from app.core.database import SessionLocal
from app.services.automation import AutomationService
import os

logger = logging.getLogger(__name__)

class SchedulerConfig:
    enabled = os.getenv("AUTOMATION_SCHEDULER_ENABLED", "true").lower() == "true"
    interval = 10 # seconds

class AutomationScheduler:
    def __init__(self):
        self.running = False
        self.task = None

    async def _loop(self):
        while self.running:
            try:
                with SessionLocal() as db:
                    svc = AutomationService(db)
                    svc.execute_due_automations()
            except Exception as e:
                logger.error(f"Scheduler error: {e}")
            await asyncio.sleep(SchedulerConfig.interval)

    def start(self):
        if SchedulerConfig.enabled and not self.running:
            self.running = True
            self.task = asyncio.create_task(self._loop())
            logger.info("Automation Scheduler started.")

    def stop(self):
        self.running = False
        if self.task:
            self.task.cancel()
            logger.info("Automation Scheduler stopped.")

scheduler = AutomationScheduler()
""")

print("Services and Scheduler generated.")
