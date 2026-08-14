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

class BatterySnapshot(BaseModel):
    percentage: int
    charging: bool
    charging_type: str = "NONE"
    battery_saver_enabled: bool = False

class NetworkSnapshot(BaseModel):
    transport: str = "UNKNOWN"
    wifi_connected: bool = False
    cellular_connected: bool = False
    validated: bool = False
    metered: bool = False

class ConnectivitySnapshot(BaseModel):
    state: str = "UNKNOWN"

class PowerModeSnapshot(BaseModel):
    battery_saver_enabled: bool = False

class ScreenSnapshot(BaseModel):
    interactive: bool = True
    screen_on: bool = True

class DeviceContextSnapshot(BaseModel):
    timestamp: str
    battery: Optional[BatterySnapshot] = None
    network: Optional[NetworkSnapshot] = None
    connectivity: Optional[ConnectivitySnapshot] = None
    power_mode: Optional[PowerModeSnapshot] = None
    screen: Optional[ScreenSnapshot] = None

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
    device_context: Optional[DeviceContextSnapshot] = None
    user_preferences: Dict[str, Any] = Field(default_factory=dict)
    context_metadata: Dict[str, Any] = Field(default_factory=dict)
