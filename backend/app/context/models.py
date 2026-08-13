from enum import Enum
from pydantic import BaseModel, Field
from typing import List, Optional, Any, Dict

class ContextSource(str, Enum):
    MEMORY = "memory"
    CONVERSATION = "conversation"
    TASK = "task"
    GOAL = "goal"
    DEVICE = "device"
    PREFERENCE = "preference"
    SYSTEM = "system"

class ContextPriority(str, Enum):
    CRITICAL = "critical"
    HIGH = "high"
    NORMAL = "normal"
    LOW = "low"

class ContextItem(BaseModel):
    id: str
    source: ContextSource
    content: str
    relevance_score: float = 0.0
    priority: ContextPriority = ContextPriority.NORMAL
    timestamp: Optional[float] = None
    metadata: Dict[str, Any] = Field(default_factory=dict)

class DeviceContext(BaseModel):
    battery_level: Optional[int] = None
    charging: Optional[bool] = None
    network_status: Optional[str] = None
    location: Optional[str] = None
    foreground_app: Optional[str] = None

class ContextPackage(BaseModel):
    request_id: Optional[str] = None
    user_id: str
    current_timestamp: float
    current_date: str
    current_time: str
    timezone: str
    recent_conversation: List[Dict[str, str]] = Field(default_factory=list)
    relevant_memories: List[ContextItem] = Field(default_factory=list)
    active_tasks: List[ContextItem] = Field(default_factory=list)
    active_goals: List[ContextItem] = Field(default_factory=list)
    active_automations: List[ContextItem] = Field(default_factory=list)
    active_context: List[ContextItem] = Field(default_factory=list)
    device_context: Optional[DeviceContext] = None
    user_preferences: Dict[str, Any] = Field(default_factory=dict)
    context_metadata: Dict[str, Any] = Field(default_factory=dict)
