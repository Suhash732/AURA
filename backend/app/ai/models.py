from enum import Enum
from pydantic import BaseModel, Field
from typing import List, Optional, Any, Dict, Union

class Role(str, Enum):
    SYSTEM = "system"
    USER = "user"
    ASSISTANT = "assistant"
    TOOL = "tool"

class AIToolCall(BaseModel):
    id: str
    name: str
    arguments: Dict[str, Any]

class AIMessage(BaseModel):
    role: Role
    content: Optional[str] = None
    tool_calls: Optional[List[AIToolCall]] = None
    tool_call_id: Optional[str] = None
    name: Optional[str] = None
    
class AIRequest(BaseModel):
    messages: List[AIMessage]
    model: Optional[str] = None
    temperature: Optional[float] = None
    max_tokens: Optional[int] = None
    response_schema: Optional[Any] = None
    metadata: Optional[Dict[str, Any]] = Field(default_factory=dict)
    tools: Optional[List[Dict[str, Any]]] = None

class AIResponse(BaseModel):
    content: Optional[str] = None
    provider: str
    model: str
    finish_reason: str = "stop"
    usage: Optional[Dict[str, int]] = Field(default_factory=dict)
    metadata: Optional[Dict[str, Any]] = Field(default_factory=dict)
    tool_calls: Optional[List[AIToolCall]] = None
