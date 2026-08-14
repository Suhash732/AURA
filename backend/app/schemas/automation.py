from pydantic import BaseModel, Field, validator
from typing import Optional, Dict, Any, Union
from datetime import datetime
import json

class TriggerConfig(BaseModel):
    time: Optional[str] = Field(None, max_length=5) # For DAILY, WEEKLY (HH:MM)
    weekday: Optional[int] = Field(None, ge=0, le=6) # For WEEKLY (0-6)
    interval_minutes: Optional[int] = Field(None, ge=1) # For INTERVAL
    run_at: Optional[datetime] = None # For ONCE
    task_id: Optional[str] = Field(None, max_length=36) # For TASK_COMPLETED
    goal_id: Optional[str] = Field(None, max_length=36) # For GOAL_COMPLETED

class AutomationCreate(BaseModel):
    name: str = Field(..., min_length=1, max_length=255)
    description: Optional[str] = Field(None, max_length=2000)
    trigger_type: str = Field(..., max_length=50)
    trigger_config: TriggerConfig
    action_capability_id: str = Field(..., max_length=100)
    action_arguments: Dict[str, Any]

class AutomationUpdate(BaseModel):
    name: Optional[str] = Field(None, min_length=1, max_length=255)
    description: Optional[str] = Field(None, max_length=2000)
    trigger_type: Optional[str] = Field(None, max_length=50)
    trigger_config: Optional[TriggerConfig] = None
    action_capability_id: Optional[str] = Field(None, max_length=100)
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
