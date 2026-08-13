from pydantic import BaseModel
from typing import Dict, Any, Optional
from enum import Enum

class RiskLevel(str, Enum):
    LOW = "LOW"
    MEDIUM = "MEDIUM"
    HIGH = "HIGH"

class Capability(BaseModel):
    id: str
    name: str
    description: str
    permission: str
    risk_level: RiskLevel
    input_schema: Dict[str, Any]
    output_schema: Dict[str, Any]
    enabled: bool = True
    requires_confirmation: bool = False
    client_side: bool = False
    
class CapabilityResult(BaseModel):
    status: str
    capability: str
    execution_id: str
    data: Optional[Dict[str, Any]] = None
    verification: Optional[Dict[str, Any]] = None
    reason: Optional[str] = None
