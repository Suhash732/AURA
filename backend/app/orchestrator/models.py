from pydantic import BaseModel, Field
from typing import Dict, Any, List, Optional
from enum import Enum
from app.ai.models import AIToolCall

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

class OrchestratorRequest(BaseModel):
    user_id: str
    conversation_id: str
    message: str
    metadata: Optional[Dict[str, Any]] = Field(default_factory=dict)

class ToolExecutionResult(BaseModel):
    execution_status: str
    verification_status: str
    result_data: Optional[Dict[str, Any]] = None
    message: Optional[str] = None

class OrchestratorResponse(BaseModel):
    conversation_id: str
    response: str
    tool_calls: List[Dict[str, Any]] = Field(default_factory=list)
    status: str
    metadata: Optional[Dict[str, Any]] = Field(default_factory=dict)
