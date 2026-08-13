import os

backend_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\backend"
os.chdir(backend_dir)

# 1. Models
os.makedirs("app/models", exist_ok=True)
with open("app/models/automation.py", "w") as f:
    f.write("""from sqlalchemy import Column, String, DateTime, Boolean, Integer
from app.core.database import Base
from datetime import datetime, timezone
import uuid

def utc_now():
    return datetime.now(timezone.utc)

class AutomationModel(Base):
    __tablename__ = "automations"

    id = Column(String, primary_key=True, default=lambda: str(uuid.uuid4()))
    user_id = Column(String, nullable=False, index=True)
    name = Column(String, nullable=False)
    description = Column(String, nullable=True)
    enabled = Column(Boolean, default=True, index=True)
    trigger_type = Column(String, nullable=False)
    trigger_config = Column(String, nullable=False) # JSON String
    action_capability_id = Column(String, nullable=False)
    action_arguments = Column(String, nullable=False) # JSON String
    status = Column(String, nullable=False, default="ACTIVE", index=True) # ACTIVE, PAUSED, COMPLETED, FAILED, CANCELLED
    next_run_at = Column(DateTime(timezone=True), nullable=True, index=True)
    last_run_at = Column(DateTime(timezone=True), nullable=True)
    last_result = Column(String, nullable=True) # JSON String
    run_count = Column(Integer, default=0)
    failure_count = Column(Integer, default=0)
    execution_state = Column(String, nullable=False, default="PENDING") # PENDING, CLAIMED, RUNNING
    created_at = Column(DateTime(timezone=True), default=utc_now)
    updated_at = Column(DateTime(timezone=True), default=utc_now, onupdate=utc_now)
    is_active = Column(Boolean, default=True, index=True)
""")

# 2. Schemas
os.makedirs("app/schemas", exist_ok=True)
with open("app/schemas/automation.py", "w") as f:
    f.write("""from pydantic import BaseModel, Field, validator
from typing import Optional, Dict, Any, Union
from datetime import datetime
import json

class TriggerConfig(BaseModel):
    time: Optional[str] = None # For DAILY, WEEKLY (HH:MM)
    weekday: Optional[int] = None # For WEEKLY (0-6)
    interval_minutes: Optional[int] = None # For INTERVAL
    run_at: Optional[datetime] = None # For ONCE
    task_id: Optional[str] = None # For TASK_COMPLETED
    goal_id: Optional[str] = None # For GOAL_COMPLETED

class AutomationCreate(BaseModel):
    name: str = Field(..., min_length=1)
    description: Optional[str] = None
    trigger_type: str
    trigger_config: TriggerConfig
    action_capability_id: str
    action_arguments: Dict[str, Any]

class AutomationUpdate(BaseModel):
    name: Optional[str] = None
    description: Optional[str] = None
    trigger_type: Optional[str] = None
    trigger_config: Optional[TriggerConfig] = None
    action_capability_id: Optional[str] = None
    action_arguments: Optional[Dict[str, Any]] = None

class AutomationResponse(BaseModel):
    id: str
    user_id: str
    name: str
    description: Optional[str]
    enabled: bool
    trigger_type: str
    trigger_config: Dict[str, Any]
    action_capability_id: str
    action_arguments: Dict[str, Any]
    status: str
    next_run_at: Optional[datetime]
    last_run_at: Optional[datetime]
    last_result: Optional[Dict[str, Any]]
    run_count: int
    failure_count: int
    execution_state: str
    created_at: datetime
    updated_at: datetime
    is_active: bool
    
    @validator('trigger_config', 'action_arguments', 'last_result', pre=True)
    def parse_json(cls, v):
        if isinstance(v, str):
            try:
                return json.loads(v)
            except:
                return {}
        return v or {}

    class Config:
        orm_mode = True
        from_attributes = True
""")

# 3. Create Migration Script (alembic)
import subprocess
try:
    with open("app/core/database.py", "r") as f:
        db_content = f.read()
    
    if "from app.models.automation import AutomationModel" not in db_content:
        db_content += "\nfrom app.models.automation import AutomationModel\n"
        with open("app/core/database.py", "w") as f:
            f.write(db_content)

    print("Models and Schemas created.")
except Exception as e:
    print(f"Error: {e}")
