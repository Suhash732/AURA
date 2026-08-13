from pydantic import BaseModel, Field
from typing import Dict, Any, List, Optional
from enum import Enum

class OrchestrationState(str, Enum):
    RECEIVED = "RECEIVED"
    UNDERSTANDING = "UNDERSTANDING"
    PLANNING = "PLANNING"
    AWAITING_TOOL = "AWAITING_TOOL"
    VALIDATING = "VALIDATING"
    AUTHORIZING = "AUTHORIZING"
    EXECUTING = "EXECUTING"
    VERIFYING = "VERIFYING"
    COMPLETED = "COMPLETED"
    FAILED = "FAILED"
    DENIED = "DENIED"

class ToolResultInput(BaseModel):
    tool_call_id: str
    name: str
    result: Dict[str, Any]

class OrchestratorRequest(BaseModel):
    user_id: str
    conversation_id: str
    message: Optional[str] = None
    tool_results: Optional[List[ToolResultInput]] = None
    metadata: Optional[Dict[str, Any]] = Field(default_factory=dict)

class OrchestratorResponse(BaseModel):
    conversation_id: str
    response: Optional[str] = None
    tool_calls: List[Dict[str, Any]] = Field(default_factory=list)
    status: str
    metadata: Optional[Dict[str, Any]] = Field(default_factory=dict)
